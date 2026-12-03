package com.aura.lamplight.mixin.safeguard;

import com.aura.lamplight.safeguard.GlowInkGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.squid.GlowSquid;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GlowSquid.class)
public abstract class GlowSquidSpawnGateMixin {
	@Inject(method = "checkGlowSquidSpawnRules", at = @At("HEAD"), cancellable = true)
	private static void safeguard$gateNaturalSpawns(EntityType<? extends LivingEntity> type, ServerLevelAccessor level,
		EntitySpawnReason reason, BlockPos pos, RandomSource random, CallbackInfoReturnable<Boolean> cir) {
		if (reason == EntitySpawnReason.NATURAL && !GlowInkGuard.allowNaturalSpawn(level, pos)) {
			cir.setReturnValue(false);
		}
	}
}
