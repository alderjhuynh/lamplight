package com.aura.lamplight.ambrosia.stations.api.scene.fx;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.ApiStatus.Experimental;

@Experimental
public record NodeFeedback(Map<FeedbackOptions.Cue, SoundCue> sounds, List<Identifier> marks) {
   public static final NodeFeedback DEFAULT = new NodeFeedback(Map.of(), List.of());
   public static final Codec<NodeFeedback> CODEC = StrictCodecs.<NodeFeedback>record(
      instance -> instance.group(
            StrictCodecs.optional(FeedbackOptions.SOUNDS_CODEC, "sounds", Map.of()).forGetter(NodeFeedback::sounds),
            StrictCodecs.optional(Identifier.CODEC.listOf(), "marks", List.of()).forGetter(NodeFeedback::marks)
         )
         .apply(instance, NodeFeedback::new)
   );

   public NodeFeedback {
      sounds = Map.copyOf(sounds);
      marks = List.copyOf(marks);
   }
}
