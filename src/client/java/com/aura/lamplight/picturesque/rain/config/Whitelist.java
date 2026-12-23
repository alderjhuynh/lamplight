package com.aura.lamplight.picturesque.rain.config;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import com.aura.lamplight.picturesque.rain.VersionUtil;
import com.aura.lamplight.picturesque.rain.config.gui.Annotations;

public abstract class Whitelist<T> {
   @Annotations.NoGUI
   private final transient ResourceKey<Registry<T>> registry;
   @Annotations.NoGUI
   public transient ArrayList<TagKey<T>> tags = new ArrayList<>();
   @Annotations.NoGUI
   public transient ArrayList<Identifier> ids = new ArrayList<>();
   @Annotations.BooleanFormat(t = "whitelist", f = "blacklist")
   public boolean isWhitelist;

   Whitelist(ResourceKey<Registry<T>> registry, boolean isWhitelist) {
      this.isWhitelist = isWhitelist;
      this.registry = registry;
   }

   Whitelist(ResourceKey<Registry<T>> registry) {
      this(registry, true);
   }

   public abstract ArrayList<String> getEntries();

   @Override
   public String toString() {
      return this.getEntries().toString();
   }

   public void populateInternalLists() {
      this.ids.clear();
      this.tags.clear();

      for (String string : this.getEntries()) {
         if (string.startsWith("#")) {
            Identifier id = VersionUtil.parseId(string.substring(1));
            if (id != null) {
               this.tags.add(TagKey.create(this.registry, id));
            }
         } else {
            Identifier id = VersionUtil.parseId(string);
            if (id != null) {
               this.ids.add(id);
            }
         }
      }
   }

   public boolean contains(Holder<T> holder) {
      if (!this.getEntries().isEmpty()) {
         for (TagKey<T> tag : this.tags) {
            boolean hasMatch = holder.is(tag);
            if (this.isWhitelist && hasMatch) {
               return true;
            }

            if (hasMatch) {
               return false;
            }
         }

         for (Identifier id : this.ids) {
            boolean hasMatch = holder.is(id);
            if (this.isWhitelist && hasMatch) {
               return true;
            }

            if (hasMatch) {
               return false;
            }
         }

         return !this.isWhitelist;
      } else {
         return true;
      }
   }

   @Annotations.OverrideName("Whitelist")
   public static class BiomeList extends Whitelist<Biome> {
      public final transient URI wikiLink = URI.create("https://wiki.fabricmc.net/community:common_tags#biome_tags");
      @Annotations.NoSubMenu
      @Annotations.Dropdown(ConfigResponders.SupplyBiomes.class)
      public ArrayList<String> entries;

      BiomeList(boolean isWhitelist, String... biomes) {
         super(Registries.BIOME, isWhitelist);
         this.entries = new ArrayList<>(List.of(biomes));
      }

      public BiomeList() {
         super(Registries.BIOME);
         this.entries = new ArrayList<>();
      }

      @Override
      public ArrayList<String> getEntries() {
         return this.entries;
      }
   }

   @Annotations.OverrideName("Whitelist")
   public static class BlockList extends Whitelist<Block> {
      public final transient URI wikiLink = URI.create("https://wiki.fabricmc.net/community:common_tags#block_tags");
      @Annotations.NoSubMenu
      @Annotations.Dropdown(ConfigResponders.SupplyBlocks.class)
      public ArrayList<String> entries;

      BlockList(boolean isWhitelist, String... blocks) {
         super(Registries.BLOCK, isWhitelist);
         this.entries = new ArrayList<>(List.of(blocks));
      }

      public BlockList() {
         super(Registries.BLOCK);
         this.entries = new ArrayList<>();
      }

      @Override
      public ArrayList<String> getEntries() {
         return this.entries;
      }
   }
}
