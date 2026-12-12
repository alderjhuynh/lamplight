package com.aura.lamplight.mixin.journeyman;

import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractArrow.class)
public interface ArrowPierceInvoker {
	@Invoker("setPierceLevel")
	void lamplight$setPierceLevel(byte level);
}
