package com.aura.lamplight.mixin.apostasy;

import com.aura.lamplight.apostasy.cataclysm.Cataclysm;
import com.aura.lamplight.apostasy.cataclysm.CataclysmTiming;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NaturalSpawner.class)
public class NaturalSpawnerMixin {
	@Inject(method = "spawnCategoryForChunk", at = @At("HEAD"), cancellable = true)
	private static void apostasy$throttleDaytimeMonsters(MobCategory category, ServerLevel level, LevelChunk chunk,
		NaturalSpawner.SpawnPredicate extraTest, NaturalSpawner.AfterSpawnCallback callback, CallbackInfo ci) {
		if (category == MobCategory.MONSTER && Cataclysm.halvesMonsterSpawns(level)
			&& level.getRandom().nextFloat() >= CataclysmTiming.DAYTIME_SPAWN_RATE) {
			ci.cancel();
		}
	}
}
