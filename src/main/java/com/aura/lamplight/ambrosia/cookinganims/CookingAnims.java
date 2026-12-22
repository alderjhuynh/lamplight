package com.aura.lamplight.ambrosia.cookinganims;

import com.aura.lamplight.ambrosia.cookinganims.assembly.AssemblyRecipes;
import com.aura.lamplight.ambrosia.cookinganims.assembly.BoardDishes;
import com.aura.lamplight.ambrosia.cookinganims.delight.ModRecipeTypes;
import com.aura.lamplight.ambrosia.cookinganims.station.CookingPotStation;
import com.aura.lamplight.ambrosia.cookinganims.station.CuttingBoardStation;
import com.aura.lamplight.ambrosia.cookinganims.station.SkilletStation;
import com.mojang.logging.LogUtils;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;

public final class CookingAnims {
   public static final String MOD_ID = "lamplight";
   public static final Logger LOGGER = LogUtils.getLogger();

   private CookingAnims() {
   }

   public static void init() {
      CookingAnimsConfig.load();
      ModRecipeTypes.register();
      PayloadTypeRegistry.clientboundPlay().register(BoardDishes.Payload.TYPE, BoardDishes.Payload.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(BoardDishes.NoBoard.TYPE, BoardDishes.NoBoard.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(KitchenRecipes.Payload.TYPE, KitchenRecipes.Payload.CODEC);
      if (CookingAnimsConfig.cuttingBoard()) {
         CuttingBoardStation.register();
      }

      PayloadTypeRegistry.clientboundPlay().register(PotDishes.Payload.TYPE, PotDishes.Payload.CODEC);
      if (CookingAnimsConfig.cookingPot()) {
         CookingPotStation.register();
      }

      if (CookingAnimsConfig.skillet()) {
         SkilletStation.register();
      }

      ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
         if (ServerPlayNetworking.canSend(player, KitchenRecipes.Payload.TYPE)) {
            ServerPlayNetworking.send(player, KitchenRecipes.payload(player.level()));
         }

         if (ServerPlayNetworking.canSend(player, PotDishes.Payload.TYPE)) {
            ServerPlayNetworking.send(player, PotDishes.payload());
         }

         AssemblyRecipes.load(player.level().recipeAccess(), player.level().registryAccess());
         if (ServerPlayNetworking.canSend(player, BoardDishes.Payload.TYPE)) {
            ServerPlayNetworking.send(player, BoardDishes.payload());
         }
      });
   }

   public static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath(MOD_ID, path);
   }
}
