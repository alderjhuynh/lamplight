package com.aura.lamplight.journeyman.ability;

import java.util.Locale;

public enum AbilityId {
	SPEED_MINING(ToolClass.PICKAXE, 25, 600, false),
	VEINMINING(ToolClass.PICKAXE, 15, 400, false),
	TREECAPITATOR(ToolClass.AXE, 20, 400, false),
	EXCAVATE(ToolClass.SHOVEL, 10, 300, false),
	FLURRY(ToolClass.LIGHT_WEAPON, 30, 900, false),
	EARTHSHAKER(ToolClass.HEAVY_WEAPON, 35, 700, false),
	CHARGED_SHOT(ToolClass.RANGED, 20, 400, false),
	EVASION(ToolClass.LIGHT_WEAPON, 20, 800, true),
	AEGIS(ToolClass.HEAVY_WEAPON, 30, 900, true);

	private final ToolClass toolClass;
	private final double baseMana;
	private final int baseCooldownTicks;
	private final boolean armorGated;

	AbilityId(final ToolClass toolClass, final double baseMana, final int baseCooldownTicks, final boolean armorGated) {
		this.toolClass = toolClass;
		this.baseMana = baseMana;
		this.baseCooldownTicks = baseCooldownTicks;
		this.armorGated = armorGated;
	}

	public ToolClass toolClass() {
		return toolClass;
	}

	public double baseMana() {
		return baseMana;
	}

	public int baseCooldownTicks() {
		return baseCooldownTicks;
	}

	public boolean armorGated() {
		return armorGated;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public String translationKey() {
		return "journeyman.ability." + id();
	}

	public static AbilityId byId(final String id) {
		try {
			return valueOf(id.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}
