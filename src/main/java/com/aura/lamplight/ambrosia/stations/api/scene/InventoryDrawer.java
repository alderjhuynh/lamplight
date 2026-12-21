package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public record InventoryDrawer(
   InventoryDrawer.Side side,
   float align,
   Item icon,
   Optional<Identifier> iconTexture,
   float hoverZone,
   float openDelay,
   float closeDelay,
   float slideTime,
   float margin,
   InventoryDrawer.Style style,
   int background,
   int slotColor,
   boolean alwaysOpen,
   boolean compact,
   Optional<Float> carrySize,
   InventoryDrawer.Layout layout,
   boolean emptySlot,
   int extraRows
) {
   private static final int DEFAULT_EXTRA_ROWS = 2;
   public static final InventoryDrawer DEFAULT = new InventoryDrawer(
      InventoryDrawer.Side.RIGHT,
      0.5F,
      Items.BUNDLE,
      Optional.empty(),
      10.0F,
      0.08F,
      0.35F,
      0.18F,
      4.0F,
      InventoryDrawer.Style.PANEL,
      -1072688618,
      1711276032,
      false,
      false,
      Optional.empty(),
      InventoryDrawer.Layout.ROWS,
      true,
      2
   );
   public static final Codec<InventoryDrawer> CODEC = StrictCodecs.<InventoryDrawer>record(
      instance -> instance.group(
            StrictCodecs.optional(InventoryDrawer.Side.CODEC, "side", DEFAULT.side).forGetter(InventoryDrawer::side),
            StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "align", DEFAULT.align).forGetter(InventoryDrawer::align),
            StrictCodecs.optional(BuiltInRegistries.ITEM.byNameCodec(), "icon", DEFAULT.icon).forGetter(InventoryDrawer::icon),
            StrictCodecs.optional(Identifier.CODEC, "icon_texture").forGetter(InventoryDrawer::iconTexture),
            StrictCodecs.optional(Codec.floatRange(0.0F, 64.0F), "hover_zone", DEFAULT.hoverZone).forGetter(InventoryDrawer::hoverZone),
            StrictCodecs.optional(Codec.floatRange(0.0F, 2.0F), "open_delay", DEFAULT.openDelay).forGetter(InventoryDrawer::openDelay),
            StrictCodecs.optional(Codec.floatRange(0.0F, 5.0F), "close_delay", DEFAULT.closeDelay).forGetter(InventoryDrawer::closeDelay),
            StrictCodecs.optional(Codec.floatRange(0.0F, 2.0F), "slide_time", DEFAULT.slideTime).forGetter(InventoryDrawer::slideTime),
            StrictCodecs.optional(Codec.floatRange(0.0F, 64.0F), "margin", DEFAULT.margin).forGetter(InventoryDrawer::margin),
            StrictCodecs.optional(InventoryDrawer.Style.CODEC, "style", DEFAULT.style).forGetter(InventoryDrawer::style),
            StrictCodecs.optional(Visual.COLOR, "background", DEFAULT.background).forGetter(InventoryDrawer::background),
            StrictCodecs.optional(Visual.COLOR, "slot_color", DEFAULT.slotColor).forGetter(InventoryDrawer::slotColor),
            StrictCodecs.optional(Codec.BOOL, "always_open", DEFAULT.alwaysOpen).forGetter(InventoryDrawer::alwaysOpen),
            InventoryDrawer.Compact.MAP_CODEC.forGetter(drawer -> new InventoryDrawer.Compact(drawer.compact, drawer.emptySlot, drawer.extraRows)),
            StrictCodecs.optional(Codec.floatRange(1.0F, 64.0F), "carry_size").forGetter(InventoryDrawer::carrySize),
            StrictCodecs.optional(InventoryDrawer.Layout.CODEC, "layout", DEFAULT.layout).forGetter(InventoryDrawer::layout)
         )
         .apply(
            instance,
            (side, align, icon, iconTexture, hoverZone, openDelay, closeDelay, slideTime, margin, style, background, slotColor, alwaysOpen, compact, carrySize, layout) -> new InventoryDrawer(
               side,
               align,
               icon,
               iconTexture,
               hoverZone,
               openDelay,
               closeDelay,
               slideTime,
               margin,
               style,
               background,
               slotColor,
               alwaysOpen,
               compact.compact,
               carrySize,
               layout,
               compact.emptySlot,
               compact.extraRows
            )
         )
   );

   public InventoryDrawer(
      InventoryDrawer.Side side,
      float align,
      Item icon,
      Optional<Identifier> iconTexture,
      float hoverZone,
      float openDelay,
      float closeDelay,
      float slideTime,
      float margin,
      InventoryDrawer.Style style,
      int background,
      int slotColor,
      boolean alwaysOpen,
      boolean compact,
      Optional<Float> carrySize,
      InventoryDrawer.Layout layout,
      boolean emptySlot
   ) {
      this(
         side,
         align,
         icon,
         iconTexture,
         hoverZone,
         openDelay,
         closeDelay,
         slideTime,
         margin,
         style,
         background,
         slotColor,
         alwaysOpen,
         compact,
         carrySize,
         layout,
         emptySlot,
         2
      );
   }

   public InventoryDrawer(
      InventoryDrawer.Side side,
      float align,
      Item icon,
      Optional<Identifier> iconTexture,
      float hoverZone,
      float openDelay,
      float closeDelay,
      float slideTime,
      float margin,
      InventoryDrawer.Style style,
      int background,
      int slotColor,
      boolean alwaysOpen,
      boolean compact,
      Optional<Float> carrySize,
      InventoryDrawer.Layout layout
   ) {
      this(
         side,
         align,
         icon,
         iconTexture,
         hoverZone,
         openDelay,
         closeDelay,
         slideTime,
         margin,
         style,
         background,
         slotColor,
         alwaysOpen,
         compact,
         carrySize,
         layout,
         true
      );
   }

   public InventoryDrawer(
      InventoryDrawer.Side side,
      float align,
      Item icon,
      Optional<Identifier> iconTexture,
      float hoverZone,
      float openDelay,
      float closeDelay,
      float slideTime,
      float margin,
      InventoryDrawer.Style style,
      int background,
      int slotColor,
      boolean alwaysOpen,
      boolean compact,
      Optional<Float> carrySize
   ) {
      this(
         side,
         align,
         icon,
         iconTexture,
         hoverZone,
         openDelay,
         closeDelay,
         slideTime,
         margin,
         style,
         background,
         slotColor,
         alwaysOpen,
         compact,
         carrySize,
         InventoryDrawer.Layout.ROWS
      );
   }

   public InventoryDrawer(
      InventoryDrawer.Side side,
      float align,
      Item icon,
      Optional<Identifier> iconTexture,
      float hoverZone,
      float openDelay,
      float closeDelay,
      float slideTime,
      float margin,
      InventoryDrawer.Style style,
      int background,
      int slotColor,
      boolean alwaysOpen,
      boolean compact
   ) {
      this(
         side,
         align,
         icon,
         iconTexture,
         hoverZone,
         openDelay,
         closeDelay,
         slideTime,
         margin,
         style,
         background,
         slotColor,
         alwaysOpen,
         compact,
         Optional.empty(),
         InventoryDrawer.Layout.ROWS
      );
   }

   public static InventoryDrawer at(InventoryDrawer.Side side) {
      return DEFAULT.withSide(side);
   }

   public InventoryDrawer withSide(InventoryDrawer.Side value) {
      return new InventoryDrawer(
         value,
         this.align,
         this.icon,
         this.iconTexture,
         this.hoverZone,
         this.openDelay,
         this.closeDelay,
         this.slideTime,
         this.margin,
         this.style,
         this.background,
         this.slotColor,
         this.alwaysOpen,
         this.compact,
         this.carrySize,
         this.layout,
         this.emptySlot,
         this.extraRows
      );
   }

   public InventoryDrawer withIcon(Item value) {
      return new InventoryDrawer(
         this.side,
         this.align,
         value,
         Optional.empty(),
         this.hoverZone,
         this.openDelay,
         this.closeDelay,
         this.slideTime,
         this.margin,
         this.style,
         this.background,
         this.slotColor,
         this.alwaysOpen,
         this.compact,
         this.carrySize,
         this.layout,
         this.emptySlot,
         this.extraRows
      );
   }

   public InventoryDrawer withIconTexture(Identifier value) {
      return new InventoryDrawer(
         this.side,
         this.align,
         this.icon,
         Optional.of(value),
         this.hoverZone,
         this.openDelay,
         this.closeDelay,
         this.slideTime,
         this.margin,
         this.style,
         this.background,
         this.slotColor,
         this.alwaysOpen,
         this.compact,
         this.carrySize,
         this.layout,
         this.emptySlot,
         this.extraRows
      );
   }

   public InventoryDrawer withStyle(InventoryDrawer.Style value) {
      return new InventoryDrawer(
         this.side,
         this.align,
         this.icon,
         this.iconTexture,
         this.hoverZone,
         this.openDelay,
         this.closeDelay,
         this.slideTime,
         this.margin,
         value,
         this.background,
         this.slotColor,
         this.alwaysOpen,
         this.compact,
         this.carrySize,
         this.layout,
         this.emptySlot,
         this.extraRows
      );
   }

   public InventoryDrawer withCompact(boolean value) {
      return new InventoryDrawer(
         this.side,
         this.align,
         this.icon,
         this.iconTexture,
         this.hoverZone,
         this.openDelay,
         this.closeDelay,
         this.slideTime,
         this.margin,
         this.style,
         this.background,
         this.slotColor,
         this.alwaysOpen,
         value,
         this.carrySize,
         this.layout,
         this.emptySlot,
         this.extraRows
      );
   }

   public InventoryDrawer withCarrySize(float value) {
      return new InventoryDrawer(
         this.side,
         this.align,
         this.icon,
         this.iconTexture,
         this.hoverZone,
         this.openDelay,
         this.closeDelay,
         this.slideTime,
         this.margin,
         this.style,
         this.background,
         this.slotColor,
         this.alwaysOpen,
         this.compact,
         Optional.of(value),
         this.layout,
         this.emptySlot,
         this.extraRows
      );
   }

   public InventoryDrawer withLayout(InventoryDrawer.Layout value) {
      return new InventoryDrawer(
         this.side,
         this.align,
         this.icon,
         this.iconTexture,
         this.hoverZone,
         this.openDelay,
         this.closeDelay,
         this.slideTime,
         this.margin,
         this.style,
         this.background,
         this.slotColor,
         this.alwaysOpen,
         this.compact,
         this.carrySize,
         value,
         this.emptySlot,
         this.extraRows
      );
   }

   public InventoryDrawer withEmptySlot(boolean value) {
      return new InventoryDrawer(
         this.side,
         this.align,
         this.icon,
         this.iconTexture,
         this.hoverZone,
         this.openDelay,
         this.closeDelay,
         this.slideTime,
         this.margin,
         this.style,
         this.background,
         this.slotColor,
         this.alwaysOpen,
         this.compact,
         this.carrySize,
         this.layout,
         value,
         this.extraRows
      );
   }

   public InventoryDrawer withExtraRows(int value) {
      return new InventoryDrawer(
         this.side,
         this.align,
         this.icon,
         this.iconTexture,
         this.hoverZone,
         this.openDelay,
         this.closeDelay,
         this.slideTime,
         this.margin,
         this.style,
         this.background,
         this.slotColor,
         this.alwaysOpen,
         this.compact,
         this.carrySize,
         this.layout,
         this.emptySlot,
         value
      );
   }

   public boolean keepsHotbar() {
      return this.layout == InventoryDrawer.Layout.HOTBAR;
   }

   private record Compact(boolean compact, boolean emptySlot, int extraRows) {
      static final MapCodec<InventoryDrawer.Compact> MAP_CODEC = RecordCodecBuilder.<InventoryDrawer.Compact>mapCodec(
         instance -> instance.group(
               StrictCodecs.optional(Codec.BOOL, "compact", false).forGetter(InventoryDrawer.Compact::compact),
               StrictCodecs.optional(Codec.BOOL, "empty_slot", true).forGetter(InventoryDrawer.Compact::emptySlot),
               StrictCodecs.optional(Codec.intRange(0, 8), "extra_rows", 2).forGetter(InventoryDrawer.Compact::extraRows)
            )
            .apply(instance, InventoryDrawer.Compact::new)
      );
   }

   public enum Layout implements StringRepresentable {
      ROWS("rows"),
      HOTBAR("hotbar");

      public static final Codec<InventoryDrawer.Layout> CODEC = StringRepresentable.fromEnum(InventoryDrawer.Layout::values);
      private final String name;

      Layout(String name) {
         this.name = name;
      }

      public String getSerializedName() {
         return this.name;
      }
   }

   public enum Side implements StringRepresentable {
      LEFT("left"),
      RIGHT("right"),
      TOP("top"),
      BOTTOM("bottom");

      public static final Codec<InventoryDrawer.Side> CODEC = StringRepresentable.fromEnum(InventoryDrawer.Side::values);
      private final String name;

      Side(String name) {
         this.name = name;
      }

      public boolean isHorizontal() {
         return this == LEFT || this == RIGHT;
      }

      public String getSerializedName() {
         return this.name;
      }
   }

   public enum Style implements StringRepresentable {
      PANEL("panel"),
      MINIMAL("minimal");

      public static final Codec<InventoryDrawer.Style> CODEC = StringRepresentable.fromEnum(InventoryDrawer.Style::values);
      private final String name;

      Style(String name) {
         this.name = name;
      }

      public String getSerializedName() {
         return this.name;
      }
   }
}
