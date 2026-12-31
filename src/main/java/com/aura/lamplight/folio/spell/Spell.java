package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.component.ModDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public abstract class Spell {

    private final Identifier id;
    private final Component name;
    private final SpellSchool school;
    private final int manaCost;
    private final int castTime;
    private final int cooldownTicks;
    private final boolean interruptible;
    private final boolean channeled;

    protected Spell(final Identifier id, final Component name, final SpellSchool school) {
        this(id, name, school, 10, 20, 40, true, false);
    }

    protected Spell(
        final Identifier id,
        final Component name,
        final SpellSchool school,
        final int manaCost,
        final int castTime,
        final int cooldownTicks,
        final boolean interruptible
    ) {
        this(id, name, school, manaCost, castTime, cooldownTicks, interruptible, false);
    }

    protected Spell(
        final Identifier id,
        final Component name,
        final SpellSchool school,
        final int manaCost,
        final int castTime,
        final int cooldownTicks,
        final boolean interruptible,
        final boolean channeled
    ) {
        this.id = id;
        this.name = name;
        this.school = school;
        this.manaCost = manaCost;
        this.castTime = castTime;
        this.cooldownTicks = cooldownTicks;
        this.interruptible = interruptible;
        this.channeled = channeled;
    }

    public final SpellSchool school() {
        return school;
    }

    public final Identifier id() {
        return id;
    }

    public final Component name() {
        return name;
    }

    public final int manaCost() {
        return manaCost;
    }

    public final int castTime() {
        return castTime;
    }

    public final int cooldownTicks() {
        return cooldownTicks;
    }

    public final boolean interruptible() {
        return interruptible;
    }

    public final boolean channeled() {
        return channeled;
    }

    public int maxLevel() {
        return 1;
    }

    public int defaultLevel() {
        return maxLevel();
    }

    public final int clampLevel(final int level) {
        return Mth.clamp(level, 1, Math.max(1, maxLevel()));
    }

    public final int levelOf(final ItemStack stack) {
        Integer stored = stack.get(ModDataComponents.SPELL_LEVEL);
        int level = stored == null ? defaultLevel() : stored;
        Integer storedMax = stack.get(ModDataComponents.SPELL_MAX_LEVEL);
        int max = storedMax == null ? maxLevel() : Math.min(storedMax, maxLevel());
        return Mth.clamp(level, 1, Math.max(1, max));
    }

    public int cooldownTicks(final int level) {
        return cooldownTicks;
    }

    public int cooldownTicks(final int level, final int activeTicks) {
        return cooldownTicks(level);
    }

    public static int tier(final int level, final int... values) {
        return values[Mth.clamp(level - 1, 0, values.length - 1)];
    }

    public static double tierD(final int level, final double... values) {
        return values[Mth.clamp(level - 1, 0, values.length - 1)];
    }

    public @Nullable TargetProfile targeting(final int level) {
        return null;
    }

    public CastPose pose() {
        return switch (type()) {
            case CHARGE -> CastPose.HOLD;
            case CHANNELED -> CastPose.SPREAD;
            default -> CastPose.PALM;
        };
    }

    public SpellType type() {
        return channeled ? SpellType.CHANNELED : SpellType.NORMAL;
    }

    public Component description() {
        return Component.translatable(id.toLanguageKey("spell") + ".desc");
    }

    /** Why this caster cannot start the spell from a spellbook right now, or null if they can. */
    public @Nullable Component castBlocker(final Player caster) {
        return null;
    }

    public abstract void cast(ServerLevel level, Player caster, ItemStack sourceItem);

    public void castStarted(final ServerLevel level, final Player caster) {
    }

    public void castCancelled(final ServerLevel level, final Player caster) {
    }

    public void castTick(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
    }

    @Override
    public String toString() {
        return "Spell[" + id + "]";
    }
}
