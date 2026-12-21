package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Optional;

public record InterfaceOptions(
   boolean hideHud,
   boolean hideChat,
   boolean hidePlayer,
   boolean inventoryPanel,
   boolean showCounts,
   boolean countsOnTop,
   int highlightColor,
   boolean shadows,
   float shadowOpacity,
   float carryLift,
   boolean carryStick,
   float carrySway,
   Optional<Float> carryMargin,
   boolean sounds,
   boolean hoverOutline,
   int outlineColor,
   SlotBinding.CountFacing carryCountFacing,
   boolean showBars
) {
   public static final InterfaceOptions DEFAULT = new InterfaceOptions(
      true,
      true,
      false,
      true,
      true,
      true,
      1308622847,
      true,
      0.5F,
      2.5F,
      false,
      1.0F,
      Optional.empty(),
      true,
      true,
      -1644826,
      SlotBinding.CountFacing.CAMERA,
      true
   );
   public static final Codec<InterfaceOptions> CODEC = StrictCodecs.<InterfaceOptions>record(
      instance -> instance.group(
            StrictCodecs.optional(Codec.BOOL, "hide_hud", DEFAULT.hideHud).forGetter(InterfaceOptions::hideHud),
            StrictCodecs.optional(Codec.BOOL, "hide_chat", DEFAULT.hideChat).forGetter(InterfaceOptions::hideChat),
            StrictCodecs.optional(Codec.BOOL, "hide_player", DEFAULT.hidePlayer).forGetter(InterfaceOptions::hidePlayer),
            StrictCodecs.optional(Codec.BOOL, "inventory_panel", DEFAULT.inventoryPanel).forGetter(InterfaceOptions::inventoryPanel),
            StrictCodecs.optional(Codec.BOOL, "show_counts", DEFAULT.showCounts).forGetter(InterfaceOptions::showCounts),
            StrictCodecs.optional(Codec.BOOL, "counts_on_top", DEFAULT.countsOnTop).forGetter(InterfaceOptions::countsOnTop),
            StrictCodecs.optional(Visual.COLOR, "highlight_color", DEFAULT.highlightColor).forGetter(InterfaceOptions::highlightColor),
            StrictCodecs.optional(Codec.BOOL, "shadows", DEFAULT.shadows).forGetter(InterfaceOptions::shadows),
            StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "shadow_opacity", DEFAULT.shadowOpacity).forGetter(InterfaceOptions::shadowOpacity),
            StrictCodecs.optional(Codec.floatRange(0.0F, 32.0F), "carry_lift", DEFAULT.carryLift).forGetter(InterfaceOptions::carryLift),
            StrictCodecs.optional(Codec.BOOL, "carry_stick", DEFAULT.carryStick).forGetter(InterfaceOptions::carryStick),
            StrictCodecs.optional(Codec.floatRange(0.0F, 4.0F), "carry_sway", DEFAULT.carrySway).forGetter(InterfaceOptions::carrySway),
            StrictCodecs.optional(Codec.floatRange(0.0F, 256.0F), "carry_margin").forGetter(InterfaceOptions::carryMargin),
            StrictCodecs.optional(Codec.BOOL, "sounds", DEFAULT.sounds).forGetter(InterfaceOptions::sounds),
            InterfaceOptions.Looks.MAP_CODEC
               .forGetter(options -> new InterfaceOptions.Looks(options.hoverOutline, options.outlineColor, options.carryCountFacing, options.showBars))
         )
         .apply(
            instance,
            (hideHud, hideChat, hidePlayer, inventoryPanel, showCounts, countsOnTop, highlightColor, shadows, shadowOpacity, carryLift, carryStick, carrySway, carryMargin, sounds, looks) -> new InterfaceOptions(
               hideHud,
               hideChat,
               hidePlayer,
               inventoryPanel,
               showCounts,
               countsOnTop,
               highlightColor,
               shadows,
               shadowOpacity,
               carryLift,
               carryStick,
               carrySway,
               carryMargin,
               sounds,
               looks.hoverOutline,
               looks.outlineColor,
               looks.carryCountFacing,
               looks.showBars
            )
         )
   );

   public InterfaceOptions(
      boolean hideHud,
      boolean hideChat,
      boolean hidePlayer,
      boolean inventoryPanel,
      boolean showCounts,
      boolean countsOnTop,
      int highlightColor,
      boolean shadows,
      float shadowOpacity,
      float carryLift,
      boolean carryStick,
      float carrySway,
      Optional<Float> carryMargin,
      boolean sounds,
      boolean hoverOutline,
      int outlineColor,
      SlotBinding.CountFacing carryCountFacing
   ) {
      this(
         hideHud,
         hideChat,
         hidePlayer,
         inventoryPanel,
         showCounts,
         countsOnTop,
         highlightColor,
         shadows,
         shadowOpacity,
         carryLift,
         carryStick,
         carrySway,
         carryMargin,
         sounds,
         hoverOutline,
         outlineColor,
         carryCountFacing,
         true
      );
   }

   public InterfaceOptions(
      boolean hideHud,
      boolean hideChat,
      boolean hidePlayer,
      boolean inventoryPanel,
      boolean showCounts,
      boolean countsOnTop,
      int highlightColor,
      boolean shadows,
      float shadowOpacity,
      float carryLift,
      boolean carryStick,
      float carrySway,
      Optional<Float> carryMargin,
      boolean sounds,
      boolean hoverOutline,
      int outlineColor
   ) {
      this(
         hideHud,
         hideChat,
         hidePlayer,
         inventoryPanel,
         showCounts,
         countsOnTop,
         highlightColor,
         shadows,
         shadowOpacity,
         carryLift,
         carryStick,
         carrySway,
         carryMargin,
         sounds,
         hoverOutline,
         outlineColor,
         SlotBinding.CountFacing.CAMERA,
         true
      );
   }

   public static InterfaceOptions.Builder builder() {
      return new InterfaceOptions.Builder(DEFAULT);
   }

   public InterfaceOptions.Builder toBuilder() {
      return new InterfaceOptions.Builder(this);
   }

   public static final class Builder {
      private boolean hideHud;
      private boolean hideChat;
      private boolean hidePlayer;
      private boolean inventoryPanel;
      private boolean showCounts;
      private boolean countsOnTop;
      private int highlightColor;
      private boolean shadows;
      private float shadowOpacity;
      private float carryLift;
      private boolean carryStick;
      private float carrySway;
      private Optional<Float> carryMargin;
      private boolean sounds;
      private boolean hoverOutline;
      private int outlineColor;
      private SlotBinding.CountFacing carryCountFacing;
      private boolean showBars;

      private Builder(InterfaceOptions from) {
         this.hideHud = from.hideHud;
         this.hideChat = from.hideChat;
         this.hidePlayer = from.hidePlayer;
         this.inventoryPanel = from.inventoryPanel;
         this.showCounts = from.showCounts;
         this.countsOnTop = from.countsOnTop;
         this.highlightColor = from.highlightColor;
         this.shadows = from.shadows;
         this.shadowOpacity = from.shadowOpacity;
         this.carryLift = from.carryLift;
         this.carryStick = from.carryStick;
         this.carrySway = from.carrySway;
         this.carryMargin = from.carryMargin;
         this.hoverOutline = from.hoverOutline;
         this.outlineColor = from.outlineColor;
         this.carryCountFacing = from.carryCountFacing;
         this.showBars = from.showBars;
         this.sounds = from.sounds;
      }

      public InterfaceOptions.Builder hideHud(boolean value) {
         this.hideHud = value;
         return this;
      }

      public InterfaceOptions.Builder hideChat(boolean value) {
         this.hideChat = value;
         return this;
      }

      public InterfaceOptions.Builder hidePlayer(boolean value) {
         this.hidePlayer = value;
         return this;
      }

      public InterfaceOptions.Builder inventoryPanel(boolean value) {
         this.inventoryPanel = value;
         return this;
      }

      public InterfaceOptions.Builder showCounts(boolean value) {
         this.showCounts = value;
         return this;
      }

      public InterfaceOptions.Builder countsOnTop(boolean value) {
         this.countsOnTop = value;
         return this;
      }

      public InterfaceOptions.Builder highlightColor(int argb) {
         this.highlightColor = argb;
         return this;
      }

      public InterfaceOptions.Builder shadows(boolean value, float opacity) {
         this.shadows = value;
         this.shadowOpacity = opacity;
         return this;
      }

      public InterfaceOptions.Builder carry(float lift, boolean stick, float sway) {
         this.carryLift = lift;
         this.carryStick = stick;
         this.carrySway = sway;
         return this;
      }

      public InterfaceOptions.Builder carryMargin(float pixels) {
         this.carryMargin = Optional.of(pixels);
         return this;
      }

      public InterfaceOptions.Builder sounds(boolean value) {
         this.sounds = value;
         return this;
      }

      public InterfaceOptions.Builder hoverOutline(boolean value, int rgb) {
         this.hoverOutline = value;
         this.outlineColor = rgb;
         return this;
      }

      public InterfaceOptions.Builder carryCountFacing(SlotBinding.CountFacing facing) {
         this.carryCountFacing = facing;
         return this;
      }

      public InterfaceOptions.Builder showBars(boolean value) {
         this.showBars = value;
         return this;
      }

      public InterfaceOptions build() {
         return new InterfaceOptions(
            this.hideHud,
            this.hideChat,
            this.hidePlayer,
            this.inventoryPanel,
            this.showCounts,
            this.countsOnTop,
            this.highlightColor,
            this.shadows,
            this.shadowOpacity,
            this.carryLift,
            this.carryStick,
            this.carrySway,
            this.carryMargin,
            this.sounds,
            this.hoverOutline,
            this.outlineColor,
            this.carryCountFacing,
            this.showBars
         );
      }
   }

   private record Looks(boolean hoverOutline, int outlineColor, SlotBinding.CountFacing carryCountFacing, boolean showBars) {
      static final MapCodec<InterfaceOptions.Looks> MAP_CODEC = RecordCodecBuilder.<InterfaceOptions.Looks>mapCodec(
         instance -> instance.group(
               StrictCodecs.optional(Codec.BOOL, "hover_outline", InterfaceOptions.DEFAULT.hoverOutline).forGetter(InterfaceOptions.Looks::hoverOutline),
               StrictCodecs.optional(Visual.COLOR, "outline_color", InterfaceOptions.DEFAULT.outlineColor).forGetter(InterfaceOptions.Looks::outlineColor),
               StrictCodecs.optional(SlotBinding.CountFacing.CODEC, "carry_count_facing", InterfaceOptions.DEFAULT.carryCountFacing)
                  .forGetter(InterfaceOptions.Looks::carryCountFacing),
               StrictCodecs.optional(Codec.BOOL, "show_bars", InterfaceOptions.DEFAULT.showBars).forGetter(InterfaceOptions.Looks::showBars)
            )
            .apply(instance, InterfaceOptions.Looks::new)
      );
   }
}
