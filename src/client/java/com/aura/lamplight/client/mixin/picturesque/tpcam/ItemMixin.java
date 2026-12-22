package com.aura.lamplight.client.mixin.picturesque.tpcam;

import com.aura.lamplight.picturesque.tpcam.api.client.ITpcam;
import com.aura.lamplight.picturesque.tpcam.api.client.world.phys.PickContext;
import com.aura.lamplight.picturesque.tpcam.client.Tpcam;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
class ItemMixin {
   @Inject(method = "getPlayerPOVHitResult", at = @At("HEAD"), cancellable = true)
   private static void getPlayerPOVHitResult(Level level, Player player, Fluid fluid, CallbackInfoReturnable<BlockHitResult> cir) {
      ITpcam instance = ITpcam.getInstance();
      if (instance.isTpcam() && player == Minecraft.getInstance().player && player.level().isClientSide()) {
         Minecraft minecraft = Minecraft.getInstance();
         Camera camera = minecraft.gameRenderer.mainCamera();
         PickContext pickContext = new PickContext.Builder(camera).withFluidContext(fluid).withEntity(player).build();
         double interactionRange = player.blockInteractionRange();
         BlockHitResult result = instance.getObjectPicker().pickBlocks(pickContext, interactionRange, 1.0F);
         Tpcam.getInstance().lookAtPosition(result.getLocation());
         cir.setReturnValue(result);
      }
   }
}
