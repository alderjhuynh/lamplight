package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.server.FolioManaHandler;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public abstract class ChanneledSpell extends ChargeSpell {

    private final double manaPerTick;
    private final Map<UUID, Integer> activeLevels = new HashMap<>();

    protected ChanneledSpell(
        final Identifier id,
        final Component name,
        final SpellSchool school,
        final int manaCost,
        final double manaPerTick,
        final int cooldownTicks,
        final boolean interruptible
    ) {
        super(id, name, school, manaCost, cooldownTicks, interruptible);
        this.manaPerTick = manaPerTick;
    }

    @Override
    public final SpellType type() {
        return SpellType.CHANNELED;
    }

    @Override
    public final boolean cooldownOnCancel() {
        return true;
    }

    public abstract int maxChannelTicks(int level);

    public double manaPerTick(final int level) {
        return manaPerTick;
    }

    @Override
    public final int maxChargeTicks() {
        return maxChannelTicks(defaultLevel());
    }

    @Override
    public final int maxHoldTicks() {
        return maxChannelTicks(defaultLevel());
    }

    @Override
    public final int maxHoldTicks(final int level) {
        return maxChannelTicks(clampLevel(level));
    }

    @Override
    public final float chargeProgress(final Player caster, final int heldTicks) {
        return chargeProgress(caster, heldTicks, defaultLevel());
    }

    @Override
    public final float chargeProgress(final Player caster, final int heldTicks, final int level) {
        return Math.max(0.0F, 1.0F - heldTicks / (float) Math.max(1, maxChannelTicks(clampLevel(level))));
    }

    protected abstract void channelStart(ServerLevel level, Player caster, ItemStack source, CastOrigin origin, int spellLevel);

    protected abstract boolean channelTick(
        ServerLevel level, Player caster, ItemStack source, CastOrigin origin, int spellLevel, int heldTicks, int remaining);

    protected abstract void channelEnd(ServerLevel level, Player caster, CastOrigin origin, int spellLevel);

    @Override
    public final void chargeStart(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin) {
        int spellLevel = levelOf(source);
        activeLevels.put(caster.getUUID(), spellLevel);
        channelStart(level, caster, source, origin, spellLevel);
    }

    @Override
    public final boolean chargeTick(
        final ServerLevel level,
        final Player caster,
        final ItemStack source,
        final CastOrigin origin,
        final int heldTicks
    ) {
        int spellLevel = levelOf(source);
        if (origin == CastOrigin.SPELLBOOK && manaPerTick(spellLevel) > 0.0D
            && !FolioManaHandler.spend(caster, manaPerTick(spellLevel))) {
            if (caster instanceof ServerPlayer player) {
                player.sendSystemMessage(
                    Component.translatable("message.lamplight.spellbook.no_mana").withStyle(ChatFormatting.RED), true);
            }
            return false;
        }
        int remaining = Math.max(0, maxChannelTicks(spellLevel) - heldTicks);
        return channelTick(level, caster, source, origin, spellLevel, heldTicks, remaining);
    }

    @Override
    public final void chargeRelease(
        final ServerLevel level,
        final Player caster,
        final ItemStack source,
        final CastOrigin origin,
        final int heldTicks
    ) {
        channelEnd(level, caster, origin, activeLevels.getOrDefault(caster.getUUID(), levelOf(source)));
        activeLevels.remove(caster.getUUID());
    }

    @Override
    public final void chargeCancel(final ServerLevel level, final Player caster, final CastOrigin origin) {
        channelEnd(level, caster, origin, activeLevels.getOrDefault(caster.getUUID(), defaultLevel()));
        activeLevels.remove(caster.getUUID());
    }
}
