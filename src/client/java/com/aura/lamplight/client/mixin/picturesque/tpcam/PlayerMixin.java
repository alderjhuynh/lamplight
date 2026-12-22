package com.aura.lamplight.client.mixin.picturesque.tpcam;

import com.aura.lamplight.picturesque.tpcam.api.client.ITpcam;
import com.aura.lamplight.picturesque.tpcam.api.client.world.phys.PickContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Player.class)
abstract class PlayerMixin extends Entity {
   private PlayerMixin(EntityType<? extends LivingEntity> type, Level level) {
      super(type, level);
   }

   @NotNull
   public HitResult pick(double interactionRange, float partialTick, boolean stopOnFluid) {
      Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
      ITpcam instance = ITpcam.getInstance();
      if (instance.isTpcam() && this.level().isClientSide()) {
         PickContext pickContext = new PickContext.Builder(camera).withFluidContext(stopOnFluid ? Fluid.ANY : Fluid.NONE).withEntity(this).build();
         return instance.getObjectPicker().pickBlocks(pickContext, interactionRange, partialTick);
      } else {
         return super.pick(interactionRange, partialTick, stopOnFluid);
      }
   }
}
