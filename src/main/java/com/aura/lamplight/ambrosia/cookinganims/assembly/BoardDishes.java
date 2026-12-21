package com.aura.lamplight.ambrosia.cookinganims.assembly;

import com.aura.lamplight.ambrosia.cookinganims.CookingTimes;
import com.aura.lamplight.ambrosia.cookinganims.CookingAnimsConfig;
import com.aura.lamplight.ambrosia.cookinganims.CookingAnims;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class BoardDishes {
   public static final Identifier CHANNEL = CookingAnims.id("board_dishes");
   public static final Identifier NO_BOARD = CookingAnims.id("no_board");
   private static final String CRAFTED_TOO = "crafted_too";
   private static final String TIMES = "cooking_times";
   private static volatile ListTag received = new ListTag();
   private static volatile boolean craftedToo;
   private static ListTag readFrom;
   private static List<AssemblyRecipes.Assembly> dishes = List.of();

   private BoardDishes() {
   }

   public static BoardDishes.Payload payload() {
      CompoundTag book = new CompoundTag();
      book.put("dishes", CookingAnimsConfig.cuttingBoard() ? AssemblyRecipes.book() : new ListTag());
      book.putBoolean("crafted_too", !CookingAnimsConfig.removeCraftingRecipes());
      book.put("cooking_times", CookingTimes.write());
      return new BoardDishes.Payload(book);
   }

   public static void receive(BoardDishes.Payload packet) {
      CompoundTag payload = packet.book();
      craftedToo = payload.getBooleanOr("crafted_too", false);
      received = payload.getListOrEmpty("dishes");
      CookingTimes.receive(payload.getCompoundOrEmpty("cooking_times"));
   }

   public static void clear() {
      received = new ListTag();
      craftedToo = false;
      CookingTimes.clear();
   }

   public static synchronized List<AssemblyRecipes.Assembly> all() {
      if (!CookingAnimsConfig.cuttingBoard()) {
         return List.of();
      }

      ListTag book = received;
      if (book != readFrom) {
         dishes = AssemblyRecipes.read(book).stream().filter(AssemblyRecipes.Assembly::inBook).toList();
         readFrom = book;
      }

      return dishes;
   }

   public static Set<Identifier> ids() {
      return !craftedToo && CookingAnimsConfig.cuttingBoard() ? all().stream().map(AssemblyRecipes.Assembly::id).collect(Collectors.toUnmodifiableSet()) : Set.of();
   }

   public record NoBoard() implements CustomPacketPayload {
      public static final Type<BoardDishes.NoBoard> TYPE = new Type(BoardDishes.NO_BOARD);
      public static final StreamCodec<FriendlyByteBuf, BoardDishes.NoBoard> CODEC = StreamCodec.unit(new BoardDishes.NoBoard());

      public Type<BoardDishes.NoBoard> type() {
         return TYPE;
      }
   }

   public record Payload(CompoundTag book) implements CustomPacketPayload {
      public static final Type<BoardDishes.Payload> TYPE = new Type(BoardDishes.CHANNEL);
      public static final StreamCodec<FriendlyByteBuf, BoardDishes.Payload> CODEC = StreamCodec.of(
         (buffer, payload) -> buffer.writeNbt(payload.book()),
         buffer -> new BoardDishes.Payload(Objects.requireNonNullElseGet(buffer.readNbt(), CompoundTag::new))
      );

      public Type<BoardDishes.Payload> type() {
         return TYPE;
      }
   }
}
