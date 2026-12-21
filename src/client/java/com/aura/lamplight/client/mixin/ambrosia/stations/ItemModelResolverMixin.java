package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.aura.lamplight.ambrosia.stations.impl.client.mesh.ItemShapes;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemModelResolver.class)
abstract class ItemModelResolverMixin {
   @Unique
   private int stations$layersBefore;

   @Inject(method = "appendItemLayers", at = @At("HEAD"))
   private void stations$before(
      ItemStackRenderState output, ItemStack item, ItemDisplayContext displayContext, Level level, ItemOwner owner, int seed, CallbackInfo ci
   ) {
      this.stations$layersBefore = ((ItemStackRenderStateAccessor)output).stations$layerCount();
   }

   @Inject(method = "appendItemLayers", at = @At("TAIL"))
   private void stations$shapedItem(
      ItemStackRenderState output, ItemStack item, ItemDisplayContext displayContext, Level level, ItemOwner owner, int seed, CallbackInfo ci
   ) {
      ItemShapes.apply(item, (ItemStackRenderStateAccessor)output, this.stations$layersBefore);
   }
}
