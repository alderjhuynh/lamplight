package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;

public record OutputBinding(String output, SlotBinding.ItemDisplay display, float size, SlotBinding.CountFacing countFacing) {
   public static final Codec<OutputBinding> CODEC = StrictCodecs.<OutputBinding>record(
      instance -> instance.group(
            Codec.STRING.fieldOf("output").forGetter(OutputBinding::output),
            StrictCodecs.optional(SlotBinding.ItemDisplay.CODEC, "display", SlotBinding.ItemDisplay.FLOATING).forGetter(OutputBinding::display),
            StrictCodecs.optional(Codec.floatRange(1.0F, 64.0F), "size", 8.0F).forGetter(OutputBinding::size),
            StrictCodecs.optional(SlotBinding.CountFacing.CODEC, "count_facing", SlotBinding.CountFacing.UP).forGetter(OutputBinding::countFacing)
         )
         .apply(instance, OutputBinding::new)
   );

   public OutputBinding(String output, SlotBinding.ItemDisplay display, float size) {
      this(output, display, size, SlotBinding.CountFacing.UP);
   }

   public static OutputBinding of(String output) {
      return new OutputBinding(output, SlotBinding.ItemDisplay.FLOATING, 8.0F);
   }
}
