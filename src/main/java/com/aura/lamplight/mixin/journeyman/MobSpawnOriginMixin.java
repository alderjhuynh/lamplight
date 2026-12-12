package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.xp.MobOrigin;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class MobSpawnOriginMixin {
	@Inject(method = "finalizeSpawn", at = @At("HEAD"))
	private void lamplight$markSpawnerMob(final ServerLevelAccessor level, final DifficultyInstance difficulty, final EntitySpawnReason reason,
		final @Nullable SpawnGroupData groupData, final CallbackInfoReturnable<SpawnGroupData> cir) {
		if (EntitySpawnReason.isSpawner(reason)) {
			MobOrigin.markSpawner((Mob) (Object) this);
		}
	}
}
