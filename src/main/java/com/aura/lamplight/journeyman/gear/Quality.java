package com.aura.lamplight.journeyman.gear;

import net.minecraft.ChatFormatting;

import java.util.Locale;

public enum Quality {
	CRUDE(ChatFormatting.DARK_GRAY),
	PLAIN(ChatFormatting.GRAY),
	FINE(ChatFormatting.GREEN),
	SUPERIOR(ChatFormatting.AQUA),
	MASTERWORK(ChatFormatting.GOLD),
	LEGENDARY(ChatFormatting.LIGHT_PURPLE);

	private final ChatFormatting color;

	Quality(final ChatFormatting color) {
		this.color = color;
	}

	public ChatFormatting color() {
		return color;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public String translationKey() {
		return "journeyman.quality." + id();
	}

	public boolean craftable() {
		return this != LEGENDARY;
	}

	public Quality nextRefinement() {
		return switch (this) {
			case CRUDE -> PLAIN;
			case PLAIN -> FINE;
			case FINE -> SUPERIOR;
			case SUPERIOR -> MASTERWORK;
			case MASTERWORK, LEGENDARY -> null;
		};
	}

	public Quality lower() {
		return this == CRUDE ? CRUDE : values()[ordinal() - 1];
	}

	public static Quality byId(final String id) {
		for (Quality q : values()) {
			if (q.id().equals(id)) {
				return q;
			}
		}
		return PLAIN;
	}
}
