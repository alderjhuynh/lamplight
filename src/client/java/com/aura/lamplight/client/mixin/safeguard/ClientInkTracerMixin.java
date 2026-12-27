package com.aura.lamplight.client.mixin.safeguard;

import com.aura.lamplight.safeguard.InkTracer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class ClientInkTracerMixin {
	@Inject(method = "addEntity", at = @At("TAIL"))
	private void safeguard$traceClientAdd(Entity entity, CallbackInfo ci) {
		InkTracer.onAdded("CLIENT", entity);
	}
}
