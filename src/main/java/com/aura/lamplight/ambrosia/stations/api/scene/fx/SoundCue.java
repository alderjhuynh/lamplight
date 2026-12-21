package com.aura.lamplight.ambrosia.stations.api.scene.fx;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.ApiStatus.Experimental;

@Experimental
public record SoundCue(Optional<Identifier> sound, float volume, float pitch, boolean silent) {
   public static final SoundCue SILENT = new SoundCue(Optional.empty(), 0.0F, 1.0F, true);
   private static final Codec<SoundCue> OBJECT = StrictCodecs.<SoundCue>record(
      instance -> instance.group(
            StrictCodecs.optional(Identifier.CODEC, "id").forGetter(SoundCue::sound),
            StrictCodecs.optional(Codec.floatRange(0.0F, 4.0F), "volume", 1.0F).forGetter(SoundCue::volume),
            StrictCodecs.optional(Codec.floatRange(0.1F, 4.0F), "pitch", 1.0F).forGetter(SoundCue::pitch)
         )
         .apply(instance, (sound, volume, pitch) -> new SoundCue(sound, volume, pitch, false))
   );
   private static final Codec<SoundCue> FLAG = Codec.BOOL
      .comapFlatMap(
         value -> value ? DataResult.error(() -> "A sound is a sound id, an object, or false for none; true means nothing") : DataResult.success(SILENT),
         cue -> false
      );
   private static final Codec<SoundCue> ID = Identifier.CODEC.xmap(SoundCue::of, cue -> cue.sound.orElseThrow());
   public static final Codec<SoundCue> CODEC = Codec.either(FLAG, Codec.either(ID, OBJECT))
      .xmap(
         either -> (SoundCue)either.map(cue -> cue, inner -> (SoundCue)inner.map(cue -> cue, cue -> cue)),
         cue -> cue.silent
            ? Either.left(cue)
            : Either.right(cue.volume == 1.0F && cue.pitch == 1.0F && cue.sound.isPresent() ? Either.left(cue) : Either.right(cue))
      );

   public static SoundCue of(Identifier sound) {
      return new SoundCue(Optional.of(sound), 1.0F, 1.0F, false);
   }
}
