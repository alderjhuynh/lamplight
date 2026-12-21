package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Optional;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record TankBinding(
   String tank,
   Box inner,
   boolean round,
   Optional<Vector3fc> spout,
   float pourRange,
   float pourAngle,
   Optional<Vector3fc> opening,
   float pourHeight,
   Optional<MassLook> mass,
   float wallGap,
   float inset
) {
   public static final float DEFAULT_INSET = 0.05F;
   public static final float DEFAULT_POUR_RANGE = 2.5F;
   public static final float DEFAULT_POUR_ANGLE = 100.0F;
   public static final float DEFAULT_POUR_HEIGHT = 3.0F;
   public static final Codec<TankBinding> CODEC = StrictCodecs.<TankBinding>record(
      instance -> instance.group(
            Codec.STRING.fieldOf("tank").forGetter(TankBinding::tank),
            Box.CODEC.fieldOf("inner").forGetter(TankBinding::inner),
            StrictCodecs.optional(Codec.BOOL, "round", false).forGetter(TankBinding::round),
            StrictCodecs.optional(StrictCodecs.VEC3, "spout").forGetter(binding -> binding.spout.map(Vector3f::new)),
            StrictCodecs.optional(Codec.floatRange(0.5F, 64.0F), "pour_range", 2.5F).forGetter(TankBinding::pourRange),
            StrictCodecs.optional(Codec.floatRange(0.0F, 135.0F), "pour_angle", 100.0F).forGetter(TankBinding::pourAngle),
            StrictCodecs.optional(StrictCodecs.VEC3, "opening").forGetter(binding -> binding.opening.map(Vector3f::new)),
            StrictCodecs.optional(Codec.floatRange(0.0F, 32.0F), "pour_height", 3.0F).forGetter(TankBinding::pourHeight),
            StrictCodecs.optional(MassLook.CODEC, "mass").forGetter(TankBinding::mass),
            StrictCodecs.optional(Codec.floatRange(0.0F, 8.0F), "wall_gap", 0.0F).forGetter(TankBinding::wallGap),
            StrictCodecs.optional(Codec.floatRange(0.0F, 2.0F), "inset", 0.05F).forGetter(TankBinding::inset)
         )
         .apply(
            instance,
            (tank, inner, round, spout, range, angle, opening, height, mass, gap, inset) -> new TankBinding(
               tank, inner, round, spout.map(vector -> (Vector3fc)vector), range, angle, opening.map(vector -> (Vector3fc)vector), height, mass, gap, inset
            )
         )
   );

   public TankBinding {
      spout = spout.map(Vector3f::new);
      opening = opening.map(Vector3f::new);
   }

   public TankBinding(
      String tank, Box inner, boolean round, Optional<Vector3fc> spout, float pourRange, float pourAngle, Optional<Vector3fc> opening, float pourHeight
   ) {
      this(tank, inner, round, spout, pourRange, pourAngle, opening, pourHeight, Optional.empty(), 0.0F);
   }

   public TankBinding(
      String tank,
      Box inner,
      boolean round,
      Optional<Vector3fc> spout,
      float pourRange,
      float pourAngle,
      Optional<Vector3fc> opening,
      float pourHeight,
      Optional<MassLook> mass,
      float wallGap
   ) {
      this(tank, inner, round, spout, pourRange, pourAngle, opening, pourHeight, mass, wallGap, 0.05F);
   }

   public static TankBinding of(String tank, Box inner) {
      return new TankBinding(tank, inner, false, Optional.empty(), 2.5F, 100.0F, Optional.empty(), 3.0F, Optional.empty(), 0.0F, 0.05F);
   }

   public TankBinding withSpout(float x, float y, float z) {
      return new TankBinding(
         this.tank,
         this.inner,
         this.round,
         Optional.of(new Vector3f(x, y, z)),
         this.pourRange,
         this.pourAngle,
         this.opening,
         this.pourHeight,
         this.mass,
         this.wallGap,
         this.inset
      );
   }

   public TankBinding withMass(MassLook look) {
      return new TankBinding(
         this.tank,
         this.inner,
         this.round,
         this.spout,
         this.pourRange,
         this.pourAngle,
         this.opening,
         this.pourHeight,
         Optional.ofNullable(look),
         this.wallGap,
         this.inset
      );
   }

   public TankBinding withWallGap(float pixels) {
      return new TankBinding(
         this.tank,
         this.inner,
         this.round,
         this.spout,
         this.pourRange,
         this.pourAngle,
         this.opening,
         this.pourHeight,
         this.mass,
         Math.max(0.0F, pixels),
         this.inset
      );
   }

   public TankBinding withInset(float pixels) {
      return new TankBinding(
         this.tank,
         this.inner,
         this.round,
         this.spout,
         this.pourRange,
         this.pourAngle,
         this.opening,
         this.pourHeight,
         this.mass,
         this.wallGap,
         Math.max(0.0F, pixels)
      );
   }

   public Vector3f mouth() {
      return this.opening
         .<Vector3f>map(Vector3f::new)
         .orElseGet(
            () -> new Vector3f((this.inner.from().x() + this.inner.to().x()) / 2.0F, this.inner.to().y(), (this.inner.from().z() + this.inner.to().z()) / 2.0F)
         );
   }
}
