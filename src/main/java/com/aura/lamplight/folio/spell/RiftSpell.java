package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.entity.RiftEntity;
import com.aura.lamplight.folio.server.FolioManaHandler;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class RiftSpell extends ChargeSpell {

    public static final Identifier ID = Folio.id("rift");

    private static final int FULL_CHARGE_HOLD_TICKS = 100;
    private static final double CHARGE_MANA_PER_TICK = 0.4D;
    private static final float MIN_OPEN_CHARGE = 0.5F;

    private static final Map<UUID, RiftEntity> CHARGING = new HashMap<>();

    public RiftSpell() {
        super(ID, Component.translatable("spell.lamplight.rift"), SpellSchool.ARCANE, 24, 20 * 20, false);
    }

    @Override
    public int maxLevel() {
        return 5;
    }

    @Override
    public int defaultLevel() {
        return 3;
    }

    @Override
    public int maxChargeTicks() {
        return RiftEntity.MAX_CHARGE_TICKS;
    }

    @Override
    public int maxHoldTicks() {
        return RiftEntity.MAX_CHARGE_TICKS + FULL_CHARGE_HOLD_TICKS;
    }

    @Override
    public float chargeProgress(final Player caster, final int heldTicks) {
        RiftEntity rift = CHARGING.get(caster.getUUID());
        return rift == null ? 0.0F : rift.charge();
    }

    public static boolean isChargingRiftOf(final Entity owner, final RiftEntity rift) {
        return CHARGING.get(owner.getUUID()) == rift;
    }

    @Override
    public void chargeStart(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin) {
        RiftEntity stale = CHARGING.remove(caster.getUUID());
        if (stale != null) {
            stale.discard();
        }

        RiftEntity rift = new RiftEntity(level, caster, levelOf(source));
        CHARGING.put(caster.getUUID(), rift);
        level.addFreshEntity(rift);

        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
            SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 0.5F);
    }

    @Override
    public boolean chargeTick(
        final ServerLevel level,
        final Player caster,
        final ItemStack source,
        final CastOrigin origin,
        final int heldTicks
    ) {
        RiftEntity rift = CHARGING.get(caster.getUUID());
        if (rift == null || rift.isRemoved()) {
            CHARGING.remove(caster.getUUID());
            return false;
        }

        if (!rift.isFullyCharged() && !rift.isStarved()) {
            boolean paid = origin == CastOrigin.SCROLL || FolioManaHandler.spend(caster, CHARGE_MANA_PER_TICK);
            if (paid) {
                rift.addChargeTick();
                if (rift.isFullyCharged()) {
                    level.playSound(null, rift.getX(), rift.getY(), rift.getZ(),
                        SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 1.0F, 0.6F);
                }
            } else {
                rift.setStarved(true);
                if (caster instanceof ServerPlayer player) {
                    player.sendSystemMessage(
                        Component.translatable("message.lamplight.spellbook.no_mana").withStyle(ChatFormatting.RED), true);
                }
            }
        }

        if (heldTicks % 8 == 0) {
            level.playSound(null, rift.getX(), rift.getY(), rift.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE,
                SoundSource.PLAYERS, 0.5F + rift.charge() * 0.6F, 0.4F + rift.charge() * 0.8F);
        }
        return true;
    }

    @Override
    public void chargeRelease(
        final ServerLevel level,
        final Player caster,
        final ItemStack source,
        final CastOrigin origin,
        final int heldTicks
    ) {
        RiftEntity rift = CHARGING.remove(caster.getUUID());
        if (rift == null || rift.isRemoved()) {
            return;
        }
        if (rift.charge() < MIN_OPEN_CHARGE) {
            rift.fizzle();
        } else {
            rift.open();
        }
    }

    @Override
    public void chargeCancel(final ServerLevel level, final Player caster, final CastOrigin origin) {
        RiftEntity rift = CHARGING.remove(caster.getUUID());
        if (rift != null && !rift.isRemoved()) {
            rift.fizzle();
        }
    }
}
