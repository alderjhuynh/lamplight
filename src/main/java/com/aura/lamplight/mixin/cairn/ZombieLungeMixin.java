package com.aura.lamplight.mixin.cairn;

import com.aura.lamplight.cairn.ability.ZombieLunge;
import net.minecraft.world.entity.monster.zombie.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Zombie.class)
public abstract class ZombieLungeMixin {
	@Unique
	private int cairn$lungeCooldown;

	@Inject(method = "tick", at = @At("TAIL"))
	private void cairn$lunge(CallbackInfo ci) {
		Zombie self = (Zombie) (Object) this;
		if (self.level().isClientSide()) {
			return;
		}
		if (cairn$lungeCooldown > 0) {
			cairn$lungeCooldown--;
		} else if (self.getTarget() != null) {
			cairn$lungeCooldown = ZombieLunge.tryLunge(self);
		}
	}
}
