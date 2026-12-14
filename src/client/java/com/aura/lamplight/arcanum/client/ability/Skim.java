package com.aura.lamplight.arcanum.client.ability;

import com.aura.lamplight.arcanum.MovementTuning;
import com.aura.lamplight.arcanum.client.StunClient;
import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantmentHelper;
import com.aura.lamplight.arcanum.network.ArcanumPackets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

public final class Skim {
    private Skim() {}

    private static boolean active = false;
    private static int pumpTicks = 0;
    private static int pumpCooldown = 0;
    private static int collisionTicks = 0;
    private static boolean startedThisTick = false;
    private static boolean wasJump = false;
    private static boolean wasSneak = false;
    private static double speed = 0.0D;
    private static double minSpeed = 0.0D;
    private static double maxSpeed = 1.0D;
    private static Vec3 heading = Vec3.ZERO;

    public static boolean isActive() {
        return active;
    }

    public static boolean suppressesDoubleJump() {
        return active || startedThisTick;
    }

    public static int pumpCooldownTimer() {
        return pumpCooldown;
    }

    public static int pumpCooldownTicks() {
        return MovementTuning.SKIM_PUMP_COOLDOWN_TICKS;
    }

    private static double momentumFraction() {
        return Mth.clamp((speed - minSpeed) / Math.max(1.0E-4D, maxSpeed - minSpeed), 0.0D, 1.0D);
    }

    public static float hudFraction() {
        if (!active) return 0.0F;
        return (float) momentumFraction();
    }

    private static double topSpeed(LocalPlayer player) {
        return ArcanumEnchantmentHelper.currentLevel(player) >= 2
                ? MovementTuning.SKIM_SPEED_CURRENT_2
                : MovementTuning.SKIM_SPEED_CURRENT_1;
    }

    private static double entrySpeed(LocalPlayer player) {
        return ArcanumEnchantmentHelper.currentLevel(player) >= 2
                ? MovementTuning.SKIM_START_SPEED_CURRENT_2
                : MovementTuning.SKIM_START_SPEED_CURRENT_1;
    }

    private static double acceleration(LocalPlayer player) {
        return ArcanumEnchantmentHelper.currentLevel(player) >= 2
                ? MovementTuning.SKIM_ACCEL_CURRENT_2
                : MovementTuning.SKIM_ACCEL_CURRENT_1;
    }

    public static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        startedThisTick = false;

        boolean jump = client.options.keyJump.isDown();
        boolean jumpEdge = jump && !wasJump;
        boolean sneak = client.options.keyShift.isDown();
        boolean sneakEdge = sneak && !wasSneak;

