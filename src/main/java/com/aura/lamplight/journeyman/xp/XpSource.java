package com.aura.lamplight.journeyman.xp;

public enum XpSource {
	MINING(XpTheme.GATHERING, true),
	CHOPPING(XpTheme.GATHERING, true),
	DIGGING(XpTheme.GATHERING, true),

	CRAFT_GEAR(XpTheme.CRAFTING, true),
	SMITHING(XpTheme.CRAFTING, true),
	BREWING(XpTheme.CRAFTING, true),

	BREEDING(XpTheme.HUSBANDRY, true),
	TAMING(XpTheme.HUSBANDRY, true),
	FARMING(XpTheme.HUSBANDRY, true),
	FISHING(XpTheme.HUSBANDRY, true),

	DAMAGE_DEALT(XpTheme.COMBAT, true),
	DAMAGE_TAKEN(XpTheme.COMBAT, true),
	BLOCKING(XpTheme.COMBAT, true),
	PARRYING(XpTheme.COMBAT, true),
	KILL(XpTheme.COMBAT, true),

	TRADING(XpTheme.UTILITY, true),
	ENCHANTING(XpTheme.UTILITY, true),
	ANVIL(XpTheme.UTILITY, true),
	GRINDSTONE(XpTheme.UTILITY, true),

	DISCOVERY(XpTheme.EXPLORATION, true),
	MOVEMENT(XpTheme.EXPLORATION, false),
	FALLING(XpTheme.EXPLORATION, false),

	COMMAND(XpTheme.UTILITY, false);

	private final XpTheme theme;
	private final boolean countsForVariety;

	XpSource(final XpTheme theme, final boolean countsForVariety) {
		this.theme = theme;
		this.countsForVariety = countsForVariety;
	}

	public XpTheme theme() {
		return theme;
	}

	public boolean countsForVariety() {
		return countsForVariety;
	}
}
