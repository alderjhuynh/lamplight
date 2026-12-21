package com.aura.lamplight.ambrosia.stations.api.client.book;

import com.aura.lamplight.ambrosia.stations.api.client.StationView;
import com.aura.lamplight.ambrosia.stations.impl.client.book.BookMemory;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public interface BookSource {
   List<BookPage> pages(StationView var1);

   default List<ItemStack> inStation(StationView view) {
      return List.of();
   }

   default void picked(StationView view, BookPage page, boolean shift) {
   }

   default Object current(StationView view) {
      return null;
   }

   default List<BookTab> tabs(StationView view) {
      return List.of();
   }

   default String memory() {
      return "";
   }

   default boolean hasFilter() {
      return false;
   }

   default ItemStack filterIcon() {
      return new ItemStack(Items.CRAFTING_TABLE);
   }

   default boolean filtering() {
      return Boolean.parseBoolean(BookMemory.get(this.memory() + ".filter"));
   }

   default void setFiltering(boolean value) {
      BookMemory.put(this.memory() + ".filter", value ? "true" : null);
   }

   default boolean openByDefault() {
      return false;
   }

   default boolean shown() {
      return true;
   }

   default boolean isNew(BookPage page) {
      return false;
   }

   default void seen(BookPage page) {
   }

   default boolean sorted() {
      return true;
   }

   default void hovered(StationView view, BookPage page) {
   }

   default boolean followsCurrent() {
      return false;
   }

   default BookPageDrawer drawer(BookPage page) {
      return null;
   }

   default boolean spreads() {
      return false;
   }

   default BookPageDrawer leftDrawer(BookPage page) {
      return null;
   }

   default boolean known(BookPage page) {
      return true;
   }

   default boolean listedAsLines() {
      return false;
   }

   default boolean marksReady() {
      return true;
   }
}
