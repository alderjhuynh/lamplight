package com.aura.lamplight.tinkerer.charm;

import com.aura.lamplight.Lamplight;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.objects.Object2DoubleArrayMap;
import it.unimi.dsi.fastutil.objects.Object2DoubleMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.registries.BuiltInRegistries;

public final class CharmAggregate {

	public record Entry(Identifier slotId, ItemStack stack) {}

	public static final double REPEAT_FALLOFF = 0.5;

	private static final class Stacked {
		private final DoubleArrayList parts = new DoubleArrayList();
		private double cap;

		private Stacked(final double cap) {
			this.cap = cap;
		}

		private void add(final double value) {
			this.parts.add(value);
		}

		private void add(final double value, final double limit) {
			this.cap = Math.min(this.cap, limit);
			this.add(value);
		}

		private double sum() {
			double[] sorted = this.parts.toDoubleArray();
			Arrays.sort(sorted);
			double total = 0.0;
			double weight = 1.0;
			for (int i = sorted.length - 1; i >= 0; i--) {
				total += sorted[i] * weight;
				weight *= REPEAT_FALLOFF;
			}
			return total;
		}

		private double value() {
			return Math.min(this.cap, this.sum());
		}
	}

	private static final class ResistBucket {
		private final Stacked fraction = new Stacked(1.0);
		private final List<ResistCharmEffect> effects = new ArrayList<>();

		private void add(ResistCharmEffect resist, double potency) {
			this.fraction.add(resist.fraction() * potency, resist.cap());
			this.effects.add(resist);
		}

		private boolean matches(Holder<DamageType> type) {
			return this.effects.stream().anyMatch(effect -> effect.matches(type));
		}

		private double reduce(Holder<DamageType> type) {
			return matches(type) ? this.fraction.value() : 0.0;
		}
	}

	private final Object2ObjectMap<Holder<Attribute>, Map<AttributeModifier.Operation, Stacked>> attributes = new Object2ObjectArrayMap<>();
	private final Stacked igniteChance = new Stacked(1.0);
	private final Stacked igniteSeconds = new Stacked(Double.MAX_VALUE);
	private final Stacked critChance = new Stacked(1.0);
	private final Stacked critBonus = new Stacked(Double.MAX_VALUE);
	private final List<ResistBucket> resistBuckets = new ArrayList<>();
	private final Object2ObjectMap<Holder<MobEffect>, Stacked> cleanseRates = new Object2ObjectArrayMap<>();

	public static CharmAggregate of(final List<Entry> worn) {
		CharmAggregate aggregate = new CharmAggregate();
		for (Entry entry : worn) {
			ResolvedCharm charm = ResolvedCharm.of(entry.stack());
			if (charm != null) {
				charm.mergeInto(aggregate);
			}
		}
		return aggregate;
	}

	public void mergeInset(final CharmEffect effect, final double potency) {
		if (effect instanceof AlloyCharmEffect) {
			return;
		}
		if (effect instanceof AttributeCharmEffect attr) {
			this.attributes.computeIfAbsent(attr.attribute(), k -> new EnumMap<>(AttributeModifier.Operation.class))
					.computeIfAbsent(attr.operation(), k -> new Stacked(Double.MAX_VALUE))
					.add(attr.amount() * potency);
		} else if (effect instanceof IgniteCharmEffect ignite) {
			this.igniteChance.add(ignite.chance() * potency, ignite.capChance());
			this.igniteSeconds.add(ignite.seconds() * potency, ignite.capSeconds());
		} else if (effect instanceof CritCharmEffect crit) {
			this.critChance.add(crit.chance() * potency, crit.capChance());
			this.critBonus.add(crit.bonus() * potency, crit.capBonus());
		} else if (effect instanceof ResistCharmEffect resist) {
			mergeResistance(resist, potency);
		} else if (effect instanceof CleanseCharmEffect cleanse) {
			for (Holder<MobEffect> matched : cleanse.effects()) {
				this.cleanseRates.computeIfAbsent(matched, key -> new Stacked(1.0))
						.add(cleanse.ratePerPotency() * potency, cleanse.cap());
			}
		}
	}