        try {
            if (player == null || !ArcanumEnchantmentHelper.hasSkimPrereqs(player)) {
                if (active) end(player, false);
                return;
            }
            boolean blocked = player.isFallFlying() || player.isInLava() || player.isPassenger()
                    || player.getAbilities().flying || StunClient.active() || FlowGlide.isGliding
                    || WallRun.isActive();
            if (active) {
                if (blocked) {
                    end(player, true);
                } else {
                    tickGlide(player, jump, jumpEdge, sneakEdge);
                }
            } else if (!blocked) {
                tryStart(player, jumpEdge);
            }
        } finally {
            wasJump = jump;
            wasSneak = sneak;
        }
    }

    private static void tryStart(LocalPlayer player, boolean jumpEdge) {
        if (!jumpEdge) return;
        if (player.onGround() && !player.isInWater()) return;
        if (player.isUnderWater()) return;

        double surface = surfaceY(player);
        if (Double.isNaN(surface)) return;
        double above = player.getY() - surface;
        if (above < -0.9D || above > MovementTuning.SKIM_ENTRY_REACH) return;
        if (!DoubleJump.trySpendCharge()) return;
        begin(player);
    }

    private static void begin(LocalPlayer player) {
        active = true;
        pumpTicks = MovementTuning.SKIM_PUMP_TICKS;
        pumpCooldown = MovementTuning.SKIM_PUMP_COOLDOWN_TICKS;
        collisionTicks = 0;
        startedThisTick = true;

        Vec3 motion = player.getDeltaMovement();
        double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        minSpeed = entrySpeed(player);
        maxSpeed = topSpeed(player);
        speed = Mth.clamp(Math.max(horizontal, minSpeed), minSpeed, maxSpeed);
        heading = lookHeading(player, motion);

        player.resetFallDistance();
        send(ArcanumPackets.SkimPayload.START);
        player.level().playLocalSound(player, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 0.8F, 1.3F);
        splash(player, 8);
    }

    private static void tickGlide(LocalPlayer player, boolean jump, boolean jumpEdge, boolean sneakEdge) {
        if (pumpCooldown > 0) pumpCooldown--;

        if (jumpEdge) {
            if (pumpCooldown <= 0) {
                pumpTicks = MovementTuning.SKIM_PUMP_TICKS;
                pumpCooldown = MovementTuning.SKIM_PUMP_COOLDOWN_TICKS;
                player.level().playLocalSound(player, SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 0.35F, 1.5F);
                splash(player, 4);
            } else {
                pumpTicks = 0;
            }
        } else if (!jump) {
            pumpTicks = 0;
        }

        double surface = surfaceY(player);
        if (Double.isNaN(surface) || player.isUnderWater() || (player.onGround() && !player.isInWater())) {
            end(player, true);
            return;
        }
        collisionTicks = player.horizontalCollision ? collisionTicks + 1 : 0;
        if (collisionTicks >= 2) {
            end(player, true);
            return;
        }

        if (sneakEdge) {
            dive(player);
            return;
        }

        Vec3 look = player.getLookAngle();
        double lookLen = Math.sqrt(look.x * look.x + look.z * look.z);
        if (lookLen > 1.0E-4D) {
            Vec3 steer = heading.scale(0.75D).add(new Vec3(look.x / lookLen, 0.0D, look.z / lookLen).scale(0.25D));
            if (steer.lengthSqr() > 1.0E-6D) heading = steer.normalize();
        }

        minSpeed = entrySpeed(player);
        maxSpeed = topSpeed(player);
        speed *= MovementTuning.SKIM_DECAY;
        if (jump && pumpTicks > 0) {
            speed = Math.min(maxSpeed, speed + acceleration(player));
            pumpTicks--;
        }
        if (speed < MovementTuning.SKIM_MIN_SPEED) {
            end(player, true);
            return;
        }

        double vy = Mth.clamp((surface - 0.15D - player.getY()) * 0.35D, -0.35D, 0.35D);
        player.setDeltaMovement(heading.x * speed, vy, heading.z * speed);
        player.resetFallDistance();
        send(ArcanumPackets.SkimPayload.KEEP);

        splash(player, 2);
        if (player.tickCount % 5 == 0) {
            player.level().playLocalSound(player, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.25F, 1.6F);
        }
    }

    private static void dive(LocalPlayer player) {
        double momentum = momentumFraction();
        double impulse = MovementTuning.SKIM_DIVE_IMPULSE_MIN
                + (MovementTuning.SKIM_DIVE_IMPULSE_MAX - MovementTuning.SKIM_DIVE_IMPULSE_MIN) * momentum;

        end(player, true);
        player.setDeltaMovement(0.0D, -impulse, 0.0D);
        player.resetFallDistance();

        float volume = 0.6F + (float) momentum * 0.4F;
        float pitch = 1.35F - (float) momentum * 0.45F;
        player.level().playLocalSound(player, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS,
                volume, pitch);
        splash(player, 8 + (int) (momentum * 10.0D));
    }

    private static void end(LocalPlayer player, boolean notify) {
        boolean wasActive = active;
        active = false;
        pumpTicks = 0;
        pumpCooldown = 0;
        minSpeed = 0.0D;
        maxSpeed = 1.0D;
        if (player != null && wasActive && notify) {
            send(ArcanumPackets.SkimPayload.END);
            player.level().playLocalSound(player, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.5F, 1.0F);
        }
    }

    private static Vec3 lookHeading(LocalPlayer player, Vec3 fallback) {
        Vec3 look = player.getLookAngle();
        double len = Math.sqrt(look.x * look.x + look.z * look.z);
        if (len > 1.0E-4D) return new Vec3(look.x / len, 0.0D, look.z / len);
        double fb = Math.sqrt(fallback.x * fallback.x + fallback.z * fallback.z);
        return fb > 1.0E-4D ? new Vec3(fallback.x / fb, 0.0D, fallback.z / fb) : Vec3.ZERO;
    }

    private static double surfaceY(LocalPlayer player) {
        BlockPos base = BlockPos.containing(player.getX(), player.getY(), player.getZ());
        int reach = (int) Math.ceil(MovementTuning.SKIM_ENTRY_REACH) + 1;
        for (int dy = 1; dy >= -reach; dy--) {
            BlockPos pos = base.above(dy);
            FluidState fluid = player.level().getFluidState(pos);
            if (fluid.is(FluidTags.WATER) && !player.level().getFluidState(pos.above()).is(FluidTags.WATER)) {
                return pos.getY() + fluid.getHeight(player.level(), pos);
            }
        }
        return Double.NaN;
    }

    private static void splash(LocalPlayer player, int count) {
        for (int i = 0; i < count; i++) {
            player.level().addParticle(ParticleTypes.SPLASH,
                    player.getX() + (player.getRandom().nextDouble() - 0.5D) * 0.6D,
                    player.getY() + 0.1D,
                    player.getZ() + (player.getRandom().nextDouble() - 0.5D) * 0.6D,
                    0.0D, 0.1D, 0.0D);
        }
    }

    private static void send(int phase) {
        try {
            ClientPlayNetworking.send(new ArcanumPackets.SkimPayload(
                    phase, ArcanumPackets.SkimPayload.MODE_SKIM));
        } catch (Exception ignored) {}
    }
}
