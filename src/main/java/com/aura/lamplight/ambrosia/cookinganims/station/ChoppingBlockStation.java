package com.aura.lamplight.ambrosia.cookinganims.station;

import com.aura.lamplight.ambrosia.stations.api.Stations;
import com.aura.lamplight.ambrosia.stations.api.station.StationType;
import com.aura.lamplight.ambrosia.stations.api.station.StationType.Orientation;
import com.aura.lamplight.ambrosia.cookinganims.CookingAnims;
import com.aura.lamplight.ambrosia.cookinganims.KitchenRecipes;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class ChoppingBlockStation {
   public static final Identifier ID = CookingAnims.id("chopping_block");
   public static final TagKey<Block> STUMPS = TagKey.create(Registries.BLOCK, CookingAnims.id("chopping_blocks"));
   public static final double PLANKS_YIELD = 1.5;
   public static final Cutting.Plan SPLIT_PLAN = new Cutting.Plan(3, Cutting.Style.WEDGES);
   public static final StationType TYPE = Stations.station(ID)
      .tag(STUMPS)
      .schema(CuttingBoardStation.SCHEMA)
      .logic(BoardLogic::new)
      .orientation(Orientation.PLAYER)
      .openWhen(ChoppingBlockStation::opens)
      .idleLogic()
      .build();
   private static final Map<Object, Map<Item, ItemStack>> PLANKS = new WeakHashMap<>();

   private ChoppingBlockStation() {
   }

   public static void register() {
      Stations.register(TYPE);
   }

   public static boolean opens(Player player, BlockPos pos, BlockState state) {
      if (!player.isSecondaryUseActive() && KitchenStump.of(player.level().getBlockEntity(pos)) != null) {
         boolean rooted = state.getProperties()
            .stream()
            .anyMatch(property -> property.getName().equals("rooted") && Boolean.TRUE.equals(state.getValue(property)));
         return !rooted || !player.getMainHandItem().is(ItemTags.SHOVELS);
      } else {
         return false;
      }
   }

   public static boolean splits(Level level, ItemStack log) {
      return !planks(level, log).isEmpty();
   }

   public static boolean isAxe(ItemStack tool) {
      return !tool.isEmpty() && tool.is(ItemTags.AXES);
   }

   public static ItemStack planks(Level level, ItemStack log) {
      if (!log.isEmpty() && log.is(ItemTags.LOGS) && log.getItem() instanceof BlockItem) {
         synchronized (PLANKS) {
            return PLANKS.computeIfAbsent(KitchenRecipes.source(level), key -> new HashMap<>()).computeIfAbsent(log.getItem(), item -> {
               CraftingInput input = CraftingInput.of(1, 1, List.of(new ItemStack(item)));
               return KitchenRecipes.find(level, RecipeType.CRAFTING, input).map(recipe -> {
                  ItemStack planks = ((CraftingRecipe)recipe.value()).assemble(input);
                  planks.setCount((int)Math.round(planks.getCount() * 1.5));
                  return planks;
               }).orElse(ItemStack.EMPTY);
            }).copy();
         }
      } else {
         return ItemStack.EMPTY;
      }
   }

   public static int axeSlot(Inventory inventory) {
      if (isAxe(inventory.getSelectedItem())) {
         return inventory.getSelectedSlot();
      }

      if (isAxe(inventory.getItem(40))) {
         return 40;
      }

      for (int slot = 0; slot < 36; slot++) {
         if (isAxe(inventory.getItem(slot))) {
            return slot;
         }
      }

      return -1;
   }
}