	private void mergeResistance(final ResistCharmEffect resist, final double potency) {
		for (ResistBucket bucket : this.resistBuckets) {
			ResistCharmEffect first = bucket.effects.get(0);
			if (first.types().equals(resist.types()) && first.tags().equals(resist.tags())) {
				bucket.add(resist, potency);
				return;
			}
		}
		ResistBucket fresh = new ResistBucket();
		fresh.add(resist, potency);
		this.resistBuckets.add(fresh);
	}

	public double igniteChance() {
		return this.igniteChance.value();
	}

	public double igniteChanceUncapped() {
		return this.igniteChance.sum();
	}

	public double igniteSeconds() {
		return this.igniteSeconds.value();
	}

	public double critChance() {
		return this.critChance.value();
	}

	public double critChanceUncapped() {
		return this.critChance.sum();
	}

	public double critBonus() {
		return this.critBonus.value();
	}

	public double critBonusUncapped() {
		return this.critBonus.sum();
	}

	public Object2DoubleMap<Holder<MobEffect>> cleanseRates() {
		Object2DoubleMap<Holder<MobEffect>> clamped = new Object2DoubleArrayMap<>();
		for (Object2ObjectMap.Entry<Holder<MobEffect>, Stacked> entry : this.cleanseRates.object2ObjectEntrySet()) {
			clamped.put(entry.getKey(), entry.getValue().value());
		}
		return clamped;
	}

	public double resist(final Holder<DamageType> type) {
		double total = 0.0;
		for (ResistBucket bucket : this.resistBuckets) {
			total += bucket.reduce(type);
		}
		return Math.min(total, 1.0);
	}

	public record ResistGroup(List<Identifier> types, List<TagKey<DamageType>> tags, double fraction) {}

	public record AttributeGroup(Holder<Attribute> attribute, AttributeModifier.Operation operation, double amount) {}

	public List<AttributeGroup> attributeGroups() {
		List<AttributeGroup> groups = new ArrayList<>();
		for (Map.Entry<Holder<Attribute>, Map<AttributeModifier.Operation, Stacked>> entry : this.attributes.entrySet()) {
			for (Map.Entry<AttributeModifier.Operation, Stacked> mod : entry.getValue().entrySet()) {
				double amount = mod.getValue().value();
				if (amount != 0.0) {
					groups.add(new AttributeGroup(entry.getKey(), mod.getKey(), amount));
				}
			}
		}
		return groups;
	}

	public List<ResistGroup> resistGroups() {
		List<ResistGroup> groups = new ArrayList<>();
		for (ResistBucket bucket : this.resistBuckets) {
			ResistCharmEffect first = bucket.effects.get(0);
			groups.add(new ResistGroup(first.types(), first.tags(), bucket.fraction.value()));
		}
		return groups;
	}

	public static Identifier modifierId(final Holder<Attribute> attribute, final AttributeModifier.Operation operation) {
		String path = attribute.unwrapKey().map(key -> key.identifier().getPath()).orElse("unknown");
		return Lamplight.id("charm/" + path + "/" + operation.name().toLowerCase(Locale.ROOT));
	}

	public void applyAttributes(final LivingEntity entity) {
		for (AttributeGroup group : this.attributeGroups()) {
			AttributeInstance instance = entity.getAttribute(group.attribute());
			if (instance == null) {
				continue;
			}
			Identifier id = modifierId(group.attribute(), group.operation());
			instance.addOrUpdateTransientModifier(new AttributeModifier(id, group.amount(), group.operation()));
		}
	}

	public static void stripAttributes(final LivingEntity entity) {
		for (var entry : BuiltInRegistries.ATTRIBUTE.entrySet()) {
			Holder<Attribute> holder = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(entry.getValue());
			AttributeInstance instance = entity.getAttribute(holder);
			if (instance == null) {
				continue;
			}
			for (AttributeModifier modifier : Set.copyOf(instance.getModifiers())) {
				if (modifier.id().getNamespace().equals(Lamplight.MOD_ID) && modifier.id().getPath().startsWith("charm/")) {
					instance.removeModifier(modifier.id());
				}
			}
		}
	}

	public boolean isEmpty() {
		return this.attributes.isEmpty()
				&& this.igniteChance.parts.isEmpty()
				&& this.igniteSeconds.parts.isEmpty()
				&& this.critChance.parts.isEmpty()
				&& this.resistBuckets.isEmpty()
				&& this.cleanseRates.isEmpty();
	}
}
