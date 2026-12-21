package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

public record ClearViewOptions(boolean entities, boolean particles, float radius, float soft, boolean blocks, ClearViewOptions.Surface surface, float fade) {
   public static final ClearViewOptions DEFAULT = new ClearViewOptions(true, true, 16.0F, 12.0F, true, ClearViewOptions.Surface.BLOCK, 1.0F);
   public static final ClearViewOptions OFF = new ClearViewOptions(false, false, 0.0F, 1.0F, false, ClearViewOptions.Surface.BLOCK, 0.0F);
   public static final Codec<ClearViewOptions> CODEC = StrictCodecs.<ClearViewOptions>record(
      instance -> instance.group(
            StrictCodecs.optional(Codec.BOOL, "entities", DEFAULT.entities).forGetter(ClearViewOptions::entities),
            StrictCodecs.optional(Codec.BOOL, "particles", DEFAULT.particles).forGetter(ClearViewOptions::particles),
            StrictCodecs.optional(Codec.floatRange(0.0F, 256.0F), "radius", DEFAULT.radius).forGetter(ClearViewOptions::radius),
            StrictCodecs.optional(Codec.floatRange(1.0F, 256.0F), "soft", DEFAULT.soft).forGetter(ClearViewOptions::soft),
            StrictCodecs.optional(Codec.BOOL, "blocks", DEFAULT.blocks).forGetter(ClearViewOptions::blocks),
            StrictCodecs.optional(ClearViewOptions.Surface.CODEC, "surface", DEFAULT.surface).forGetter(ClearViewOptions::surface),
            StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "fade", DEFAULT.fade).forGetter(ClearViewOptions::fade)
         )
         .apply(instance, ClearViewOptions::new)
   );

   public ClearViewOptions(boolean entities, boolean particles, float radius, float soft) {
      this(entities, particles, radius, soft, DEFAULT.blocks);
   }

   public ClearViewOptions(boolean entities, boolean particles, float radius, float soft, boolean blocks) {
      this(entities, particles, radius, soft, blocks, DEFAULT.surface);
   }

   public ClearViewOptions(boolean entities, boolean particles, float radius, float soft, boolean blocks, ClearViewOptions.Surface surface) {
      this(entities, particles, radius, soft, blocks, surface, DEFAULT.fade);
   }

   public ClearViewOptions withBlocks(boolean value) {
      return new ClearViewOptions(this.entities, this.particles, this.radius, this.soft, value, this.surface, this.fade);
   }

   public ClearViewOptions withSurface(ClearViewOptions.Surface value) {
      return new ClearViewOptions(this.entities, this.particles, this.radius, this.soft, this.blocks, value, this.fade);
   }

   public ClearViewOptions withFade(float value) {
      return new ClearViewOptions(this.entities, this.particles, this.radius, this.soft, this.blocks, this.surface, value);
   }

   public enum Surface implements StringRepresentable {
      BLOCK,
      PLACING;

      public static final Codec<ClearViewOptions.Surface> CODEC = StringRepresentable.fromEnum(ClearViewOptions.Surface::values);

      public String getSerializedName() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }
}
