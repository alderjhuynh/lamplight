package com.aura.lamplight.ambrosia.stations.api.scene.fx;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.List;
import org.jetbrains.annotations.ApiStatus.Experimental;

@Experimental
public record EffectDefinition(List<EffectStep> steps) {
   public static final Codec<EffectDefinition> CODEC = StrictCodecs.<EffectDefinition>record(
      instance -> instance.group(EffectStep.CODEC.listOf().fieldOf("steps").forGetter(EffectDefinition::steps)).apply(instance, EffectDefinition::new)
   );

   public EffectDefinition {
      steps = List.copyOf(steps);
   }

   public static EffectDefinition of(EffectStep... steps) {
      return new EffectDefinition(List.of(steps));
   }
}
