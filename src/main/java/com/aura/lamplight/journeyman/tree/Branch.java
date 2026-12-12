package com.aura.lamplight.journeyman.tree;

import java.util.Locale;

public enum Branch {
	CORE("core", 0xFFD8D8D8),
	MINING("gathering", 0xFF9AA5B1),
	WOODCUTTING("gathering", 0xFF7BA05B),
	SHOVELING("gathering", 0xFFC9A66B),
	FARMING("gathering", 0xFFA3D977),
	FISHING("gathering", 0xFF5FB3E5),
	LIGHT_WEAPONS("weapons", 0xFFE5D05F),
	HEAVY_WEAPONS("weapons", 0xFFD9644A),
	RANGED("weapons", 0xFFE59B5F),
	LIGHT_ARMOR("armor", 0xFFB8E0F0),
	HEAVY_ARMOR("armor", 0xFF8A8FA3),
	SORCERY("sorcery", 0xFFB070E8),
	ALCHEMY("crafting", 0xFF6FE0A8),
	ENCHANTING("crafting", 0xFFE070C8),
	SMITHING("crafting", 0xFFE08A3C),
	BRIDGE("bridge", 0xFFFFFFFF);

	private final String group;
	private final int color;

	Branch(final String group, final int color) {
		this.group = group;
		this.color = color;
	}

	public String group() {
		return group;
	}

	public int color() {
		return color;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public String translationKey() {
		return "journeyman.branch." + id();
	}

	public static Branch byId(final String id) {
		try {
			return valueOf(id.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}
