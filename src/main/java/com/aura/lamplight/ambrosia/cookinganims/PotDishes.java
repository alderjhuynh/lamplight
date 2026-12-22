package com.aura.lamplight.ambrosia.cookinganims;

import com.aura.lamplight.ambrosia.block.CookingPotRecipes;
import com.aura.lamplight.ambrosia.cookinganims.delight.CookingPotRecipe;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

public final class PotDishes {
   private static Map<Identifier, com.aura.lamplight.ambrosia.block.CookingPotRecipe> source;
   private static List<RecipeHolder<CookingPotRecipe>> server = List.of();
   private static volatile List<RecipeHolder<CookingPotRecipe>> client = List.of();

   private PotDishes() {
   }

   public static List<RecipeHolder<CookingPotRecipe>> all(Level level) {
      if (level.isClientSide()) {
         return client;
      }

      Map<Identifier, com.aura.lamplight.ambrosia.block.CookingPotRecipe> now = CookingPotRecipes.all();
      if (now != source) {
         source = now;
         server = holders(now.entrySet().stream().map(e -> new Entry(e.getKey(), e.getValue())).toList());
      }

      return server;
   }

   private static List<RecipeHolder<CookingPotRecipe>> holders(List<Entry> entries) {
      List<RecipeHolder<CookingPotRecipe>> holders = new ArrayList<>();
      entries.stream()
         .sorted((a, b) -> a.id().toString().compareTo(b.id().toString()))
         .filter(e -> !CookingPotRecipe.servingOf(e.recipe().result()).isEmpty())
         .forEach(e -> holders.add(new RecipeHolder<>(ResourceKey.create(Registries.RECIPE, e.id()), CookingPotRecipe.of(e.recipe()))));
      return List.copyOf(holders);
   }

   public static Payload payload() {
      return new Payload(CookingPotRecipes.all().entrySet().stream().map(e -> new Entry(e.getKey(), e.getValue())).toList());
   }

   public static void receive(Payload payload) {
      client = holders(payload.entries());
   }

   public static void clear() {
      client = List.of();
   }

   public record Entry(Identifier id, com.aura.lamplight.ambrosia.block.CookingPotRecipe recipe) {
      static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = StreamCodec.composite(
         Identifier.STREAM_CODEC, Entry::id,
         ByteBufCodecs.fromCodecWithRegistries(com.aura.lamplight.ambrosia.block.CookingPotRecipe.CODEC), Entry::recipe,
         Entry::new);
   }

   public record Payload(List<Entry> entries) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<Payload> TYPE = new CustomPacketPayload.Type<>(CookingAnims.id("pot_dishes"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC =
         Entry.CODEC.apply(ByteBufCodecs.list()).map(Payload::new, Payload::entries);

      @Override
      public CustomPacketPayload.Type<Payload> type() {
         return TYPE;
      }
   }
}
