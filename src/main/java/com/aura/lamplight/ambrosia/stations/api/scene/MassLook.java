package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import net.minecraft.resources.Identifier;

public record MassLook(Identifier texture, int tint, float firmness, float gloss, float grain, float tile, float cell, float relief) {
   public static final float DEFAULT_FIRMNESS = 0.5F;
   public static final float DEFAULT_GLOSS = 0.3F;
   public static final float DEFAULT_GRAIN = 0.3F;
   public static final float DEFAULT_TILE = 16.0F;
   public static final float TEXEL_CELL = 0.0F;
   public static final float DEFAULT_RELIEF = 0.0F;
   public static final Codec<MassLook> CODEC = StrictCodecs.<MassLook>record(
      instance -> instance.group(
            Identifier.CODEC.fieldOf("texture").forGetter(MassLook::texture),
            StrictCodecs.optional(Visual.COLOR, "tint", -1).forGetter(MassLook::tint),
            StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "firmness", 0.5F).forGetter(MassLook::firmness),
            StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "gloss", 0.3F).forGetter(MassLook::gloss),
            StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "grain", 0.3F).forGetter(MassLook::grain),
            StrictCodecs.optional(Codec.floatRange(1.0F, 256.0F), "tile", 16.0F).forGetter(MassLook::tile),
            StrictCodecs.optional(Codec.floatRange(0.0F, 16.0F), "cell", 0.0F).forGetter(MassLook::cell),
            StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "relief", 0.0F).forGetter(MassLook::relief)
         )
         .apply(instance, MassLook::new)
   );

   public MassLook {
      firmness = Math.max(0.0F, Math.min(1.0F, firmness));
      gloss = Math.max(0.0F, Math.min(1.0F, gloss));
      grain = Math.max(0.0F, Math.min(1.0F, grain));
      tile = Math.max(1.0F, tile);
      cell = Math.max(0.0F, Math.min(16.0F, cell));
      relief = Math.max(0.0F, Math.min(1.0F, relief));
   }

   public float cellPixels() {
      return this.cell > 0.0F ? this.cell : this.tile / 16.0F;
   }

   public static MassLook of(Identifier texture) {
      return new MassLook(texture, -1, 0.5F, 0.3F, 0.3F, 16.0F, 0.0F, 0.0F);
   }

   public MassLook tinted(int rgb) {
      return new MassLook(this.texture, 0xFF000000 | rgb, this.firmness, this.gloss, this.grain, this.tile, this.cell, this.relief);
   }

   public MassLook firm(float amount) {
      return new MassLook(this.texture, this.tint, amount, this.gloss, this.grain, this.tile, this.cell, this.relief);
   }

   public MassLook glossy(float amount) {
      return new MassLook(this.texture, this.tint, this.firmness, amount, this.grain, this.tile, this.cell, this.relief);
   }

   public MassLook grainy(float amount) {
      return new MassLook(this.texture, this.tint, this.firmness, this.gloss, amount, this.tile, this.cell, this.relief);
   }

   public MassLook tiled(float pixels) {
      return new MassLook(this.texture, this.tint, this.firmness, this.gloss, this.grain, pixels, this.cell, this.relief);
   }

   public MassLook celled(float pixels) {
      return new MassLook(this.texture, this.tint, this.firmness, this.gloss, this.grain, this.tile, pixels, this.relief);
   }

   public MassLook shaped(float amount) {
      return new MassLook(this.texture, this.tint, this.firmness, this.gloss, this.grain, this.tile, this.cell, amount);
   }
}
