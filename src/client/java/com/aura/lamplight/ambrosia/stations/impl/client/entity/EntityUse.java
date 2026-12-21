package com.aura.lamplight.ambrosia.stations.impl.client.entity;

import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.InteractionResult.SwingSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;

public final class EntityUse {
   private static boolean using;

   private EntityUse() {
   }

   public static boolean isUsing() {
      return using;
   }

   public static boolean use(Entity entity, Predicate<ItemStack> which) {
      Minecraft minecraft = Minecraft.getInstance();
      LocalPlayer player = minecraft.player;
      MultiPlayerGameMode mode = minecraft.gameMode;
      if (player != null && mode != null && entity != null && entity.isAlive() && !player.isSpectator() && !(player.distanceToSqr(entity) >= 36.0)) {
         Inventory inventory = player.getInventory();
         int selected = inventory.getSelectedSlot();
         if (which.test(inventory.getItem(selected))) {
            return click(player, mode, entity, InteractionHand.MAIN_HAND);
         }

         for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
            if (which.test(inventory.getItem(slot))) {
               inventory.setSelectedSlot(slot);

               try {
                  return click(player, mode, entity, InteractionHand.MAIN_HAND);
               } finally {
                  inventory.setSelectedSlot(selected);
               }
            }
         }

         if (!player.getOffhandItem().isEmpty() && which.test(player.getOffhandItem())) {
            return click(player, mode, entity, InteractionHand.OFF_HAND);
         }

         if (player.containerMenu != player.inventoryMenu) {
            return false;
         }

         for (int slot = Inventory.getSelectionSize(); slot < 36; slot++) {
            if (which.test(inventory.getItem(slot))) {
               int containerId = player.inventoryMenu.containerId;
               mode.handleContainerInput(containerId, slot, selected, ContainerInput.SWAP, player);

               try {
                  return click(player, mode, entity, InteractionHand.MAIN_HAND);
               } finally {
                  mode.handleContainerInput(containerId, slot, selected, ContainerInput.SWAP, player);
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static boolean click(LocalPlayer player, MultiPlayerGameMode mode, Entity entity, InteractionHand hand) {
      using = true;

      try {
         EntityHitResult hit = new EntityHitResult(entity, entity.getBoundingBox().getCenter());
         InteractionResult result = mode.interact(player, entity, hit, hand);
         if (result instanceof Success success && success.swingSource() == SwingSource.CLIENT) {
            player.swing(hand);
         }

         return result.consumesAction();
      } finally {
         using = false;
      }
   }
}
