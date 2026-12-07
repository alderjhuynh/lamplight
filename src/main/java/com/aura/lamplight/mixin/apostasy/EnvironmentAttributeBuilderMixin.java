package com.aura.lamplight.mixin.apostasy;

import com.aura.lamplight.apostasy.cataclysm.CataclysmAttributes;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnvironmentAttributeSystem.Builder.class)
public class EnvironmentAttributeBuilderMixin {
	@Inject(method = "addDefaultLayers", at = @At("RETURN"))
	private void apostasy$cataclysmLayers(Level level, CallbackInfoReturnable<EnvironmentAttributeSystem.Builder> cir) {
		CataclysmAttributes.addLayers((EnvironmentAttributeSystem.Builder) (Object) this, level);
	}
}
