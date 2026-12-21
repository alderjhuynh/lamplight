package com.aura.lamplight.ambrosia.cookinganims;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.util.ReferenceCounted;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

public final class KitchenRecipes {
   public static final Identifier CHANNEL = CookingAnims.id("recipes");
   private static final List<Supplier<RecipeType<?>>> SYNCED = new ArrayList<>(
      List.of(() -> RecipeType.CAMPFIRE_COOKING, () -> RecipeType.SMELTING, FarmersDelightContent.CUTTING)
   );
   private static final AtomicBoolean UNSENT_LOGGED = new AtomicBoolean();
   private static volatile List<RecipeHolder<?>> received = List.of();
   private static volatile Map<Identifier, RecipeHolder<?>> receivedByName = Map.of();
   private static volatile Object receivedSource = new Object();
   private static final Map<RecipeManager, Map<Identifier, RecipeHolder<?>>> BY_NAME = new WeakHashMap<>();

   private KitchenRecipes() {
   }

   public static void sync(Supplier<RecipeType<?>> type) {
      SYNCED.add(type);
   }

   public static KitchenRecipes.Payload payload(ServerLevel level) {
      List<?> types = SYNCED.stream().map(Supplier::get).toList();
      List<RecipeHolder<?>> recipes = new ArrayList<>();

      for (RecipeHolder<?> holder : level.recipeAccess().getRecipes()) {
         if (types.contains(holder.value().getType())) {
            recipes.add(holder);
         }
      }

      return new KitchenRecipes.Payload(recipes);
   }

   private static void write(RegistryFriendlyByteBuf buffer, KitchenRecipes.Payload payload) {
      List<ByteBuf> entries = new ArrayList<>();
      List<Identifier> unsent = new ArrayList<>();

      try {
         for (RecipeHolder<?> holder : payload.recipes()) {
            ByteBuf entry = entry(holder, buffer);
            if (entry != null) {
               entries.add(entry);
            } else {
               unsent.add(holder.id().identifier());
            }
         }

         buffer.writeVarInt(entries.size());

         for (ByteBuf entry : entries) {
            buffer.writeVarInt(entry.readableBytes());
            buffer.writeBytes(entry);
         }
      } finally {
         entries.forEach(ReferenceCounted::release);
      }

      if (!unsent.isEmpty() && UNSENT_LOGGED.compareAndSet(false, true)) {
         CookingAnims.LOGGER.info("Recipes the stations leave out on clients, as they name things no mod adds: {}", unsent);
      }
   }

   private static ByteBuf entry(RecipeHolder<?> holder, RegistryFriendlyByteBuf buffer) {
      ByteBuf bytes = Unpooled.buffer();

      try {
         RecipeHolder.STREAM_CODEC.encode(new RegistryFriendlyByteBuf(bytes, buffer.registryAccess()), holder);
         RecipeHolder.STREAM_CODEC.decode(new RegistryFriendlyByteBuf(bytes.slice(), buffer.registryAccess()));
         return bytes;
      } catch (RuntimeException e) {
         bytes.release();
         return null;
      }
   }

   private static KitchenRecipes.Payload read(RegistryFriendlyByteBuf buffer) {
      int count = buffer.readVarInt();
      List<RecipeHolder<?>> recipes = new ArrayList<>(count);
      int unread = 0;

      for (int i = 0; i < count; i++) {
         ByteBuf entry = buffer.readSlice(buffer.readVarInt());

         try {
            recipes.add((RecipeHolder<?>)RecipeHolder.STREAM_CODEC.decode(new RegistryFriendlyByteBuf(entry, buffer.registryAccess())));
         } catch (RuntimeException e) {
            unread++;
         }
      }

      if (unread > 0) {
         CookingAnims.LOGGER.warn("{} of the server's recipes could not be read here and are left out of the stations", unread);
      }

      return new KitchenRecipes.Payload(recipes);
   }

   public static void receive(KitchenRecipes.Payload packet) {
      received = List.copyOf(packet.recipes());
      receivedByName = byName(received);
      receivedSource = new Object();
   }

   public static void clear() {
      received = List.of();
      receivedByName = Map.of();
      receivedSource = new Object();
   }

   public static Map<Identifier, RecipeHolder<?>> byName(Level level) {
      return level instanceof ServerLevel server ? byName(server.recipeAccess()) : receivedByName;
   }

   public static Object source(Level level) {
      return level instanceof ServerLevel server ? server.recipeAccess() : receivedSource;
   }

   public static Map<Identifier, RecipeHolder<?>> byName(RecipeManager manager) {
      synchronized (BY_NAME) {
         return BY_NAME.computeIfAbsent(manager, key -> byName(key.getRecipes()));
      }
   }

   public static void forget(RecipeManager manager) {
      synchronized (BY_NAME) {
         BY_NAME.remove(manager);
      }
   }

   private static Map<Identifier, RecipeHolder<?>> byName(Collection<RecipeHolder<?>> recipes) {
      Map<Identifier, RecipeHolder<?>> map = new LinkedHashMap<>();
      recipes.forEach(holder -> map.put(holder.id().identifier(), (RecipeHolder<?>)holder));
      return Collections.unmodifiableMap(map);
   }

   public static <T extends Recipe<?>> List<RecipeHolder<T>> all(Level level, RecipeType<T> type) {
      List<RecipeHolder<T>> found = new ArrayList<>();

      for (RecipeHolder<?> holder : recipes(level)) {
         if (holder.value().getType() == type) {
            found.add((RecipeHolder<T>)holder);
         }
      }

      return found;
   }

   public static <I extends RecipeInput, T extends Recipe<I>> Optional<RecipeHolder<T>> find(Level level, RecipeType<T> type, I input) {
      return level instanceof ServerLevel server
         ? server.recipeAccess().getRecipeFor(type, input, level)
         : all(level, type).stream().filter(holder -> holder.value().matches(input, level)).findFirst();
   }

   public static Optional<RecipeHolder<?>> byKey(Level level, ResourceKey<Recipe<?>> id) {
      return level instanceof ServerLevel server ? server.recipeAccess().byKey(id) : received.stream().filter(holder -> holder.id().equals(id)).findFirst();
   }

   public static Optional<RecipeHolder<?>> byId(Level level, Identifier id) {
      return byKey(level, ResourceKey.create(Registries.RECIPE, id));
   }

   public static Collection<RecipeHolder<?>> recipes(Level level) {
      return level instanceof ServerLevel server ? server.recipeAccess().getRecipes() : received;
   }

   public record Payload(List<RecipeHolder<?>> recipes) implements CustomPacketPayload {
      public static final Type<KitchenRecipes.Payload> TYPE = new Type(KitchenRecipes.CHANNEL);
      public static final StreamCodec<RegistryFriendlyByteBuf, KitchenRecipes.Payload> CODEC = StreamCodec.of(KitchenRecipes::write, KitchenRecipes::read);

      public Type<KitchenRecipes.Payload> type() {
         return TYPE;
      }
   }
}
