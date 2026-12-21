package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import net.minecraft.util.StringRepresentable;

public record CaptionOptions(CaptionOptions.Edge edge, int color, int background) {
   public static final CaptionOptions DEFAULT = new CaptionOptions(CaptionOptions.Edge.TOP, -1, Integer.MIN_VALUE);
   public static final Codec<CaptionOptions> CODEC = StrictCodecs.<CaptionOptions>record(
      instance -> instance.group(
            StrictCodecs.optional(CaptionOptions.Edge.CODEC, "edge", DEFAULT.edge).forGetter(CaptionOptions::edge),
            StrictCodecs.optional(Visual.COLOR, "color", DEFAULT.color).forGetter(CaptionOptions::color),
            StrictCodecs.optional(Visual.COLOR, "background", DEFAULT.background).forGetter(CaptionOptions::background)
         )
         .apply(instance, CaptionOptions::new)
   );

   public enum Edge implements StringRepresentable {
      TOP("top"),
      BOTTOM("bottom");

      public static final Codec<CaptionOptions.Edge> CODEC = StringRepresentable.fromEnum(CaptionOptions.Edge::values);
      private final String name;

      Edge(String name) {
         this.name = name;
      }

      public String getSerializedName() {
         return this.name;
      }
   }
}
