package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Optional;
import net.minecraft.util.StringRepresentable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record JointBinding(String control, JointBinding.Type type, Vector3fc axis, float[] range, Vector3fc pivot, float latch) {
   public static final Codec<JointBinding> CODEC = StrictCodecs.<JointBinding>record(
      instance -> instance.group(
            Codec.STRING.fieldOf("control").forGetter(JointBinding::control),
            JointBinding.Type.CODEC.fieldOf("type").forGetter(JointBinding::type),
            StrictCodecs.optional(StrictCodecs.VEC3, "axis").forGetter(j -> Optional.of(new Vector3f(j.axis))),
            StrictCodecs.optional(StrictCodecs.RANGE, "range").forGetter(j -> Optional.of(j.range)),
            StrictCodecs.optional(StrictCodecs.VEC3, "pivot", new Vector3f()).forGetter(j -> new Vector3f(j.pivot)),
            StrictCodecs.optional(Codec.floatRange(0.0F, 0.5F), "latch", 0.0F).forGetter(JointBinding::latch)
         )
         .apply(instance, (control, type, axis, range, pivot, latch) -> {
            Vector3fc var10004 = (Vector3fc)axis.orElseGet(() -> new Vector3f(type.defaultAxis));
            float[] rec$ = type.defaultRange;
            return new JointBinding(control, type, var10004, range.orElseGet(() -> (float[])rec$.clone()), pivot, latch);
         })
   );

   @SuppressWarnings("unused")
   public JointBinding {
      Vector3fc var7 = new Vector3f(axis).normalize();
      if (!Float.isFinite(var7.x())) {
         throw new IllegalArgumentException("Joint axis must not be zero");
      }

      range = (float[])range.clone();
      Vector3fc var9 = new Vector3f(pivot);
   }

   public static JointBinding of(String control, JointBinding.Type type) {
      return new JointBinding(control, type, type.defaultAxis, type.defaultRange, new Vector3f(), 0.0F);
   }

   public JointBinding withRange(float shut, float open) {
      return new JointBinding(this.control, this.type, this.axis, new float[]{shut, open}, this.pivot, this.latch);
   }

   public JointBinding withAxis(Vector3fc value, Vector3fc through) {
      return new JointBinding(this.control, this.type, value, this.range, through, this.latch);
   }

   public JointBinding withLatch(float share) {
      return new JointBinding(this.control, this.type, this.axis, this.range, this.pivot, share);
   }

   public float movement(float fraction) {
      return this.range[0] + (this.range[1] - this.range[0]) * fraction;
   }

   public enum Type implements StringRepresentable {
      HINGE("hinge", new Vector3f(0.0F, 1.0F, 0.0F), new float[]{0.0F, 90.0F}),
      SLIDE("slide", new Vector3f(0.0F, 0.0F, 1.0F), new float[]{0.0F, 8.0F});

      public static final Codec<JointBinding.Type> CODEC = StringRepresentable.fromEnum(JointBinding.Type::values);
      private final String name;
      private final Vector3fc defaultAxis;
      private final float[] defaultRange;

      Type(String name, Vector3fc defaultAxis, float[] defaultRange) {
         this.name = name;
         this.defaultAxis = defaultAxis;
         this.defaultRange = defaultRange;
      }

      public String getSerializedName() {
         return this.name;
      }
   }
}
