package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.util.StringRepresentable;
import org.joml.Vector2f;
import org.joml.Vector2fc;

public record PlaceSurface(
   Vector2fc from,
   Vector2fc to,
   float height,
   float clearance,
   float aimHeight,
   Optional<Float> wall,
   Set<PlaceSurface.Side> open,
   Optional<Float> headroom,
   PlaceSurface.FlatRest flatRest,
   PlaceSurface.Fill fill
) {
   private static final Codec<Vector2fc> XZ = Codec.FLOAT
      .listOf()
      .comapFlatMap(
         list -> list.size() == 2
            ? DataResult.success(new Vector2f((Float)list.get(0), (Float)list.get(1)))
            : DataResult.error(() -> "Expected [x, z], got " + list),
         vector -> List.of(vector.x(), vector.y())
      );
   public static final Codec<PlaceSurface> CODEC = StrictCodecs.<PlaceSurface>record(
      instance -> instance.group(
            XZ.fieldOf("from").forGetter(PlaceSurface::from),
            XZ.fieldOf("to").forGetter(PlaceSurface::to),
            Codec.FLOAT.fieldOf("height").forGetter(PlaceSurface::height),
            StrictCodecs.optional(Codec.floatRange(0.5F, 256.0F), "clearance", 64.0F).forGetter(PlaceSurface::clearance),
            StrictCodecs.optional(Codec.floatRange(0.0F, 256.0F), "aim_height", 0.0F).forGetter(PlaceSurface::aimHeight),
            StrictCodecs.optional(Codec.FLOAT, "wall").forGetter(PlaceSurface::wall),
            StrictCodecs.optional(PlaceSurface.Side.CODEC.listOf().<Set<PlaceSurface.Side>>xmap(Set::copyOf, List::copyOf), "open", Set.of()).forGetter(PlaceSurface::open),
            StrictCodecs.optional(Codec.floatRange(0.0F, 256.0F), "headroom").forGetter(PlaceSurface::headroom),
            StrictCodecs.optional(PlaceSurface.FlatRest.CODEC, "flat_rest", PlaceSurface.FlatRest.STAND).forGetter(PlaceSurface::flatRest),
            StrictCodecs.optional(PlaceSurface.Fill.CODEC, "fill", PlaceSurface.Fill.BACK).forGetter(PlaceSurface::fill)
         )
         .apply(instance, PlaceSurface::new)
   );

   public PlaceSurface(Vector2fc from, Vector2fc to, float height, float clearance, float aimHeight, Optional<Float> wall) {
      this(from, to, height, clearance, aimHeight, wall, Set.of());
   }

   public PlaceSurface(Vector2fc from, Vector2fc to, float height, float clearance, float aimHeight, Optional<Float> wall, Set<PlaceSurface.Side> open) {
      this(from, to, height, clearance, aimHeight, wall, open, Optional.empty());
   }

   public PlaceSurface(
      Vector2fc from, Vector2fc to, float height, float clearance, float aimHeight, Optional<Float> wall, Set<PlaceSurface.Side> open, Optional<Float> headroom
   ) {
      this(from, to, height, clearance, aimHeight, wall, open, headroom, PlaceSurface.FlatRest.STAND);
   }

   public PlaceSurface(
      Vector2fc from,
      Vector2fc to,
      float height,
      float clearance,
      float aimHeight,
      Optional<Float> wall,
      Set<PlaceSurface.Side> open,
      Optional<Float> headroom,
      PlaceSurface.FlatRest flatRest
   ) {
      this(from, to, height, clearance, aimHeight, wall, open, headroom, flatRest, PlaceSurface.Fill.BACK);
   }

   @SuppressWarnings("unused")
   public PlaceSurface {
      open = open.isEmpty() ? Set.of() : Collections.unmodifiableSet(EnumSet.copyOf(open));
      Vector2f low = new Vector2f(Math.min(from.x(), to.x()), Math.min(from.y(), to.y()));
      Vector2f high = new Vector2f(Math.max(from.x(), to.x()), Math.max(from.y(), to.y()));
      Vector2fc var13 = low;
      Vector2fc var14 = high;
   }

   public boolean fillsFromMiddle() {
      return this.fill == PlaceSurface.Fill.MIDDLE;
   }

   public boolean flatLies() {
      return this.flatRest == PlaceSurface.FlatRest.LIE;
   }

   public float liftRoom() {
      return this.headroom.orElse(this.clearance);
   }

   public boolean holds(float x, float y, float z) {
      return x >= this.from.x() - 0.01F
         && x <= this.to.x() + 0.01F
         && z >= this.from.y() - 0.01F
         && z <= this.to.y() + 0.01F
         && y >= this.height - 0.01F
         && y <= this.height + this.clearance;
   }

   public enum Fill implements StringRepresentable {
      BACK,
      MIDDLE;

      public static final Codec<PlaceSurface.Fill> CODEC = StringRepresentable.fromEnum(PlaceSurface.Fill::values);

      public String getSerializedName() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }

   public enum FlatRest implements StringRepresentable {
      STAND,
      LIE;

      public static final Codec<PlaceSurface.FlatRest> CODEC = StringRepresentable.fromEnum(PlaceSurface.FlatRest::values);

      public String getSerializedName() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }

   public enum Side implements StringRepresentable {
      FRONT,
      BACK,
      LEFT,
      RIGHT;

      public static final Codec<PlaceSurface.Side> CODEC = StringRepresentable.fromEnum(PlaceSurface.Side::values);

      public String getSerializedName() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }
}
