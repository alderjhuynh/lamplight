package com.aura.lamplight.journeyman.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import java.util.Set;

import org.junit.jupiter.api.Test;

public final class AbilityTreeTest {
	private static AbilityTree tree() {
		return AbilityTree.parse(new StringReader("""
			{"nodes": [
			  {"id": "core.vigor", "branch": "core", "type": "passive", "cost": 0, "level": 1},
			  {"id": "core.might", "branch": "core", "type": "passive", "cost": 0, "level": 3,
			   "stats": {"melee_damage_pct": 0.03}},
			  {"id": "core.resolve", "branch": "core", "type": "passive", "cost": 0, "level": 10,
			   "parents": ["core.vigor"]},
			  {"id": "core.combo", "branch": "core", "type": "passive", "cost": 0, "level": 18,
			   "parents": ["core.vigor", "core.might"], "any": true},
			  {"id": "core.paid", "branch": "core", "type": "passive", "cost": 2, "level": 5}
			]}
			"""));
	}

	@Test
	void zeroCostAndLevelsParse() {
		AbilityTree tree = tree();
		assertTrue(tree.errors().isEmpty());
		assertEquals(5, tree.size());
		assertEquals(0, tree.node("core.vigor").cost());
		assertEquals(1, tree.node("core.vigor").level());
		assertEquals(10, tree.node("core.resolve").level());
	}

	@Test
	void coreNodesAreFreeButStillLevelGated() {
		AbilityTree tree = tree();
		assertEquals(AbilityTree.Check.OK, tree.check(Set.of(), "core.vigor", 0, 1));
		assertEquals(AbilityTree.Check.LEVEL, tree.check(Set.of("core.vigor"), "core.resolve", 0, 9));
		assertEquals(AbilityTree.Check.OK, tree.check(Set.of("core.vigor"), "core.resolve", 0, 10));
	}

	@Test
	void paidNodesStillNeedPoints() {
		AbilityTree tree = tree();
		assertEquals(AbilityTree.Check.NO_POINTS, tree.check(Set.of(), "core.paid", 1, 5));
		assertEquals(AbilityTree.Check.OK, tree.check(Set.of(), "core.paid", 2, 5));
	}

	@Test
	void spentOnlyCountsNodesThatCostPoints() {
		AbilityTree tree = tree();
		assertEquals(2, tree.spent(Set.of("core.vigor", "core.might", "core.resolve", "core.paid")));
	}

	@Test
	void anyParentUnlocksWhenOneIsOwned() {
		AbilityTree tree = tree();
		assertEquals(AbilityTree.Check.PARENTS, tree.check(Set.of(), "core.combo", 0, 18));
		assertEquals(AbilityTree.Check.OK, tree.check(Set.of("core.might"), "core.combo", 0, 18));
	}

	@Test
	void negativeCostIsRejected() {
		AbilityTree tree = AbilityTree.parse(new StringReader("""
			{"nodes": [{"id": "bad", "branch": "core", "type": "passive", "cost": -1}]}
			"""));
		assertFalse(tree.errors().isEmpty());
		assertEquals(0, tree.size());
	}
}
