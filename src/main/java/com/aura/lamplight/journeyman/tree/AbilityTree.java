package com.aura.lamplight.journeyman.tree;

import com.aura.lamplight.journeyman.Journeyman;
import com.aura.lamplight.journeyman.ability.AbilityId;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class AbilityTree {
	public static final String RESOURCE = "/data/lamplight/journeyman/tree.json";
	private static volatile AbilityTree instance;

	private final Map<String, AbilityNode> nodes;
	private final List<String> errors;

	private AbilityTree(final Map<String, AbilityNode> nodes, final List<String> errors) {
		this.nodes = nodes;
		this.errors = errors;
	}

	public static AbilityTree get() {
		AbilityTree local = instance;
		if (local == null) {
			synchronized (AbilityTree.class) {
				local = instance;
				if (local == null) {
					local = loadResource();
					instance = local;
				}
			}
		}
		return local;
	}

	public static synchronized AbilityTree reload() {
		instance = loadResource();
		return instance;
	}

	private static AbilityTree loadResource() {
		try (InputStream in = AbilityTree.class.getResourceAsStream(RESOURCE)) {
			if (in == null) {
				Journeyman.LOGGER.error("Missing {}; the ability tree will be empty", RESOURCE);
				return new AbilityTree(Map.of(), List.of("missing resource " + RESOURCE));
			}
			AbilityTree tree = parse(new InputStreamReader(in, StandardCharsets.UTF_8));
			for (String error : tree.errors) {
				Journeyman.LOGGER.error("Ability tree: {}", error);
			}
			Journeyman.LOGGER.info("Ability tree loaded: {} nodes", tree.nodes.size());
			return tree;
		} catch (IOException e) {
			Journeyman.LOGGER.error("Could not read {}", RESOURCE, e);
			return new AbilityTree(Map.of(), List.of(String.valueOf(e)));
		}
	}

	public static AbilityTree parse(final Reader reader) {
		List<String> errors = new ArrayList<>();
		JsonObject root = new Gson().fromJson(reader, JsonObject.class);
		JsonArray array = root.getAsJsonArray("nodes");
		Map<String, AbilityNode> raw = new LinkedHashMap<>();
		for (JsonElement element : array) {
			try {
				AbilityNode node = parseNode(element.getAsJsonObject());
				if (raw.putIfAbsent(node.id(), node) != null) {
					errors.add("duplicate node id " + node.id());
				}
			} catch (RuntimeException e) {
				errors.add("bad node " + element + ": " + e.getMessage());
			}
		}
		validate(raw, errors);
		return new AbilityTree(java.util.Collections.unmodifiableMap(raw), List.copyOf(errors));
	}

	private static AbilityNode parseNode(final JsonObject o) {
		String id = o.get("id").getAsString();
		Branch branch = Branch.byId(o.get("branch").getAsString());
		NodeType type = NodeType.byId(o.get("type").getAsString());
		if (branch == null || type == null) {
			throw new IllegalArgumentException(id + ": unknown branch or type");
		}
		int cost = o.get("cost").getAsInt();
		if (cost < 0) {
			throw new IllegalArgumentException(id + ": cost must be >= 0");
		}
		int level = o.has("level") ? Math.max(0, o.get("level").getAsInt()) : 0;
		List<String> parents = new ArrayList<>();
		if (o.has("parents")) {
			for (JsonElement p : o.getAsJsonArray("parents")) {
				parents.add(p.getAsString());
			}
		}
		Set<String> exclusive = new LinkedHashSet<>();
		if (o.has("exclusive")) {
			for (JsonElement p : o.getAsJsonArray("exclusive")) {
				exclusive.add(p.getAsString());
			}
		}
		Map<Stat, Double> stats = new EnumMap<>(Stat.class);
		if (o.has("stats")) {
			for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("stats").entrySet()) {
				Stat stat = Stat.byId(e.getKey());
				if (stat == null) {
					throw new IllegalArgumentException(id + ": unknown stat " + e.getKey());
				}
				stats.put(stat, e.getValue().getAsDouble());
			}
		}
		AbilityId ability = null;
		if (o.has("ability")) {
			ability = AbilityId.byId(o.get("ability").getAsString());
			if (ability == null) {
				throw new IllegalArgumentException(id + ": unknown ability " + o.get("ability"));
			}
		}
		AbilityId modifies = null;
		if (o.has("modifies")) {
			modifies = AbilityId.byId(o.get("modifies").getAsString());
			if (modifies == null) {
				throw new IllegalArgumentException(id + ": unknown modified ability " + o.get("modifies"));
			}
		}
		if (type == NodeType.ABILITY && ability == null) {
			throw new IllegalArgumentException(id + ": ability node without ability");
		}
		if (type == NodeType.ABILITY_MODIFICATION && (modifies == null || !o.has("mod"))) {
			throw new IllegalArgumentException(id + ": modification node needs modifies + mod");
		}
		return new AbilityNode(
			id, branch, type, cost, level,
			o.has("x") ? o.get("x").getAsDouble() : 0.0,
			o.has("y") ? o.get("y").getAsDouble() : 0.0,
			parents,
			o.has("any") && o.get("any").getAsBoolean(),
			o.has("minBranchPoints") ? o.get("minBranchPoints").getAsInt() : 0,
			exclusive, stats, ability, modifies,
			o.has("mod") ? o.get("mod").getAsString() : "",
			o.has("unlock") ? o.get("unlock").getAsString() : "",
			o.has("icon") ? o.get("icon").getAsString() : "minecraft:paper");
	}

	private static void validate(final Map<String, AbilityNode> nodes, final List<String> errors) {
		for (AbilityNode node : List.copyOf(nodes.values())) {
			for (String parent : node.parents()) {
				if (!nodes.containsKey(parent)) {
					errors.add(node.id() + ": unknown parent " + parent);
				}
			}
			for (String other : node.exclusive()) {
				AbilityNode o = nodes.get(other);
				if (o == null) {
					errors.add(node.id() + ": unknown exclusive " + other);
				} else if (!o.exclusive().contains(node.id())) {
					errors.add(node.id() + " excludes " + other + " but not vice versa");
				}
			}
		}
		Map<String, Integer> state = new HashMap<>();
		for (String id : nodes.keySet()) {
			if (hasCycle(id, nodes, state)) {
				errors.add("cycle through " + id);
				break;
			}
		}
	}

	private static boolean hasCycle(final String id, final Map<String, AbilityNode> nodes, final Map<String, Integer> state) {
		Integer s = state.get(id);
		if (s != null) {
			return s == 1;
		}
		state.put(id, 1);
		AbilityNode node = nodes.get(id);
		if (node != null) {
			for (String parent : node.parents()) {
				if (nodes.containsKey(parent) && hasCycle(parent, nodes, state)) {
					return true;
				}
			}
		}
		state.put(id, 2);
		return false;
	}

	public AbilityNode node(final String id) {
		return nodes.get(id);
	}

	public Collection<AbilityNode> all() {
		return nodes.values();
	}

	public List<String> errors() {
		return errors;
	}

	public int size() {
		return nodes.size();
	}

	public int totalCost() {
		int sum = 0;
		for (AbilityNode n : nodes.values()) {
			sum += n.cost();
		}
		return sum;
	}

	public enum Check {
		OK,
		UNKNOWN,
		ALREADY,
		PARENTS,
		LEVEL,
		BRANCH_POINTS,
		EXCLUDED,
		NO_POINTS,
		WARLOCK
	}

	public boolean parentsMet(final Set<String> unlocked, final AbilityNode node) {
		if (node.isRoot()) {
			return true;
		}
		boolean ok = !node.anyParent();
		for (String parent : node.parents()) {
			boolean has = unlocked.contains(parent);
			if (node.anyParent()) {
				ok |= has;
			} else {
				ok &= has;
			}
		}
		return ok;
	}

	public Check check(final Set<String> unlocked, final String id, final int pointsAvailable, final int playerLevel) {
		AbilityNode node = nodes.get(id);
		if (node == null) {
			return Check.UNKNOWN;
		}
		if (unlocked.contains(id)) {
			return Check.ALREADY;
		}
		for (String other : node.exclusive()) {
			if (unlocked.contains(other)) {
				return Check.EXCLUDED;
			}
		}
		if (!parentsMet(unlocked, node)) {
			return Check.PARENTS;
		}
		if (node.level() > playerLevel) {
			return Check.LEVEL;
		}
		if (node.minBranchPoints() > 0 && branchPoints(unlocked, node.branch()) < node.minBranchPoints()) {
			return Check.BRANCH_POINTS;
		}
		if (node.cost() > pointsAvailable) {
			return Check.NO_POINTS;
		}
		return Check.OK;
	}

	public int branchPoints(final Set<String> unlocked, final Branch branch) {
		int sum = 0;
		for (String id : unlocked) {
			AbilityNode n = nodes.get(id);
			if (n != null && n.branch() == branch) {
				sum += n.cost();
			}
		}
		return sum;
	}

	public int spent(final Set<String> unlocked) {
		int sum = 0;
		for (String id : unlocked) {
			AbilityNode n = nodes.get(id);
			if (n != null) {
				sum += n.cost();
			}
		}
		return sum;
	}

	public Set<String> reachableIds() {
		Set<String> reach = new HashSet<>();
		boolean changed = true;
		while (changed) {
			changed = false;
			for (AbilityNode n : nodes.values()) {
				if (reach.contains(n.id())) {
					continue;
				}
				boolean ok = n.isRoot();
				if (!ok) {
					boolean any = false;
					boolean all = true;
					for (String p : n.parents()) {
						boolean r = reach.contains(p);
						any |= r;
						all &= r;
					}
					ok = n.anyParent() ? any : all;
				}
				if (ok) {
					reach.add(n.id());
					changed = true;
				}
			}
		}
		return reach;
	}
}
