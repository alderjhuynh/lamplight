package com.aura.lamplight.ambrosia.stations.api.client.book;

import java.util.Objects;
import java.util.function.DoubleSupplier;
import net.minecraft.resources.Identifier;

public record BookStyle(
   String node, Identifier cover, Identifier paper, DoubleSupplier volume, boolean search, boolean movable, int leastLight, boolean keepPointed
) {
   public static final BookStyle DEFAULT = new BookStyle(
      "book_open",
      Identifier.fromNamespaceAndPath("lamplight", "textures/entity/book.png"),
      Identifier.fromNamespaceAndPath("lamplight", "textures/entity/book_paper.png"),
      () -> 1.0,
      true,
      true,
      12,
      false
   );

   public BookStyle {
      Objects.requireNonNull(node, "node");
      Objects.requireNonNull(cover, "cover");
      Objects.requireNonNull(paper, "paper");
      Objects.requireNonNull(volume, "volume");
      leastLight = Math.max(0, Math.min(15, leastLight));
   }

   public BookStyle(String node, Identifier cover, Identifier paper, DoubleSupplier volume, boolean search, boolean movable, int leastLight) {
      this(node, cover, paper, volume, search, movable, leastLight, false);
   }

   public BookStyle withNode(String node) {
      return new BookStyle(node, this.cover, this.paper, this.volume, this.search, this.movable, this.leastLight, this.keepPointed);
   }

   public BookStyle withTextures(Identifier cover, Identifier paper) {
      return new BookStyle(this.node, cover, paper, this.volume, this.search, this.movable, this.leastLight, this.keepPointed);
   }

   public BookStyle withVolume(DoubleSupplier volume) {
      return new BookStyle(this.node, this.cover, this.paper, volume, this.search, this.movable, this.leastLight, this.keepPointed);
   }

   public BookStyle withSearch(boolean search) {
      return new BookStyle(this.node, this.cover, this.paper, this.volume, search, this.movable, this.leastLight, this.keepPointed);
   }

   public BookStyle withMovable(boolean movable) {
      return new BookStyle(this.node, this.cover, this.paper, this.volume, this.search, movable, this.leastLight, this.keepPointed);
   }

   public BookStyle withLeastLight(int leastLight) {
      return new BookStyle(this.node, this.cover, this.paper, this.volume, this.search, this.movable, leastLight, this.keepPointed);
   }

   public BookStyle withKeepPointed(boolean keepPointed) {
      return new BookStyle(this.node, this.cover, this.paper, this.volume, this.search, this.movable, this.leastLight, keepPointed);
   }
}
