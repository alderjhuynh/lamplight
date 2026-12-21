package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Optional;
import net.minecraft.util.StringRepresentable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record ControlBinding(
   String control, ControlBinding.Type type, Vector3fc axis, float[] range, boolean circular, Vector3fc pivot, Optional<Visual> base, float smoothing
) {
   public static final float DEFAULT_SMOOTHING = 0.05F;
   public static final Codec<ControlBinding> CODEC = StrictCodecs.<ControlBinding>record(
      instance -> instance.group(
            Codec.STRING.fieldOf("control").forGetter(ControlBinding::control),
            ControlBinding.Type.CODEC.fieldOf("type").forGetter(ControlBinding::type),
            StrictCodecs.optional(StrictCodecs.VEC3, "axis").forGetter(b -> Optional.of(new Vector3f(b.axis))),
            StrictCodecs.optional(StrictCodecs.RANGE, "range").forGetter(b -> Optional.of(b.range)),
            StrictCodecs.optional(Codec.BOOL, "circular", true).forGetter(ControlBinding::circular),
            StrictCodecs.optional(StrictCodecs.VEC3, "pivot", new Vector3f()).forGetter(b -> new Vector3f(b.pivot)),
            StrictCodecs.optional(Visual.CODEC, "base").forGetter(ControlBinding::base),
            StrictCodecs.optional(Codec.floatRange(0.0F, 10.0F), "smoothing", 0.05F).forGetter(ControlBinding::smoothing)
         )
         .apply(instance, (control, type, axis, range, circular, pivot, base, smoothing) -> {
            Vector3fc var10004 = (Vector3fc)axis.orElseGet(() -> new Vector3f(type.defaultAxis));
            float[] rec$ = type.defaultRange;
            return new ControlBinding(control, type, var10004, range.orElseGet(() -> (float[])rec$.clone()), circular, pivot, base, smoothing);
         })
   );

   @SuppressWarnings("unused")
   public ControlBinding {
      Vector3fc var9 = new Vector3f(axis).normalize();
      if (!Float.isFinite(var9.x())) {
         throw new IllegalArgumentException("Control axis must not be zero");
      }

      range = (float[])range.clone();
      Vector3fc var11 = new Vector3f(pivot);
   }

   public static ControlBinding of(String control, ControlBinding.Type type) {
      return new ControlBinding(control, type, type.defaultAxis, type.defaultRange, true, new Vector3f(), Optional.empty(), 0.05F);
   }

   public ControlBinding withBase(Visual visual) {
      return new ControlBinding(this.control, this.type, this.axis, this.range, this.circular, this.pivot, Optional.of(visual), this.smoothing);
   }

   public ControlBinding withSmoothing(float seconds) {
      return new ControlBinding(this.control, this.type, this.axis, this.range, this.circular, this.pivot, this.base, seconds);
   }

   public float movement(float fraction) {
      return this.range[0] + (this.range[1] - this.range[0]) * fraction;
   }

   public enum Type implements StringRepresentable {
      BUTTON("button", new Vector3f(0.0F, -1.0F, 0.0F), new float[]{0.0F, 1.0F}),
      TOGGLE("toggle", new Vector3f(1.0F, 0.0F, 0.0F), new float[]{-25.0F, 25.0F}),
      KNOB("knob", new Vector3f(0.0F, 1.0F, 0.0F), new float[]{135.0F, -135.0F}),
      SLIDER("slider", new Vector3f(1.0F, 0.0F, 0.0F), new float[]{0.0F, 8.0F});

      public static final Codec<ControlBinding.Type> CODEC = StringRepresentable.fromEnum(ControlBinding.Type::values);
      private final String name;
      private final Vector3fc defaultAxis;
      private final float[] defaultRange;

      Type(String name, Vector3fc defaultAxis, float[] defaultRange) {
         this.name = name;
         this.defaultAxis = defaultAxis;
         this.defaultRange = defaultRange;
      }

      public boolean rotates() {
         return this == KNOB || this == TOGGLE;
      }

      public String getSerializedName() {
         return this.name;
      }
   }
}
