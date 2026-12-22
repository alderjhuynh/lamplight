package com.aura.lamplight.ambrosia.cookinganims;

import com.aura.lamplight.ambrosia.block.ModBlocks;
import com.aura.lamplight.ambrosia.cookinganims.delight.ModRecipeTypes;
import java.util.function.Supplier;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.crafting.RecipeType;

public final class FarmersDelightContent {
   public static final Supplier<Block> CUTTING_BOARD = () -> ModBlocks.CUTTING_BOARD;
   public static final Supplier<Block> SKILLET = () -> ModBlocks.FRYING_PAN;
   public static final Supplier<Block> STOVE = () -> Blocks.CAMPFIRE;
   public static final Supplier<RecipeType<?>> CUTTING = () -> ModRecipeTypes.CUTTING;
   public static final SoundEvent SKILLET_SIZZLE = SoundEvents.CAMPFIRE_CRACKLE;
   public static final SoundEvent SKILLET_ADD_FOOD = SoundEvents.LAVA_EXTINGUISH;
   public static final SoundEvent BOIL_SOUP = SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT;
   public static final SoundEvent KNIFE_CUT = SoundEvents.PUMPKIN_CARVE;
   public static final SoundEvent BOARD_PLACE = SoundEvents.WOOD_PLACE;
   public static final SoundEvent BOARD_REMOVE = SoundEvents.WOOD_HIT;
   public static final SoundEvent BOARD_CARVE = SoundEvents.TRIDENT_HIT_GROUND;

   private FarmersDelightContent() {
   }

   public static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("lamplight", path);
   }
}
