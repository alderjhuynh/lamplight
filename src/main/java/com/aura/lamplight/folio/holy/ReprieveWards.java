package com.aura.lamplight.folio.holy;

import com.aura.lamplight.folio.effect.FolioDamageTypes;
import com.aura.lamplight.folio.effect.SideDamage;
import com.aura.lamplight.folio.fx.Fx;
import com.aura.lamplight.folio.fx.FxSprite;
import com.aura.lamplight.folio.server.SpellKit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class ReprieveWards {
    private ReprieveWards() {}

    private static final class Debt {
        final float perPulse;
        int pulses;

        Debt(final float perPulse, final int pulses) {
            this.perPulse = perPulse;
            this.pulses = pulses;
        }
    }

    private static final class Ward {
        final UUID target;
        long end;
        final int trickleTicks;
        final List<Debt> debts = new ArrayList<>();

        Ward(final UUID target, final long end, final int trickleTicks) {
            this.target = target;
            this.end = end;
            this.trickleTicks = trickleTicks;
        }

        float owed() {
            float total = 0.0F;
            for (Debt d : debts) {
                total += d.perPulse * d.pulses;
            }
            return total;
        }
    }

    private static final Map<UUID, Ward> WARDS = new HashMap<>();
    private static boolean paying;
    private static final int PULSE = 10;

    public static void registerHooks() {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> WARDS.remove(handler.getPlayer().getUUID()));
        com.aura.lamplight.folio.effect.DamageEffectHooks.registerModifier((level, target, source, damage) -> {
            Ward ward = WARDS.get(target.getUUID());
            if (ward == null || paying || damage <= 0.0F || level.getGameTime() > ward.end
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return damage;
            }
            int pulses = Math.max(1, ward.trickleTicks / PULSE);
            ward.debts.add(new Debt(damage / pulses, pulses));
            Fx fx = Fx.on(level);
            Vec3 c = target.getBoundingBox().getCenter();
            fx.burst(c, 0xFFD23F, 0.6F);
            fx.ring(FxSprite.RING_SOFT, c, source.getEntity() == null ? new Vec3(0.0D, 1.0D, 0.0D)
                : source.getEntity().position().subtract(c).normalize(), 0xFFF2B0, 1.8F, 6);
            SpellKit.sound(level, target, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8F, 1.6F);
            return 0.0F;
        });
    }

    public static boolean isWarded(final Entity entity) {
        Ward ward = WARDS.get(entity.getUUID());
        return ward != null && entity.level().getGameTime() <= ward.end;
    }

    public static void start(final ServerLevel level, final LivingEntity target, final int duration, final int trickleTicks) {
        Ward ward = new Ward(target.getUUID(), level.getGameTime() + duration, trickleTicks);
        Ward old = WARDS.put(target.getUUID(), ward);
        if (old != null) {
            ward.debts.addAll(old.debts);
        }
        Fx fx = Fx.on(level);
        int[] age = {0};
        SpellKit.every(0, () -> {
            if (WARDS.get(target.getUUID()) != ward || !(level.getEntity(ward.target) instanceof LivingEntity t) || !t.isAlive()) {
                return false;
            }
            age[0]++;
            long now = level.getGameTime();
            boolean active = now <= ward.end;
            if (!active && ward.debts.isEmpty()) {
                WARDS.remove(ward.target, ward);
                fx.ring(FxSprite.RING_SOFT, t.position().add(0.0D, 0.1D, 0.0D), new Vec3(0.0D, 1.0D, 0.0D), 0xFFD23F, 2.0F, 10);
                return false;
            }
            if (age[0] % 3 == 0) {
                double a = age[0] * 0.5D;
                double r = t.getBbWidth() * 0.65D;
                double owedGlow = Math.min(1.0D, ward.owed() / 20.0D);
                Vec3 at = t.position().add(Math.cos(a) * r, (age[0] % 20) / 20.0D * t.getBbHeight(), Math.sin(a) * r);
                fx.glow(at, owedGlow > 0.3D ? 0xFFB020 : 0xFFE680, (float) (0.28D + owedGlow * 0.2D), 6, Vec3.ZERO);
            }
            if (age[0] % PULSE == 0 && !ward.debts.isEmpty()) {
                float pay = 0.0F;
                for (Debt d : ward.debts) {
                    pay += d.perPulse;
                    d.pulses--;
                }
                ward.debts.removeIf(d -> d.pulses <= 0);
                paying = true;
                try {
                    SideDamage.deal(level, t, FolioDamageTypes.HOLY, null, pay);
                } finally {
                    paying = false;
                }
                fx.sparks(t.getBoundingBox().getCenter(), 3, 0.1D, 0xFFB020, 0.08F, 8);
            }
            if (age[0] % 5 == 0 && t instanceof ServerPlayer player) {
                float owed = ward.owed();
                player.sendSystemMessage(Component.translatable("message.lamplight.reprieve.owed", String.format("%.1f", owed))
                    .withStyle(owed > 0 ? net.minecraft.ChatFormatting.GOLD : net.minecraft.ChatFormatting.YELLOW), true);
            }
            return true;
        });
    }

    public static void erase(final LivingEntity entity) {
        Ward ward = WARDS.get(entity.getUUID());
        if (ward == null || ward.debts.isEmpty() || !(entity.level() instanceof ServerLevel level)) {
            return;
        }
        ward.debts.clear();
        Fx fx = Fx.on(level);
        fx.flash(entity.getBoundingBox().getCenter(), 0xFFF2B0, 2.5F, 6);
        fx.ring(FxSprite.RING_THIN, entity.position().add(0.0D, 0.1D, 0.0D), new Vec3(0.0D, 1.0D, 0.0D), 0xFFD23F, 2.4F, 10);
        SpellKit.sound(level, entity, SoundEvents.BEACON_POWER_SELECT, 0.8F, 1.8F);
    }
}
