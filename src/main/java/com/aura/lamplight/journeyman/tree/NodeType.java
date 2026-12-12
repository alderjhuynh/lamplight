package com.aura.lamplight.journeyman.tree;

import java.util.Locale;

public enum NodeType {
	PASSIVE,
	ABILITY,
	ABILITY_MODIFICATION,
	KEYSTONE,
	UNLOCK,
	BRIDGE;

	public static NodeType byId(final String id) {
		try {
			return valueOf(id.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
