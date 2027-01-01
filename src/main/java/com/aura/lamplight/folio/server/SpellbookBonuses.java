package com.aura.lamplight.folio.server;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.attribute.FolioAttributes;
import com.aura.lamplight.folio.effect.SpellMagicSource;
import com.aura.lamplight.folio.entity.FireballEntity;
import com.aura.lamplight.folio.item.SpellbookItem;
import com.aura.lamplight.folio.item.SpellbookTier;
import com.aura.lamplight.folio.spell.Spell;
import com.aura.lamplight.folio.spell.SpellSchool;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

public final class SpellbookBonuses {
    private SpellbookBonuses() {}

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                refresh(player);
            }
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> refresh(handler.player));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> refresh(newPlayer));
    }

    public static @Nullable SpellbookTier worn(final Player player) {
        SpellbookItem.Equipped equipped = SpellbookItem.findEquipped(player);
        if (equipped == null || !(equipped.stack().getItem() instanceof SpellbookItem book)) {
            return null;
        }
        return book instanceof com.aura.lamplight.folio.warlock.IdolItem
            ? com.aura.lamplight.folio.warlock.Warlocks.tier(player)
            : book.tier();
    }

    public static float schoolPower(final LivingEntity caster, final @Nullable SpellSchool school) {
        if (school == null || !(caster instanceof Player player)) {
            return 1.0F;
        }
        SpellbookTier tier = worn(player);
        return tier == null || tier.school() != school ? 1.0F : (float) (1.0D + tier.schoolDamage());
    }

    public static double cooldownScale(final Player player, final Spell spell) {
        SpellbookTier tier = worn(player);
        if (tier == null) {
            return 1.0D;
        }
        double scale = 1.0D - tier.cooldownReduction();
        if (tier.school() == spell.school()) {
            scale *= 1.0D - tier.schoolCooldown();
        }
        return scale;
    }

    public static @Nullable SpellSchool schoolOf(final DamageSource source) {
        if (source.getDirectEntity() instanceof FireballEntity || source instanceof SpellMagicSource) {
            return SpellSchool.FLAME;
        }
        String path = source.typeHolder().unwrapKey()
            .filter(key -> key.identifier().getNamespace().equals(Folio.MOD_ID))
            .map(key -> key.identifier().getPath())
            .orElse("");
        return switch (path) {
            case "folio_burn", "folio_burn_explosion" -> SpellSchool.FLAME;
            case "folio_bleed", "folio_rupture" -> SpellSchool.BLOOD;
            case "folio_shock_chain" -> SpellSchool.LIGHTNING;
            case "folio_retribution" -> SpellSchool.HOLY;
            default -> {
                for (SpellSchool school : SpellSchool.values()) {
                    if (path.equals("folio_" + school.id())) {
                        yield school;
                    }
                }
                yield null;
            }
        };
    }

    private static void refresh(final ServerPlayer player) {
        SpellbookItem.Equipped equipped = SpellbookItem.findEquipped(player);
        if (equipped != null && SpellbookItem.ejectOverflow(player, equipped.stack())) {
            equipped.sync(player);
        }
        SpellbookTier tier = worn(player);
        apply(player, FolioAttributes.MAX_MANA, "max_mana",
            tier == null ? 0.0D : tier.maxMana(), AttributeModifier.Operation.ADD_VALUE);
        apply(player, FolioAttributes.MANA_REGEN, "mana_regen",
            tier == null ? 0.0D : tier.manaRegen(), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        apply(player, FolioAttributes.SPELL_DAMAGE, "spell_damage",
            tier == null ? 0.0D : tier.spellDamage(), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    private static void apply(final ServerPlayer player, final Attribute attribute, final String name,
                              final double amount, final AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(attribute));
        if (instance == null) {
            return;
        }
        AttributeModifier modifier = new AttributeModifier(Folio.id("spellbook/" + name), amount, operation);
        if (amount == 0.0D) {
            instance.removeModifier(modifier.id());
        } else if (!modifier.equals(instance.getModifier(modifier.id()))) {
            instance.addOrUpdateTransientModifier(modifier);
        }
    }
}
