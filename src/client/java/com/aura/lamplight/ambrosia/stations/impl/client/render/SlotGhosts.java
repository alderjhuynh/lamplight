package com.aura.lamplight.ambrosia.stations.impl.client.render;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.scene.SlotBinding;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class SlotGhosts {
   private static final Set<String> WARNED = new HashSet<>();
   private static final long TAG_KEPT_MS = 5000L;
   private static final Map<TagKey<Item>, SlotGhosts.Tagged> TAGGED = new HashMap<>();

   private SlotGhosts() {
   }

   static ItemStack shown(NodeInstance node, SlotBinding slot, float time) {
      List<ItemStack> stacks = node.ghostItems();
      if (stacks == null) {
         stacks = resolve(slot.ghost());
      }

      if (stacks.isEmpty()) {
         return ItemStack.EMPTY;
      }

      int at = Math.floorMod((int)Math.floor(time / slot.ghostPeriod()), stacks.size());
      return stacks.get(at);
   }

   private static List<ItemStack> resolve(List<String> entries) {
      if (entries.isEmpty()) {
         return List.of();
      }

      List<ItemStack> stacks = new ArrayList<>();

      for (String entry : entries) {
         boolean tag = entry.startsWith("#");
         Identifier id = Identifier.tryParse(tag ? entry.substring(1) : entry);
         if (id == null) {
            warn(entry);
         } else if (tag) {
            stacks.addAll(tagged(TagKey.create(Registries.ITEM, id)));
         } else {
            Item item = (Item)BuiltInRegistries.ITEM.getValue(id);
            if (item != Items.AIR) {
               stacks.add(item.getDefaultInstance());
            }
         }
      }

      return stacks;
   }

   private static List<ItemStack> tagged(TagKey<Item> tag) {
      long now = System.currentTimeMillis();
      SlotGhosts.Tagged known = TAGGED.get(tag);
      if (known != null && now - known.at() < 5000L) {
         return known.stacks();
      }

      List<ItemStack> stacks = new ArrayList<>();

      for (Item item : BuiltInRegistries.ITEM) {
         if (item.builtInRegistryHolder().is(tag)) {
            stacks.add(item.getDefaultInstance());
         }
      }

      TAGGED.put(tag, new SlotGhosts.Tagged(List.copyOf(stacks), now));
      return stacks;
   }

   private static void warn(String entry) {
      if (WARNED.add(entry)) {
         StationsMod.LOGGER.warn("Slot ghost '{}' is neither an item id nor a #tag", entry);
      }
   }

   private record Tagged(List<ItemStack> stacks, long at) {
   }
}
