package com.aura.lamplight.journeyman.gear;

public enum GearKind {
	NONE,
	ARMOR,
	WEAPON,
	TOOL,
	RANGED,
	SHIELD;

	public boolean hasQuality() {
		return this != NONE;
	}
}
