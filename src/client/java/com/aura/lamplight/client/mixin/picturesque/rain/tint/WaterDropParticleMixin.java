package com.aura.lamplight.client.mixin.picturesque.rain.tint;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.WaterDropParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.aura.lamplight.picturesque.rain.ParticleRain;
import com.aura.lamplight.picturesque.rain.TextureUtil;
import com.aura.lamplight.picturesque.rain.VersionUtil;
import com.aura.lamplight.picturesque.rain.config.ConfigManager;

@Mixin(WaterDropParticle.class)
public abstract class WaterDropParticleMixin extends SingleQuadParticle {
   protected WaterDropParticleMixin(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
      super(level, x, y, z, sprite);
   }

   @Inject(method = "<init>", at = @At("TAIL"))
   public void pickSprite(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite, CallbackInfo ci) {
      if (ConfigManager.getConfig().compat.waterTint) {
         try {
            this.setSprite(VersionUtil.getSprite(VersionUtil.getId("splash_" + this.random.nextInt(4))));
         } catch (IllegalStateException e) {
            ParticleRain.LOGGER.error(e.getMessage());
            this.remove();
         }

         TextureUtil.copyRainTint(this, this.level, BlockPos.containing(x, y, z));
      }
   }
}
