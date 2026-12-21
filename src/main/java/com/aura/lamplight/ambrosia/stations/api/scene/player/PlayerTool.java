package com.aura.lamplight.ambrosia.stations.api.scene.player;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;

public record PlayerTool(boolean enabled, float tilt, float swing, float scale, boolean holdItems) {
   public static final PlayerTool DEFAULT = new PlayerTool(true, 15.0F, 5.0F, 1.0F, false);
   public static final PlayerTool OFF;
   public static final Codec<PlayerTool> CODEC = StrictCodecs.<PlayerTool>record(
      instance -> instance.group(
            StrictCodecs.optional(Codec.BOOL, "enabled", DEFAULT.enabled).forGetter(PlayerTool::enabled),
            StrictCodecs.optional(Codec.floatRange(-180.0F, 180.0F), "tilt", DEFAULT.tilt).forGetter(PlayerTool::tilt),
            StrictCodecs.optional(Codec.floatRange(0.0F, 45.0F), "swing", DEFAULT.swing).forGetter(PlayerTool::swing),
            StrictCodecs.optional(Codec.floatRange(0.25F, 4.0F), "scale", DEFAULT.scale).forGetter(PlayerTool::scale),
            StrictCodecs.optional(Codec.BOOL, "hold_items", DEFAULT.holdItems).forGetter(PlayerTool::holdItems)
         )
         .apply(instance, PlayerTool::new)
   );

   public PlayerTool(boolean enabled, float tilt, float swing, float scale) {
      this(enabled, tilt, swing, scale, false);
   }

   public PlayerTool withTilt(float degrees, float perPixel) {
      return new PlayerTool(this.enabled, degrees, perPixel, this.scale, this.holdItems);
   }

   public PlayerTool withScale(float size) {
      return new PlayerTool(this.enabled, this.tilt, this.swing, size, this.holdItems);
   }

   public PlayerTool holdingItems() {
      return new PlayerTool(this.enabled, this.tilt, this.swing, this.scale, true);
   }

   static {
      OFF = new PlayerTool(false, DEFAULT.tilt, DEFAULT.swing, DEFAULT.scale, false);
   }
}
