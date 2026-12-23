package com.aura.lamplight.mixin.picturesque.tpcam;

import com.aura.lamplight.picturesque.tpcam.TpcamServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerReachMixin {
	@Inject(method = "isWithinBlockInteractionRange", at = @At("RETURN"), cancellable = true)
	private void tpcam$blockReach(BlockPos pos, double buffer, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() || !((Object) this instanceof ServerPlayer player)) {
			return;
		}
		Vec3 origin = TpcamServer.blockReachOrigin(player);
		if (origin != null) {
			double range = player.blockInteractionRange() + buffer;
			cir.setReturnValue(new AABB(pos).distanceToSqr(origin) < range * range);
		}
	}

	@Inject(method = "isWithinEntityInteractionRange(Lnet/minecraft/world/phys/AABB;D)Z", at = @At("RETURN"), cancellable = true)
	private void tpcam$entityReach(AABB aabb, double buffer, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() || !((Object) this instanceof ServerPlayer player)) {
			return;
		}
		Vec3 origin = TpcamServer.entityReachOrigin(player);
		if (origin != null) {
			double range = player.entityInteractionRange() + buffer;
			cir.setReturnValue(aabb.distanceToSqr(origin) < range * range);
		}
	}

	@Inject(method = "isWithinAttackRange", at = @At("RETURN"), cancellable = true)
	private void tpcam$attackReach(ItemStack weapon, AABB aabb, double buffer, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() || !((Object) this instanceof ServerPlayer player)) {
			return;
		}
		Vec3 origin = TpcamServer.entityReachOrigin(player);
		if (origin != null) {
			AttackRange range = player.getAttackRangeWith(weapon);
			double distance = Math.sqrt(aabb.distanceToSqr(origin));
			double min = range.effectiveMinRange(player) - range.hitboxMargin() - buffer;
			double max = range.effectiveMaxRange(player) + range.hitboxMargin() + buffer;
			cir.setReturnValue(distance >= min && distance <= max);
		}
	}
}
