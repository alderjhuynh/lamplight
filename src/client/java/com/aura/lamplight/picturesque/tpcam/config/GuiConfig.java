package com.aura.lamplight.picturesque.tpcam.config;

import com.aura.lamplight.picturesque.tpcam.api.client.gui.MapOverlayAnchor;
import com.aura.lamplight.picturesque.tpcam.api.config.IGuiConfig;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.BooleanValue;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.Builder;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.EnumValue;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.IntValue;

public class GuiConfig implements IGuiConfig {
   private final BooleanValue isMapOverlayEnabled;
   private final EnumValue<MapOverlayAnchor> mapOverlayAnchor;
   private final IntValue mapOverlayScale;
   private final IntValue mapOverlayInsetTop;
   private final IntValue mapOverlayInsetRight;
   private final IntValue mapOverlayInsetBottom;
   private final IntValue mapOverlayInsetLeft;

   protected GuiConfig(Builder builder) {
      builder.push("gui");
      builder.push("maps");
      this.isMapOverlayEnabled = builder.comment("Whether to render map previews in the hud when a map item is held.")
         .translation("lamplight.tpcam.configuration.gui.maps.map_item_overlay_enabled")
         .define("map_item_overlay_enabled", true);
      this.mapOverlayAnchor = builder.comment("The directional anchor to use for map item overlay rendering.")
         .translation("lamplight.tpcam.configuration.gui.maps.map_item_overlay_anchor")
         .defineEnum("map_item_overlay_anchor", MapOverlayAnchor.BOTTOM, MapOverlayAnchor.values());
      this.mapOverlayScale = builder.comment("The scale to use for map item overlay rendering.")
         .translation("lamplight.tpcam.configuration.gui.maps.map_item_overlay_scale")
         .defineInRange("map_item_overlay_scale", 40, 5, 100);
      builder.push("insets");
      this.mapOverlayInsetTop = builder.comment("The inset from the top of the screen.")
         .translation("lamplight.tpcam.configuration.gui.maps.map_item_overlay.insets.top")
         .defineInRange("top", 1, 0, 500);
      this.mapOverlayInsetRight = builder.comment("The inset from the right of the screen.")
         .translation("lamplight.tpcam.configuration.gui.maps.map_item_overlay.insets.right")
         .defineInRange("right", 1, 0, 500);
      this.mapOverlayInsetBottom = builder.comment("The inset from the bottom of the screen.")
         .translation("lamplight.tpcam.configuration.gui.maps.map_item_overlay.insets.bottom")
         .defineInRange("bottom", 1, 0, 500);
      this.mapOverlayInsetLeft = builder.comment("The inset from the left of the screen.")
         .translation("lamplight.tpcam.configuration.gui.maps.map_item_overlay.insets.left")
         .defineInRange("left", 1, 0, 500);
      builder.pop();
      builder.pop();
      builder.pop();
   }

   @Override
   public boolean isMapOverlayEnabled() {
      return (Boolean)this.isMapOverlayEnabled.get();
   }

   @Override
   public MapOverlayAnchor getMapOverlayAnchor() {
      return (MapOverlayAnchor)this.mapOverlayAnchor.get();
   }

   @Override
   public int getMapOverlayScale() {
      return (Integer)this.mapOverlayScale.get();
   }

   @Override
   public int getMapOverlayInsetTop() {
      return (Integer)this.mapOverlayInsetTop.get();
   }

   @Override
   public int getMapOverlayInsetRight() {
      return (Integer)this.mapOverlayInsetRight.get();
   }

   @Override
   public int getMapOverlayInsetBottom() {
      return (Integer)this.mapOverlayInsetBottom.get();
   }

   @Override
   public int getMapOverlayInsetLeft() {
      return (Integer)this.mapOverlayInsetLeft.get();
   }
}
