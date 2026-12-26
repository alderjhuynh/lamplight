package com.aura.lamplight.picturesque.tpcam.client.event.handler;

import com.aura.lamplight.folio.client.wind.SlipstreamClient;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputePlayerAimStateEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputePlayerAimStateEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.util.Util;
import com.aura.lamplight.picturesque.tpcam.config.Config;
import com.aura.lamplight.picturesque.tpcam.config.CrosshairConfig;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public enum ComputePlayerAimStateEventHandlerImpl implements ComputePlayerAimStateEventHandler {
   INSTANCE;

   @Override
   public void handle(ComputePlayerAimStateEvent event) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft != null && event.getEntity() == minecraft.player && SlipstreamClient.isDrawing()) {
         event.setResult(true);
         return;
      }
      ItemStack useStack = event.getEntity().getUseItem();
      CrosshairConfig crosshairConfig = Config.CLIENT.getCrosshairConfig();
      List<? extends String> useItems = crosshairConfig.getAdaptiveCrosshairUseItems();
      List<? extends String> useItemComponents = crosshairConfig.getAdaptiveCrosshairUseItemComponents();
      List<? extends String> useItemDefaultComponents = crosshairConfig.getAdaptiveCrosshairUseItemDefaultComponents();
      List<? extends String> useItemAnimations = crosshairConfig.getAdaptiveCrosshairUseItemAnimations();
      if (isAdaptiveItemStack(useStack, useItems, useItemComponents, useItemDefaultComponents, useItemAnimations)) {
         event.setResult(true);
      } else {
         List<? extends String> holdItems = crosshairConfig.getAdaptiveCrosshairHoldItems();
         List<? extends String> holdItemComponents = crosshairConfig.getAdaptiveCrosshairHoldItemComponents();
         List<? extends String> holdDefaultComponents = crosshairConfig.getAdaptiveCrosshairHoldItemDefaultComponents();
         List<? extends String> holdItemAnimations = crosshairConfig.getAdaptiveCrosshairHoldItemAnimations();
         ItemStack[] handItems = new ItemStack[]{event.getEntity().getMainHandItem(), event.getEntity().getOffhandItem()};

         for (ItemStack handStack : handItems) {
            if (isAdaptiveItemStack(handStack, holdItems, holdItemComponents, holdDefaultComponents, holdItemAnimations)) {
               event.setResult(true);
               return;
            }
         }
      }
   }

   public static boolean isAdaptiveItemStack(
      ItemStack stack,
      List<? extends String> expressions,
      List<? extends String> componentIds,
      List<? extends String> defaultComponentIds,
      List<? extends String> itemAnimations
   ) {
      String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
      if (expressions.stream().map(Util::expressionToMatchPredicate).anyMatch(pattern -> pattern.test(itemId))) {
         return true;
      }

      if (!stack.getComponentsPatch().isEmpty()) {
         DataComponentPatch patch = stack.getComponentsPatch();

         for (String componentId : componentIds) {
            Optional<DataComponentType<?>> type = BuiltInRegistries.DATA_COMPONENT_TYPE.getOptional(Identifier.tryParse(componentId));
            if (!type.isEmpty()) {
               Object component = patch.get(stack, type.get());
               if (component != null) {
                  return true;
               }
            }
         }
      }

      if (!stack.getComponents().isEmpty()) {
         DataComponentMap components = stack.getComponents();

         for (String defaultComponentId : defaultComponentIds) {
            Optional<DataComponentType<?>> type = BuiltInRegistries.DATA_COMPONENT_TYPE.getOptional(Identifier.tryParse(defaultComponentId));
            if (!type.isEmpty() && components.get(type.get()) != null) {
               return true;
            }
         }
      }

      String useAnimation = stack.getUseAnimation().getSerializedName();

      for (String itemAnimation : itemAnimations) {
         if (itemAnimation.equals(useAnimation)) {
            return true;
         }
      }

      return false;
   }
}
