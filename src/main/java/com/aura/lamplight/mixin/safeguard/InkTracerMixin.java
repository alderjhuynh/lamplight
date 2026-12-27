package com.aura.lamplight.mixin.safeguard;

import com.aura.lamplight.safeguard.InkTracer;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PersistentEntitySectionManager.class)
public abstract class InkTracerMixin {
	@Inject(method = "addEntity", at = @At("RETURN"))
	private void safeguard$traceInk(EntityAccess entity, boolean loaded, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ()) {
			InkTracer.onAdded(loaded ? "SERVER(loaded)" : "SERVER(new)", entity);
		}
	}
}
