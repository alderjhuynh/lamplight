package com.aura.lamplight.folio.warlock;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.item.SpellbookTier;
import com.aura.lamplight.folio.spell.Spell;
import com.aura.lamplight.folio.spell.SpellSchool;
import com.aura.lamplight.folio.spell.Spells;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

public final class Warlocks {
    private Warlocks() {}

    public static final AttachmentType<WarlockData> DATA = AttachmentRegistry.<WarlockData>builder()
        .persistent(WarlockData.CODEC)
        .syncWith(ByteBufCodecs.fromCodecWithRegistries(WarlockData.CODEC), AttachmentSyncPredicate.targetOnly())
        .copyOnDeath()
        .initializer(() -> WarlockData.NONE)
        .buildAndRegister(Folio.id("warlock"));

    public record Farm(long day, Map<String, Double> earned) {
        public static final Farm NONE = new Farm(-1L, Map.of());
        public static final Codec<Farm> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.LONG.fieldOf("day").forGetter(Farm::day),
            Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).fieldOf("earned").forGetter(Farm::earned)
        ).apply(i, Farm::new));
    }

    public static final AttachmentType<Farm> FARM = AttachmentRegistry.<Farm>builder()
        .persistent(Farm.CODEC)
        .copyOnDeath()
        .initializer(() -> Farm.NONE)
        .buildAndRegister(Folio.id("warlock_farm"));

    public static WarlockData data(final Player player) {
        WarlockData data = player.getAttached(DATA);
        return data == null ? WarlockData.NONE : data;
    }

    public static @Nullable SpellSchool pact(final @Nullable Entity entity) {
        return entity instanceof Player player ? data(player).pact().orElse(null) : null;
    }

    public static boolean isWarlock(final Player player) {
        return pact(player) != null;
    }

    public static WarlockData.God current(final Player player) {
        WarlockData data = data(player);
        return data.pact().map(data::god).orElse(WarlockData.God.NONE);
    }

    public static int rank(final Player player) {
        return current(player).rank();
    }

    public static int node(final @Nullable Entity entity, final String id) {
        SpellSchool pact = pact(entity);
        if (pact == null) {
            return 0;
        }
        return DevotionTree.ranks(data((Player) entity).god(pact).nodes(), id);
    }

    public static boolean has(final @Nullable Entity entity, final String id) {
        return node(entity, id) > 0;
    }

    public static boolean follows(final @Nullable Entity entity, final SpellSchool school) {
        return pact(entity) == school;
    }

    public static @Nullable SpellbookTier tier(final Player player) {
        SpellSchool pact = pact(player);
        if (pact == null) {
            return null;
        }
        int rank = rank(player);
        double power = WarlockRules.power(rank);
        if (has(player, DevotionTree.BLOOD_FRENZY) && player.getHealth() < player.getMaxHealth() * 0.4F) {
            power += 0.20D;
        }
        return new SpellbookTier(WarlockRules.SPELL_SLOTS,
            WarlockRules.maxMana(rank) + node(player, DevotionTree.MAX_MANA) * DevotionTree.MAX_MANA_PER_RANK,
            WarlockRules.manaRegen(rank) + node(player, DevotionTree.MANA_REGEN) * DevotionTree.MANA_REGEN_PER_RANK,
            0.0D, 0.0D, pact, power, WarlockRules.cooldown(rank));
    }

    public static List<Spell> spellsOf(final SpellSchool school) {
        return Spells.all().stream().filter(spell -> spell.school() == school).toList();
    }

    public static boolean mayWear(final net.minecraft.world.entity.player.Player player,
                                  final net.minecraft.world.item.ItemStack stack) {
        if (stack.getItem() instanceof IdolItem) {
            return false;
        }
        return !(stack.getItem() instanceof com.aura.lamplight.folio.item.SpellbookItem && isWarlock(player));
    }

    public static void initialize() {
        Folio.LOGGER.info("Registered warlock attachments");
    }
}
