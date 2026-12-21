package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record LightDefinition(int level, float radius, int color, float flicker, Vector3fc offset) {
   public static final Codec<LightDefinition> CODEC = StrictCodecs.<LightDefinition>record(
      instance -> instance.group(
            StrictCodecs.optional(Codec.intRange(0, 15), "level", 14).forGetter(LightDefinition::level),
            StrictCodecs.optional(Codec.floatRange(1.0F, 256.0F), "radius", 16.0F).forGetter(LightDefinition::radius),
            StrictCodecs.optional(Visual.COLOR, "color", -2130716256).forGetter(LightDefinition::color),
            StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "flicker", 0.12F).forGetter(LightDefinition::flicker),
            StrictCodecs.optional(StrictCodecs.VEC3, "offset", new Vector3f()).forGetter(light -> new Vector3f(light.offset))
         )
         .apply(instance, LightDefinition::new)
   );

   public LightDefinition(int level, float radius, int color, float flicker, Vector3fc offset) {
      Vector3fc var6 = new Vector3f(offset);
      this.level = level;
      this.radius = radius;
      this.color = color;
      this.flicker = flicker;
      this.offset = var6;
   }

   public static LightDefinition of(int level, float radius) {
      return new LightDefinition(level, radius, -2130716256, 0.12F, new Vector3f());
   }
}
