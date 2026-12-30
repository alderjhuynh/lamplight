package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.fx.Fx;
import com.aura.lamplight.folio.fx.FxSprite;
import com.aura.lamplight.folio.server.PhasewalkState;
import com.aura.lamplight.folio.server.SpellKit;
import com.aura.lamplight.folio.server.TimedBuffs;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class PhasewalkSpell extends Spell {
    private static final Identifier SLOW_ID = Folio.id("phasewalk_slow");
    private static final int SEARCH_RADIUS = 8;
    private static final double MIN_SPEED_FACTOR = 0.08D;
    private static final double HARDNESS_WEIGHT = 0.35D;

    public PhasewalkSpell() {
        super(Folio.id("phasewalk"), Component.translatable("spell.lamplight.phasewalk"),
            SpellSchool.ARCANE, 26, 0, 20 * 30, true);
    }

    @Override public int maxLevel() { return 5; }
    @Override public int defaultLevel() { return 3; }
    @Override public CastPose pose() { return CastPose.SIGIL; }
    static int duration(final int level) { return tier(level, 20 * 6, 20 * 8, 20 * 10, 20 * 13, 20 * 16); }

    @Override
    public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
        if (!(caster instanceof ServerPlayer player)) {
            return;
        }
        if (player.isPassenger() || player.isSleeping()) {
            SpellKit.fail(player, "phasewalk.cannot");
            return;
        }
        int spellLevel = levelOf(sourceItem);
        PhasewalkState.set(player, true);
        if ((Object) player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            com.aura.lamplight.puppeteer.PlayerAnimationTracker.playOnce(serverPlayer, com.aura.lamplight.puppeteer.Puppeteer.id("phasewalk_enter"));
        }
        burst(level, player.position());
        SpellKit.sound(level, player, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 0.5F);
        SpellKit.sound(level, player, SoundEvents.ENDERMAN_TELEPORT, 0.6F, 0.6F);

        TimedBuffs.start(player, this, spellLevel, duration(spellLevel), true, new TimedBuffs.Listener() {
            private double appliedFactor = 1.0D;
            private boolean warned;

            @Override
            public void onTick(final ServerPlayer p, final TimedBuffs.Buff buff) {
                ServerLevel lvl = (ServerLevel) p.level();
                float hardness = PhasewalkState.maxHardness(lvl, p.getBoundingBox());
                double factor = hardness <= 0.0F ? 1.0D : Math.max(MIN_SPEED_FACTOR, 1.0D / (1.0D + hardness * HARDNESS_WEIGHT));
                if (Math.abs(factor - appliedFactor) > 0.01D) {
                    appliedFactor = factor;
                    applySlow(p, factor);
                }
                if (hardness > 0.0F && p.tickCount % 6 == 0) {
                    Fx.on(lvl).glow(p.position().add(0.0D, 1.0D, 0.0D).add(Fx.randomDirection(lvl.getRandom()).scale(0.5D)),
                        Fx.Palette.ARCANE.highlight(), 0.15F, 8, Vec3.ZERO);
                    if (p.tickCount % 12 == 0) {
                        SpellKit.sound(lvl, p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.4F, 0.6F + Math.min(0.8F, hardness * 0.05F));
                    }
                }
                long now = lvl.getGameTime();
                int remaining = buff.remainingTicks(now);
                if (remaining <= 60 && !warned) {
                    warned = true;
                    SpellKit.sound(lvl, p, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8F, 1.6F);
                }
                if (remaining <= 2 && isEmbedded(p) && findExit(p) == null) {
                    buff.extendTo(now + 20);
                    p.sendSystemMessage(Component.translatable("message.lamplight.spell.phasewalk.no_exit").withStyle(net.minecraft.ChatFormatting.RED), true);
                }
            }

            @Override
            public void onEnd(final ServerPlayer p, final TimedBuffs.Buff buff, final boolean expired) {
                PhasewalkState.set(p, false);
                if (p.isAlive()) {
                    com.aura.lamplight.puppeteer.PlayerAnimationTracker.playOnce(p, com.aura.lamplight.puppeteer.Puppeteer.id("phasewalk_exit"));
                }
                clearSlow(p);
                if (p.isAlive() && !p.isRemoved() && isEmbedded(p)) {
                    Vec3 exit = findExit(p);
                    if (exit != null) {
                        p.teleportTo(exit.x, exit.y, exit.z);
                        p.setDeltaMovement(Vec3.ZERO);
                        p.hurtMarked = true;
                    }
                }
                p.fallDistance = 0.0F;
                if (p.level() instanceof ServerLevel lvl) {
                    burst(lvl, p.position());
                    SpellKit.sound(lvl, p, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.0F, 0.6F);
                }
            }
        });
    }

    private static void applySlow(final ServerPlayer player, final double factor) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        speed.removeModifier(SLOW_ID);
        if (factor < 0.999D) {
            speed.addTransientModifier(new AttributeModifier(
                SLOW_ID, factor - 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static void clearSlow(final ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(SLOW_ID);
        }
    }

    private static boolean isEmbedded(final ServerPlayer player) {
        return !((ServerLevel) player.level()).noBlockCollision(player, player.getBoundingBox());
    }

    private static Vec3 findExit(final ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        BlockPos origin = player.blockPosition();
        AABB box = player.getBoundingBox();
        double halfW = box.getXsize() / 2.0D;
        Vec3 best = null;
        double bestDist = Double.MAX_VALUE;
        for (int dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; dx++) {
            for (int dy = -SEARCH_RADIUS; dy <= SEARCH_RADIUS; dy++) {
                for (int dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; dz++) {
                    double dist = dx * dx + dy * dy + dz * dz;
                    if (dist >= bestDist) {
                        continue;
                    }
                    BlockPos feet = origin.offset(dx, dy, dz);
                    if (!level.isInWorldBounds(feet)) {
                        continue;
                    }
                    Vec3 at = new Vec3(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D);
                    AABB candidate = new AABB(at.x - halfW, at.y, at.z - halfW, at.x + halfW, at.y + box.getYsize(), at.z + halfW);
                    if (!level.noCollision(player, candidate) || level.containsAnyLiquid(candidate)) {
                        continue;
                    }
                    BlockPos below = feet.below();
                    BlockState support = level.getBlockState(below);
                    if (support.getCollisionShape(level, below).isEmpty() || !level.getWorldBorder().isWithinBounds(candidate)) {
                        continue;
                    }
                    best = at;
                    bestDist = dist;
                }
            }
        }
        return best;
    }

    private static void burst(final ServerLevel level, final Vec3 at) {
        Fx fx = Fx.on(level);
        fx.flash(at.add(0.0D, 1.0D, 0.0D), Fx.Palette.ARCANE.highlight(), 2.5F, 5);
        fx.ring(FxSprite.RING_RUNIC, at.add(0.0D, 0.1D, 0.0D), new Vec3(0.0D, 1.0D, 0.0D), Fx.Palette.ARCANE.primary(), 1.8F, 12);
        for (int i = 0; i < 6; i++) {
            fx.glow(at.add(0.0D, 1.0D, 0.0D).add(Fx.randomDirection(level.getRandom()).scale(0.6D)),
                Fx.Palette.ARCANE.highlight(), 0.2F, 12, Vec3.ZERO);
        }
    }

    public static void registerHooks() {
        PhasewalkState.init();
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            PhasewalkState.set(handler.getPlayer(), false);
            clearSlow(handler.getPlayer());
        });
    }
}
