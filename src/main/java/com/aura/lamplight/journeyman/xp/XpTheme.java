package com.aura.lamplight.journeyman.xp;

import java.util.Locale;

public enum XpTheme {
	GATHERING,
	CRAFTING,
	HUSBANDRY,
	COMBAT,
	UTILITY,
	EXPLORATION;

	public String translationKey() {
		return "journeyman.theme." + name().toLowerCase(Locale.ROOT);
	}
}
