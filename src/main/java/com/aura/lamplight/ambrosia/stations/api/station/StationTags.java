package com.aura.lamplight.ambrosia.stations.api.station;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class StationTags {
   public static final TagKey<Item> NEVER_OPENS_STATIONS = TagKey.create(Registries.ITEM, StationsMod.id("never_opens_stations"));
   public static final TagKey<Item> IGNITERS = TagKey.create(Registries.ITEM, StationsMod.id("igniters"));

   private StationTags() {
   }

   public static boolean keepsStationsClosed(Player player) {
      return player.getMainHandItem().is(NEVER_OPENS_STATIONS);
   }

   public static boolean isIgniter(ItemStack stack) {
      return !stack.isEmpty() && (stack.is(IGNITERS) || stack.getItem() instanceof FlintAndSteelItem || stack.getItem() instanceof FireChargeItem);
   }

   public static boolean lightsBlock(Player player, BlockState state) {
      return isIgniter(player.getMainHandItem()) && (CampfireBlock.canLight(state) || CandleBlock.canLight(state) || CandleCakeBlock.canLight(state));
   }
}
