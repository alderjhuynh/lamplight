package com.aura.lamplight.cairn;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;

public final class BandEligibility {
	private BandEligibility() {
	}

	public static boolean isEligible(Mob mob) {
		if (!CairnConfig.get().enabled) {
			return false;
		}
		if (mob instanceof AbstractVillager) {
			return false;
		}
		if (isPet(mob)) {
			return false;
		}
		if (!(mob instanceof Enemy) && !(mob instanceof IronGolem)) {
			return false;
		}
		return !CairnConfig.get().isExcluded(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()));
	}

	private static boolean isPet(Mob mob) {
		if (mob instanceof TamableAnimal tamable && tamable.isTame()) {
			return true;
		}
		return mob instanceof OwnableEntity ownable && ownable.getOwner() instanceof Player;
	}
}
