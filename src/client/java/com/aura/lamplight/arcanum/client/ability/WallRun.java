package com.aura.lamplight.arcanum.client.ability;

import com.aura.lamplight.arcanum.MovementTuning;
import com.aura.lamplight.arcanum.client.StunClient;
import com.aura.lamplight.arcanum.client.util.FluidCheck;
import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantmentHelper;
import com.aura.lamplight.arcanum.network.ArcanumPackets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class WallRun {
    private WallRun() {}

    private static final double ATTACH_REACH = 0.2D;
    private static final double RUN_REACH = 0.3D;
    private static final double MIN_LOOK_INTO_WALL = 0.2D;
    private static final double[] PROBE_HEIGHTS = {0.3D, 0.9D, 1.5D};
    private static final int FORWARD_RELEASE_GRACE_TICKS = 4;
    private static final int LOST_WALL_GRACE_TICKS = 2;
    private static final int SINK_PHASE_TICKS = 18;

    private static boolean active = false;
    private static int grip = 0;
    private static Direction wallDir = Direction.NORTH;
    private static Vec3 runDir = Vec3.ZERO;
    private static double speed = 0.0D;
    private static double targetSpeed = MovementTuning.WALLRUN_SPEED;
    private static double startY = 0.0D;
    private static int forwardReleased = 0;
    private static int lostWall = 0;
    private static int ticksSinceEnd = Integer.MAX_VALUE;
    private static Direction lastWallDir = null;
    private static BlockPos lastWallPos = null;
    private static boolean wasJump = false;

    public static boolean isActive() {
        return active;
    }

    public static float gripFraction() {
        return active ? Mth.clamp(grip / (float) MovementTuning.WALLRUN_GRIP_TICKS, 0.0F, 1.0F) : 0.0F;
    }

    public static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (ticksSinceEnd < Integer.MAX_VALUE) ticksSinceEnd++;

        boolean jump = client.options.keyJump.isDown();
        try {
            if (player == null || !ArcanumEnchantmentHelper.hasWallrunPrereqs(player)) {
                if (active) end(player, false);
                return;
            }
            boolean sneak = client.options.keyShift.isDown();
            boolean forward = client.options.keyUp.isDown();
            boolean sprint = client.options.keySprint.isDown() || player.isSprinting();
            boolean blocked = FluidCheck.anyCheck() || player.isFallFlying() || player.isPassenger()
                    || player.getAbilities().flying || player.onClimbable() || StunClient.active()
                    || FlowGlide.isGliding || Skim.isActive();

            if (active) {
                tickRun(client, player, sneak, jump, forward, blocked);
            } else if (!blocked) {
                tryAttach(player, sneak, forward, sprint);
            }
        } finally {
            wasJump = jump;
        }
    }

    private static void tryAttach(LocalPlayer player, boolean sneak, boolean forward, boolean sprint) {
        if (player.onGround() || sneak || !forward || !sprint) return;
        if (!Dash.isReady()) return;

        Vec3 motion = player.getDeltaMovement();
        double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        if (horizontal < MovementTuning.WALLRUN_MIN_ENTRY_SPEED) return;

        Vec3 look = player.getLookAngle();
        double lookLen = Math.sqrt(look.x * look.x + look.z * look.z);
        if (lookLen < 1.0E-4D) return;
        Vec3 lookH = new Vec3(look.x / lookLen, 0.0D, look.z / lookLen);

        Direction best = null;
        double bestDot = MIN_LOOK_INTO_WALL;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (!wallValid(player, dir, ATTACH_REACH)) continue;
            double dot = lookH.x * dir.getStepX() + lookH.z * dir.getStepZ();
            if (dot > bestDot) {
                bestDot = dot;
                best = dir;
            }
        }
        if (best == null || reattachBlocked(player, best)) return;

        attach(player, best, horizontal, lookH, motion);
    }

    private static void attach(LocalPlayer player, Direction dir, double horizontal, Vec3 lookH, Vec3 motion) {
        active = true;
        grip = MovementTuning.WALLRUN_GRIP_TICKS;
        wallDir = dir;
        startY = player.getY();
        forwardReleased = 0;
        lostWall = 0;

        Vec3 tangent = tangentAlong(dir, lookH);
        if (tangent.lengthSqr() < 0.04D) {
            tangent = tangentAlong(dir, new Vec3(motion.x, 0.0D, motion.z));
        }
        runDir = tangent.lengthSqr() < 1.0E-6D ? Vec3.ZERO : tangent.normalize();
        targetSpeed = Mth.clamp(Math.max(horizontal, MovementTuning.WALLRUN_SPEED),
                MovementTuning.WALLRUN_SPEED, MovementTuning.WALLRUN_MAX_SPEED);
        speed = horizontal;

        Dash.consumeCooldown();
        player.resetFallDistance();
        send(ArcanumPackets.WallRunPayload.START, dir);
        player.level().playLocalSound(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 0.7F, 1.3F);
        spawnDust(player, dir, 6);
    }

    private static void tickRun(Minecraft client, LocalPlayer player, boolean sneak, boolean jump,
                                boolean forward, boolean blocked) {
        grip--;
        if (blocked || player.onGround() || grip <= 0 || player.hurtTime > 0 || runDir.lengthSqr() < 1.0E-6D) {
            end(player, true);
            return;
        }

        Vec3 out = outOfWall(wallDir);
        if (sneak) {
            Vec3 along = runDir.scale(speed * 0.8D);
            player.setDeltaMovement(along.x + out.x * 0.30D, 0.7D, along.z + out.z * 0.30D);
            player.level().playLocalSound(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 0.8F, 1.6F);
            spawnDust(player, wallDir, 8);
            end(player, true);
            return;
        }
        if (jump && !wasJump) {
            Vec3 along = runDir.scale(speed * 0.9D);
            player.setDeltaMovement(along.x + out.x * 0.35D, 0.42D, along.z + out.z * 0.35D);
            end(player, true);
            return;
        }

        if (!forward) {
            if (++forwardReleased > FORWARD_RELEASE_GRACE_TICKS) {
                end(player, true);
                return;
            }
        } else {
            forwardReleased = 0;
        }

        if (wallValid(player, wallDir, RUN_REACH)) {
            lostWall = 0;
        } else if (++lostWall >= LOST_WALL_GRACE_TICKS) {
            end(player, true);
            return;
        }

        Vec3 look = player.getLookAngle();
        double lookLen = Math.sqrt(look.x * look.x + look.z * look.z);
        if (lookLen > 1.0E-4D) {
            Vec3 tangent = tangentAlong(wallDir, new Vec3(look.x / lookLen, 0.0D, look.z / lookLen));
            if (tangent.lengthSqr() > 0.0625D) {
                Vec3 blended = runDir.scale(0.7D).add(tangent.normalize().scale(0.3D));
                if (blended.lengthSqr() > 1.0E-6D) runDir = blended.normalize();
            }
        }

        speed += (targetSpeed - speed) / 3.0D;

        double climb = Mth.clamp(-player.getXRot() / 60.0D * MovementTuning.WALLRUN_MAX_CLIMB,
                -MovementTuning.WALLRUN_MAX_CLIMB, MovementTuning.WALLRUN_MAX_CLIMB);
        if (player.getY() - startY >= MovementTuning.WALLRUN_MAX_HEIGHT_GAIN) {
            climb = Math.min(climb, 0.0D);
        }
        if (grip < SINK_PHASE_TICKS) {
            climb = Math.min(climb, 0.0D) - MovementTuning.WALLRUN_SINK;
        }

        player.setDeltaMovement(runDir.x * speed - out.x * 0.04D, climb, runDir.z * speed - out.z * 0.04D);
        player.resetFallDistance();
        send(ArcanumPackets.WallRunPayload.KEEP, wallDir);

        if (grip % 2 == 0) spawnDust(player, wallDir, 1);
        if (grip % 6 == 0) {
            BlockState wall = wallState(player, wallDir);
            if (wall != null) {
                player.level().playLocalSound(player, wall.getSoundType().getStepSound(), SoundSource.PLAYERS, 0.4F, 1.1F);
            }
        }
    }

    private static void end(LocalPlayer player, boolean notify) {
        boolean wasActive = active;
        active = false;
        grip = 0;
        ticksSinceEnd = 0;
        if (player != null && wasActive) {
            lastWallDir = wallDir;
            lastWallPos = BlockPos.containing(player.getX() + wallDir.getStepX(), player.getY() + 0.9D,
                    player.getZ() + wallDir.getStepZ());
            if (notify) send(ArcanumPackets.WallRunPayload.END, wallDir);
        }
    }

    private static boolean reattachBlocked(LocalPlayer player, Direction dir) {
        if (lastWallDir != dir || lastWallPos == null || ticksSinceEnd >= MovementTuning.WALLRUN_REATTACH_TICKS) {
            return false;
        }
        BlockPos now = BlockPos.containing(player.getX() + dir.getStepX(), player.getY() + 0.9D,
                player.getZ() + dir.getStepZ());
        return dir.getAxis() == Direction.Axis.X ? now.getX() == lastWallPos.getX() : now.getZ() == lastWallPos.getZ();
    }

    private static Vec3 tangentAlong(Direction wall, Vec3 horizontal) {
        Vec3 out = outOfWall(wall);
        double dot = horizontal.x * out.x + horizontal.z * out.z;
        return new Vec3(horizontal.x - out.x * dot, 0.0D, horizontal.z - out.z * dot);
    }

    private static Vec3 outOfWall(Direction wall) {
        return new Vec3(-wall.getStepX(), 0.0D, -wall.getStepZ());
    }

    private static BlockPos probePos(LocalPlayer player, Direction dir, double height) {
        double reach = player.getBbWidth() / 2.0D + 0.1D;
        return BlockPos.containing(player.getX() + dir.getStepX() * reach, player.getY() + height,
                player.getZ() + dir.getStepZ() * reach);
    }

    private static BlockState wallState(LocalPlayer player, Direction dir) {
        return player.level().getBlockState(probePos(player, dir, PROBE_HEIGHTS[1]));
    }

    private static boolean runnable(LocalPlayer player, BlockPos pos) {
        BlockState state = player.level().getBlockState(pos);
        return state.isCollisionShapeFullBlock(player.level(), pos)
                && !state.is(BlockTags.CLIMBABLE)
                && !state.is(Blocks.SLIME_BLOCK)
                && !state.is(Blocks.HONEY_BLOCK);
    }

    private static boolean wallValid(LocalPlayer player, Direction dir, double reach) {
        if (player.level().noCollision(player, player.getBoundingBox().move(dir.getStepX() * reach, 0.0D,
                dir.getStepZ() * reach))) {
            return false;
        }
        if (!runnable(player, probePos(player, dir, PROBE_HEIGHTS[1]))) return false;
        return runnable(player, probePos(player, dir, PROBE_HEIGHTS[0]))
                || runnable(player, probePos(player, dir, PROBE_HEIGHTS[2]));
    }

    private static void spawnDust(LocalPlayer player, Direction dir, int count) {
        BlockState wall = wallState(player, dir);
        if (wall == null || wall.isAir()) return;
        for (int i = 0; i < count; i++) {
            player.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, wall),
                    player.getX() + dir.getStepX() * 0.35D + (player.getRandom().nextDouble() - 0.5D) * 0.3D,
                    player.getY() + 0.6D + player.getRandom().nextDouble() * 0.6D,
                    player.getZ() + dir.getStepZ() * 0.35D + (player.getRandom().nextDouble() - 0.5D) * 0.3D,
                    0.0D, 0.05D, 0.0D);
        }
    }

    private static void send(int phase, Direction dir) {
        try {
            ClientPlayNetworking.send(new ArcanumPackets.WallRunPayload(phase, dir.get2DDataValue()));
        } catch (Exception ignored) {}
    }
}
