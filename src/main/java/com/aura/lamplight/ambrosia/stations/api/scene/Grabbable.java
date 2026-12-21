package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Optional;
import net.minecraft.util.StringRepresentable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record Grabbable(float lift, float sway, boolean stay, Optional<Vector3fc> grip, Optional<GrabPlane> plane, Optional<Box> contact, Grabbable.Hold hold) {
   public static final Grabbable DEFAULT = new Grabbable(4.0F, 1.0F, false, Optional.empty(), Optional.empty(), Optional.empty(), Grabbable.Hold.AUTO);
   public static final Codec<Grabbable> CODEC = StrictCodecs.<Grabbable>record(
      instance -> instance.group(
            StrictCodecs.optional(Codec.floatRange(0.0F, 64.0F), "lift", DEFAULT.lift).forGetter(Grabbable::lift),
            StrictCodecs.optional(Codec.floatRange(0.0F, 4.0F), "sway", DEFAULT.sway).forGetter(Grabbable::sway),
            StrictCodecs.optional(Codec.BOOL, "stay", DEFAULT.stay).forGetter(Grabbable::stay),
            StrictCodecs.optional(StrictCodecs.VEC3, "grip").forGetter(g -> g.grip.map(Vector3f::new)),
            StrictCodecs.optional(GrabPlane.CODEC, "plane").forGetter(Grabbable::plane),
            StrictCodecs.optional(Box.CODEC, "contact").forGetter(Grabbable::contact),
            StrictCodecs.optional(Grabbable.Hold.CODEC, "hold", DEFAULT.hold).forGetter(Grabbable::hold)
         )
         .apply(instance, (lift, sway, stay, grip, plane, contact, hold) -> new Grabbable(lift, sway, stay, grip.map(v -> (Vector3fc)v), plane, contact, hold))
   );

   public Grabbable {
      grip = grip.map(Vector3f::new);
   }

   public enum Hold implements StringRepresentable {
      AUTO("auto"),
      DRAG("drag"),
      CLICK("click");

      public static final Codec<Grabbable.Hold> CODEC = StringRepresentable.fromEnum(Grabbable.Hold::values);
      private final String name;

      Hold(String name) {
         this.name = name;
      }

      public String getSerializedName() {
         return this.name;
      }
   }
}
