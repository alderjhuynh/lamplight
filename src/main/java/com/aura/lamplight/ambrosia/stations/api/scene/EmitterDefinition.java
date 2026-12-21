package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record EmitterDefinition(
   Identifier particle, float rate, Vector3fc offset, Vector3fc velocity, float spread, Optional<Integer> color, boolean enabled, float scale, boolean inLiquid
) {
   public static final Codec<EmitterDefinition> CODEC = StrictCodecs.<EmitterDefinition>record(
      instance -> instance.group(
            Identifier.CODEC.fieldOf("particle").forGetter(EmitterDefinition::particle),
            StrictCodecs.optional(Codec.floatRange(0.0F, 200.0F), "rate", 4.0F).forGetter(EmitterDefinition::rate),
            StrictCodecs.optional(StrictCodecs.VEC3, "offset", new Vector3f()).forGetter(e -> new Vector3f(e.offset)),
            StrictCodecs.optional(StrictCodecs.VEC3, "velocity", new Vector3f()).forGetter(e -> new Vector3f(e.velocity)),
            StrictCodecs.optional(Codec.floatRange(0.0F, 64.0F), "spread", 0.5F).forGetter(EmitterDefinition::spread),
            StrictCodecs.optional(Visual.COLOR, "color").forGetter(EmitterDefinition::color),
            StrictCodecs.optional(Codec.BOOL, "enabled", true).forGetter(EmitterDefinition::enabled),
            StrictCodecs.optional(Codec.floatRange(0.05F, 20.0F), "scale", 1.0F).forGetter(EmitterDefinition::scale),
            StrictCodecs.optional(Codec.BOOL, "in_liquid", false).forGetter(EmitterDefinition::inLiquid)
         )
         .apply(instance, EmitterDefinition::new)
   );

   @SuppressWarnings("unused")
   public EmitterDefinition {
      Vector3fc var10 = new Vector3f(offset);
      Vector3fc var11 = new Vector3f(velocity);
   }
}
