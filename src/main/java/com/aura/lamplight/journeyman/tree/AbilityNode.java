package com.aura.lamplight.journeyman.tree;

import com.aura.lamplight.journeyman.ability.AbilityId;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record AbilityNode(
	String id,
	Branch branch,
	NodeType type,
	int cost,
	int level,
	double x,
	double y,
	List<String> parents,
	boolean anyParent,
	int minBranchPoints,
	Set<String> exclusive,
	Map<Stat, Double> stats,
	AbilityId ability,
	AbilityId modifies,
	String mod,
	String unlock,
	String icon
) {
	public AbilityNode {
		parents = List.copyOf(parents);
		exclusive = Set.copyOf(exclusive);
		EnumMap<Stat, Double> copy = new EnumMap<>(Stat.class);
		copy.putAll(stats);
		stats = java.util.Collections.unmodifiableMap(copy);
	}

	public String nameKey() {
		return "journeyman.node." + id + ".name";
	}

	public String descKey() {
		return "journeyman.node." + id + ".desc";
	}

	public boolean isRoot() {
		return parents.isEmpty();
	}
}
