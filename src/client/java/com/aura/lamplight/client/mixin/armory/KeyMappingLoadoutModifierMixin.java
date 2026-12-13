package com.aura.lamplight.client.mixin.armory;

import com.aura.lamplight.armory.client.ArmorLoadoutClient;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(KeyMapping.class)
public abstract class KeyMappingLoadoutModifierMixin {
	@Inject(method = "consumeClick", at = @At("RETURN"), cancellable = true)
	private void lamplight$suppressHotbarClick(CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() || !ArmorLoadoutClient.isModifierDown()) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		if (client == null || client.options == null) {
			return;
		}
		KeyMapping self = (KeyMapping) (Object) this;
		if (!ArmorLoadoutClient.isLoadoutKey(self)) {
			return;
		}
		for (KeyMapping hotbar : client.options.keyHotbarSlots) {
			if (hotbar == self) {
				cir.setReturnValue(false);
				return;
			}
		}
	}
}
