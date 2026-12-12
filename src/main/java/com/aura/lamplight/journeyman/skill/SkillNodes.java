package com.aura.lamplight.journeyman.skill;

import com.aura.lamplight.journeyman.ability.AbilityId;
import com.aura.lamplight.journeyman.tree.AbilityNode;
import com.aura.lamplight.journeyman.tree.AbilityTree;
import com.aura.lamplight.journeyman.tree.Stat;
import com.mojang.serialization.Codec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class SkillNodes {
	public static final SkillNodes EMPTY = new SkillNodes(Set.of());

	public static final Codec<SkillNodes> CODEC = Codec.STRING.listOf().xmap(SkillNodes::new, SkillNodes::toList);
	public static final StreamCodec<io.netty.buffer.ByteBuf, SkillNodes> STREAM_CODEC =
		ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).map(SkillNodes::new, SkillNodes::toList);

	private final Set<String> ids;
	private volatile double[] stats;
	private volatile Set<AbilityId> abilities;
	private volatile Set<String> mods;
	private volatile Set<String> unlocks;

	public SkillNodes(final java.util.Collection<String> ids) {
		this.ids = Collections.unmodifiableSet(new HashSet<>(ids));
	}

	public Set<String> ids() {
		return ids;
	}

	public boolean has(final String id) {
		return ids.contains(id);
	}

	public SkillNodes with(final String id) {
		Set<String> copy = new HashSet<>(ids);
		copy.add(id);
		return new SkillNodes(copy);
	}

	private List<String> toList() {
		return new ArrayList<>(ids);
	}

	public double stat(final Stat stat) {
		return stats()[stat.ordinal()];
	}

	private double[] stats() {
		double[] local = stats;
		if (local == null) {
			AbilityTree tree = AbilityTree.get();
			double[] sums = new double[Stat.values().length];
			for (String id : ids) {
				AbilityNode node = tree.node(id);
				if (node != null) {
					for (var e : node.stats().entrySet()) {
						sums[e.getKey().ordinal()] += e.getValue();
					}
				}
			}
			stats = sums;
			local = sums;
		}
		return local;
	}

	public boolean hasAbility(final AbilityId ability) {
		Set<AbilityId> local = abilities;
		if (local == null) {
			EnumSet<AbilityId> set = EnumSet.noneOf(AbilityId.class);
			AbilityTree tree = AbilityTree.get();
			for (String id : ids) {
				AbilityNode node = tree.node(id);
				if (node != null && node.ability() != null) {
					set.add(node.ability());
				}
			}
			abilities = local = set;
		}
		return local.contains(ability);
	}

	public boolean hasMod(final AbilityId ability, final String mod) {
		Set<String> local = mods;
		if (local == null) {
			Set<String> set = new HashSet<>();
			AbilityTree tree = AbilityTree.get();
			for (String id : ids) {
				AbilityNode node = tree.node(id);
				if (node != null && node.modifies() != null) {
					set.add(node.modifies().id() + ":" + node.mod());
				}
			}
			mods = local = set;
		}
		return local.contains(ability.id() + ":" + mod);
	}

	public boolean hasUnlock(final String key) {
		Set<String> local = unlocks;
		if (local == null) {
			Set<String> set = new HashSet<>();
			AbilityTree tree = AbilityTree.get();
			for (String id : ids) {
				AbilityNode node = tree.node(id);
				if (node != null && !node.unlock().isEmpty()) {
					set.add(node.unlock());
				}
			}
			unlocks = local = set;
		}
		return local.contains(key);
	}

	@Override
	public boolean equals(final Object o) {
		return o instanceof SkillNodes other && other.ids.equals(ids);
	}

	@Override
	public int hashCode() {
		return ids.hashCode();
	}
}
