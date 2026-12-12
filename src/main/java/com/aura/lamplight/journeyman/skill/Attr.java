package com.aura.lamplight.journeyman.skill;

import java.util.Locale;

public enum Attr {
	INTELLIGENCE,
	STRENGTH,
	CONSTITUTION,
	DEXTERITY;

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public String translationKey() {
		return "journeyman.attribute." + id();
	}

	public String shortKey() {
		return "journeyman.attribute." + id() + ".short";
	}

	public static Attr byId(final String id) {
		for (Attr attr : values()) {
			if (attr.id().equals(id)) {
				return attr;
			}
		}
		return null;
	}

	public static double effective(final int points, final double softCap) {
		if (points <= 0) {
			return 0.0;
		}
		return softCap * (1.0 - Math.exp(-points / softCap));
	}
}
