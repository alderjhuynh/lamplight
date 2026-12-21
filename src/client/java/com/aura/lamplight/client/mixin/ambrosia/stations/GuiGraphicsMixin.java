package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.aura.lamplight.ambrosia.stations.impl.client.hud.HudSlide;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
abstract class GuiGraphicsMixin {
   @Inject(
      method = "innerBlit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lcom/mojang/blaze3d/textures/GpuTextureView;Lcom/mojang/blaze3d/textures/GpuSampler;IIIIFFFFI)V",
      at = @At("HEAD"),
      require = 0
   )
   private void stations$blit(
      RenderPipeline pipeline,
      GpuTextureView textureView,
      GpuSampler sampler,
      int x0,
      int y0,
      int x1,
      int y1,
      float u0,
      float u1,
      float v0,
      float v1,
      int color,
      CallbackInfo ci
   ) {
      HudSlide.include(this.self().pose(), x0, y0, x1, y1);
   }

   @Inject(method = "innerFill", at = @At("HEAD"), require = 0)
   private void stations$fill(RenderPipeline pipeline, TextureSetup textureSetup, int x0, int y0, int x1, int y1, int color1, Integer color2, CallbackInfo ci) {
      HudSlide.include(this.self().pose(), x0, y0, x1, y1);
   }

   @Inject(method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V", at = @At("HEAD"), require = 0)
   private void stations$text(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow, CallbackInfo ci) {
      int width = font.width(text);
      if (width > 0) {
         HudSlide.include(this.self().pose(), x, y, x + width, y + 9);
      }
   }

   @Inject(
      method = "item(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;III)V",
      at = @At("HEAD"),
      require = 0
   )
   private void stations$item(LivingEntity owner, Level level, ItemStack stack, int x, int y, int seed, CallbackInfo ci) {
      HudSlide.include(this.self().pose(), x, y, x + 16, y + 16);
   }

   private GuiGraphicsExtractor self() {
      return (GuiGraphicsExtractor)(Object)this;
   }
}
