package com.aura.lamplight.ambrosia.stations.api.scene.fx;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.ApiStatus.Experimental;

@Experimental
public record FeedbackOptions(Map<FeedbackOptions.Cue, SoundCue> sounds, List<Reaction> reactions, float impactMinSpeed) {
   public static final float DEFAULT_IMPACT_SPEED = 12.0F;
   public static final FeedbackOptions DEFAULT = new FeedbackOptions(Map.of(), List.of(), 12.0F);
   public static final Codec<Map<FeedbackOptions.Cue, SoundCue>> SOUNDS_CODEC = Codec.unboundedMap(FeedbackOptions.Cue.CODEC, SoundCue.CODEC);
   public static final Codec<FeedbackOptions> CODEC = StrictCodecs.<FeedbackOptions>record(
      instance -> instance.group(
            StrictCodecs.optional(SOUNDS_CODEC, "sounds", Map.of()).forGetter(FeedbackOptions::sounds),
            StrictCodecs.optional(Reaction.CODEC.listOf(), "reactions", List.of()).forGetter(FeedbackOptions::reactions),
            StrictCodecs.optional(Codec.floatRange(0.0F, 10000.0F), "impact_min_speed", 12.0F).forGetter(FeedbackOptions::impactMinSpeed)
         )
         .apply(instance, FeedbackOptions::new)
   );

   public FeedbackOptions {
      sounds = Map.copyOf(sounds);
      reactions = List.copyOf(reactions);
   }

   public enum Cue implements StringRepresentable {
      PICK_UP,
      PUT_DOWN,
      GRAB,
      SET_DOWN,
      TOGGLE,
      BUTTON,
      DETENT,
      POUR,
      LANDING;

      public static final Codec<FeedbackOptions.Cue> CODEC = StringRepresentable.fromEnum(FeedbackOptions.Cue::values);

      public String getSerializedName() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }
}
