package com.aura.lamplight.client.mixin.picturesque.rain.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.WeatherEffectRenderer.ColumnInstance;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.aura.lamplight.picturesque.rain.config.ConfigManager;

@Mixin(WeatherEffectRenderer.class)
public abstract class WeatherEffectRendererMixin {
   @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
   public void render(ClientLevel level, float partialTicks, Vec3 cameraPos, WeatherRenderState renderState, CallbackInfo ci) {
      if (!ConfigManager.getConfig().compat.renderDefaultRain && !ConfigManager.getConfig().compat.renderDefaultSnow) {
         ci.cancel();
      }
   }

   @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z", ordinal = 0))
   public <E> boolean cancelAddRainColumn(List<ColumnInstance> instance, E columnInstance, Operation<Boolean> original) {
      return !ConfigManager.getConfig().compat.renderDefaultRain ? false : (Boolean)original.call(new Object[]{instance, columnInstance});
   }

   @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z", ordinal = 1))
   public <E> boolean cancelAddSnowColumn(List<ColumnInstance> instance, E columnInstance, Operation<Boolean> original) {
      return !ConfigManager.getConfig().compat.renderDefaultSnow ? false : (Boolean)original.call(new Object[]{instance, columnInstance});
   }
}
