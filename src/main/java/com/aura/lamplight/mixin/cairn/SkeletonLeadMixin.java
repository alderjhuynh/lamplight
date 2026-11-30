package com.aura.lamplight.mixin.cairn;

import com.aura.lamplight.cairn.BandMath;
import com.aura.lamplight.cairn.Bands;
import com.aura.lamplight.cairn.CairnConfig;
import com.aura.lamplight.cairn.ability.BandAbilities;
import com.aura.lamplight.cairn.ability.PlayerMotion;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractSkeleton.class)
public abstract class SkeletonLeadMixin {
	@WrapOperation(method = "performRangedAttack", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/projectile/Projectile;spawnProjectileUsingShoot(Lnet/minecraft/world/entity/projectile/Projectile;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;DDDFF)Lnet/minecraft/world/entity/projectile/Projectile;"))
	private Projectile cairn$leadShot(Projectile arrow, ServerLevel level, ItemStack weapon, double xd, double yd, double zd,
			float power, float uncertainty, Operation<Projectile> original, @Local(argsOnly = true) LivingEntity target) {
		AbstractSkeleton self = (AbstractSkeleton) (Object) this;
		double factor = Bands.hasBand(self) ? BandAbilities.skeletonLeadFactor(Bands.getBand(self)) : 0.0;
		if (factor > 0.0) {
			CairnConfig cfg = CairnConfig.get();
			Vec3 velocity = PlayerMotion.velocity(target);
			double[] aim = BandMath.leadAim(xd, zd, velocity.x, velocity.z, power * cfg.skeletonArrowSpeedFactor, factor);
			double oldHorizontal = Math.sqrt(xd * xd + zd * zd);
			double newHorizontal = Math.sqrt(aim[0] * aim[0] + aim[1] * aim[1]);
			yd += (newHorizontal - oldHorizontal) * BandMath.VANILLA_ARC_COMPENSATION;
			xd = aim[0];
			zd = aim[1];
		}
		return original.call(arrow, level, weapon, xd, yd, zd, power, uncertainty);
	}
}
