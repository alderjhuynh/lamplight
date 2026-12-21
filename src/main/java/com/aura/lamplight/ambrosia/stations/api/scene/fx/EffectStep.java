package com.aura.lamplight.ambrosia.stations.api.scene.fx;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.aura.lamplight.ambrosia.stations.api.scene.Visual;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.ApiStatus.Experimental;
import org.joml.Vector3f;
import org.joml.Vector3fc;

@Experimental
public sealed interface EffectStep
   permits EffectStep.Particles,
   EffectStep.Sound,
   EffectStep.Light,
   EffectStep.Shake,
   EffectStep.Emit,
   EffectStep.Ripple,
   EffectStep.EntitySound,
   EffectStep.EntityEvent,
   EffectStep.Gesture {
   Map<String, MapCodec<? extends EffectStep>> TYPES = Map.of(
      "particles",
      StrictCodecs.closed(EffectStep.Particles.MAP_CODEC),
      "sound",
      StrictCodecs.closed(EffectStep.Sound.MAP_CODEC),
      "light",
      StrictCodecs.closed(EffectStep.Light.MAP_CODEC),
      "shake",
      StrictCodecs.closed(EffectStep.Shake.MAP_CODEC),
      "emit",
      StrictCodecs.closed(EffectStep.Emit.MAP_CODEC),
      "ripple",
      StrictCodecs.closed(EffectStep.Ripple.MAP_CODEC),
      "entity_sound",
      StrictCodecs.closed(EffectStep.EntitySound.MAP_CODEC),
      "entity_event",
      StrictCodecs.closed(EffectStep.EntityEvent.MAP_CODEC),
      "entity_gesture",
      StrictCodecs.closed(EffectStep.Gesture.MAP_CODEC)
   );
   Codec<EffectStep> CODEC = new Codec<EffectStep>() {
      public <T> DataResult<Pair<EffectStep, T>> decode(DynamicOps<T> ops, T input) {
         return ops.getMap(input)
            .flatMap(
               map -> {
                  T typeValue = (T)map.get("type");
                  return typeValue == null
                     ? DataResult.error(() -> "An effect step needs a \"type\": one of " + String.join(", ", EffectStep.TYPES.keySet()))
                     : ops.getStringValue(typeValue)
                        .flatMap(
                           type -> {
                              MapCodec<? extends EffectStep> codec = EffectStep.TYPES.get(type);
                              return codec == null
                                 ? DataResult.error(() -> "Unknown effect step type \"" + type + "\", known: " + String.join(", ", EffectStep.TYPES.keySet()))
                                 : codec.decode(ops, map).map(step -> Pair.of(step, input));
                           }
                        );
               }
            );
      }

      public <T> DataResult<T> encode(EffectStep step, DynamicOps<T> ops, T prefix) {
         MapCodec<EffectStep> codec = (MapCodec<EffectStep>) (MapCodec<?>) EffectStep.TYPES.get(step.type());
         return codec.encoder().encode(step, ops, prefix);
      }
   };

   String type();

   private static <S extends EffectStep> RecordCodecBuilder<S, String> typeField(String type) {
      return Codec.STRING.fieldOf("type").forGetter(step -> type);
   }

   enum At implements StringRepresentable {
      NODE,
      OTHER,
      POINT;

      public static final Codec<EffectStep.At> CODEC = StringRepresentable.fromEnum(EffectStep.At::values);

      public String getSerializedName() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }

   record Emit(float seconds, EffectStep.At at) implements EffectStep {
      static final MapCodec<EffectStep.Emit> MAP_CODEC = RecordCodecBuilder.<EffectStep.Emit>mapCodec(
         instance -> instance.group(
               EffectStep.typeField("emit"),
               StrictCodecs.optional(Codec.floatRange(0.05F, 30.0F), "seconds", 1.0F).forGetter(EffectStep.Emit::seconds),
               StrictCodecs.optional(EffectStep.At.CODEC, "at", EffectStep.At.NODE).forGetter(EffectStep.Emit::at)
            )
            .apply(instance, (type, seconds, at) -> new EffectStep.Emit(seconds, at))
      );

      @Override
      public String type() {
         return "emit";
      }
   }

   record EntityEvent(String event, int id, int count) implements EffectStep {
      public static final List<String> EVENTS = List.of("hearts", "happy", "angry", "smoke", "eat", "shake");
      static final MapCodec<EffectStep.EntityEvent> MAP_CODEC = RecordCodecBuilder.<EffectStep.EntityEvent>mapCodec(
            instance -> instance.group(
                  EffectStep.typeField("entity_event"),
                  StrictCodecs.optional(Codec.STRING, "event", "").forGetter(EffectStep.EntityEvent::event),
                  StrictCodecs.optional(Codec.intRange(0, 127), "id", -1).forGetter(EffectStep.EntityEvent::id),
                  StrictCodecs.optional(Codec.intRange(1, 32), "count", 7).forGetter(EffectStep.EntityEvent::count)
               )
               .apply(instance, (type, event, id, count) -> new EffectStep.EntityEvent(event, id, count))
         )
         .flatXmap(EffectStep.EntityEvent::check, EffectStep.EntityEvent::check);

      private static DataResult<EffectStep.EntityEvent> check(EffectStep.EntityEvent step) {
         return (step.id >= 0 ? step.event.isEmpty() : EVENTS.contains(step.event))
            ? DataResult.success(step)
            : DataResult.error(() -> "An entity_event needs either \"event\" (" + String.join(", ", EVENTS) + ") or \"id\", got \"" + step.event + "\"");
      }

      @Override
      public String type() {
         return "entity_event";
      }
   }

   record EntitySound(EffectStep.Voice voice, Optional<Identifier> sound, float volume, float pitch) implements EffectStep {
      static final MapCodec<EffectStep.EntitySound> MAP_CODEC = RecordCodecBuilder.<EffectStep.EntitySound>mapCodec(
         instance -> instance.group(
               EffectStep.typeField("entity_sound"),
               StrictCodecs.optional(EffectStep.Voice.CODEC, "voice", EffectStep.Voice.AMBIENT).forGetter(EffectStep.EntitySound::voice),
               StrictCodecs.optional(Identifier.CODEC, "id").forGetter(EffectStep.EntitySound::sound),
               StrictCodecs.optional(Codec.floatRange(0.0F, 4.0F), "volume", 1.0F).forGetter(EffectStep.EntitySound::volume),
               StrictCodecs.optional(Codec.floatRange(0.1F, 4.0F), "pitch", 1.0F).forGetter(EffectStep.EntitySound::pitch)
            )
            .apply(instance, (type, voice, sound, volume, pitch) -> new EffectStep.EntitySound(voice, sound, volume, pitch))
      );

      @Override
      public String type() {
         return "entity_sound";
      }
   }

   record Gesture(String gesture) implements EffectStep {
      static final MapCodec<EffectStep.Gesture> MAP_CODEC = RecordCodecBuilder.<EffectStep.Gesture>mapCodec(
         instance -> instance.group(EffectStep.typeField("entity_gesture"), Codec.STRING.fieldOf("gesture").forGetter(EffectStep.Gesture::gesture))
            .apply(instance, (type, gesture) -> new EffectStep.Gesture(gesture))
      );

      @Override
      public String type() {
         return "entity_gesture";
      }
   }

   record Light(int level, float seconds, EffectStep.At at) implements EffectStep {
      static final MapCodec<EffectStep.Light> MAP_CODEC = RecordCodecBuilder.<EffectStep.Light>mapCodec(
         instance -> instance.group(
               EffectStep.typeField("light"),
               StrictCodecs.optional(Codec.intRange(1, 15), "level", 15).forGetter(EffectStep.Light::level),
               StrictCodecs.optional(Codec.floatRange(0.05F, 10.0F), "seconds", 0.4F).forGetter(EffectStep.Light::seconds),
               StrictCodecs.optional(EffectStep.At.CODEC, "at", EffectStep.At.NODE).forGetter(EffectStep.Light::at)
            )
            .apply(instance, (type, level, seconds, at) -> new EffectStep.Light(level, seconds, at))
      );

      @Override
      public String type() {
         return "light";
      }
   }

   record Particles(
      Identifier style,
      int count,
      Optional<Integer> color,
      EffectStep.At at,
      EffectStep.Where where,
      Vector3fc offset,
      Optional<Vector3fc> velocity,
      float spread
   ) implements EffectStep {
      static final MapCodec<EffectStep.Particles> MAP_CODEC = RecordCodecBuilder.<EffectStep.Particles>mapCodec(
         instance -> instance.group(
               EffectStep.typeField("particles"),
               Identifier.CODEC.fieldOf("style").forGetter(EffectStep.Particles::style),
               StrictCodecs.optional(Codec.intRange(1, 64), "count", 8).forGetter(EffectStep.Particles::count),
               StrictCodecs.optional(Visual.COLOR, "color").forGetter(EffectStep.Particles::color),
               StrictCodecs.optional(EffectStep.At.CODEC, "at", EffectStep.At.NODE).forGetter(EffectStep.Particles::at),
               StrictCodecs.optional(EffectStep.Where.CODEC, "where", EffectStep.Where.PLACE).forGetter(EffectStep.Particles::where),
               StrictCodecs.optional(StrictCodecs.VEC3, "offset", new Vector3f()).forGetter(p -> new Vector3f(p.offset)),
               StrictCodecs.optional(StrictCodecs.VEC3, "velocity").forGetter(p -> p.velocity.map(Vector3f::new)),
               StrictCodecs.optional(Codec.floatRange(0.0F, 32.0F), "spread", 0.4F).forGetter(EffectStep.Particles::spread)
            )
            .apply(
               instance,
               (type, style, count, color, at, where, offset, velocity, spread) -> new EffectStep.Particles(
                  style, count, color, at, where, offset, velocity.map(v -> (Vector3fc)v), spread
               )
            )
      );

      @SuppressWarnings("unused")
      public Particles {
         Vector3fc var9 = new Vector3f(offset);
         velocity = velocity.map(Vector3f::new);
      }

      @Override
      public String type() {
         return "particles";
      }
   }

   record Ripple(float strength, EffectStep.At at) implements EffectStep {
      static final MapCodec<EffectStep.Ripple> MAP_CODEC = RecordCodecBuilder.<EffectStep.Ripple>mapCodec(
         instance -> instance.group(
               EffectStep.typeField("ripple"),
               StrictCodecs.optional(Codec.floatRange(0.0F, 4.0F), "strength", 0.5F).forGetter(EffectStep.Ripple::strength),
               StrictCodecs.optional(EffectStep.At.CODEC, "at", EffectStep.At.NODE).forGetter(EffectStep.Ripple::at)
            )
            .apply(instance, (type, strength, at) -> new EffectStep.Ripple(strength, at))
      );

      @Override
      public String type() {
         return "ripple";
      }
   }

   record Shake(float pixels, float seconds, EffectStep.At at) implements EffectStep {
      static final MapCodec<EffectStep.Shake> MAP_CODEC = RecordCodecBuilder.<EffectStep.Shake>mapCodec(
         instance -> instance.group(
               EffectStep.typeField("shake"),
               StrictCodecs.optional(Codec.floatRange(0.0F, 4.0F), "pixels", 0.3F).forGetter(EffectStep.Shake::pixels),
               StrictCodecs.optional(Codec.floatRange(0.05F, 5.0F), "seconds", 0.3F).forGetter(EffectStep.Shake::seconds),
               StrictCodecs.optional(EffectStep.At.CODEC, "at", EffectStep.At.NODE).forGetter(EffectStep.Shake::at)
            )
            .apply(instance, (type, pixels, seconds, at) -> new EffectStep.Shake(pixels, seconds, at))
      );

      @Override
      public String type() {
         return "shake";
      }
   }

   record Sound(Identifier sound, float volume, float pitch, float pitchBySpeed, EffectStep.At at) implements EffectStep {
      static final MapCodec<EffectStep.Sound> MAP_CODEC = RecordCodecBuilder.<EffectStep.Sound>mapCodec(
         instance -> instance.group(
               EffectStep.typeField("sound"),
               Identifier.CODEC.fieldOf("id").forGetter(EffectStep.Sound::sound),
               StrictCodecs.optional(Codec.floatRange(0.0F, 4.0F), "volume", 1.0F).forGetter(EffectStep.Sound::volume),
               StrictCodecs.optional(Codec.floatRange(0.1F, 4.0F), "pitch", 1.0F).forGetter(EffectStep.Sound::pitch),
               StrictCodecs.optional(Codec.floatRange(-4.0F, 4.0F), "pitch_by_speed", 0.0F).forGetter(EffectStep.Sound::pitchBySpeed),
               StrictCodecs.optional(EffectStep.At.CODEC, "at", EffectStep.At.NODE).forGetter(EffectStep.Sound::at)
            )
            .apply(instance, (type, sound, volume, pitch, bySpeed, at) -> new EffectStep.Sound(sound, volume, pitch, bySpeed, at))
      );

      @Override
      public String type() {
         return "sound";
      }
   }

   enum Voice implements StringRepresentable {
      AMBIENT,
      HURT;

      public static final Codec<EffectStep.Voice> CODEC = StringRepresentable.fromEnum(EffectStep.Voice::values);

      public String getSerializedName() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }

   enum Where implements StringRepresentable {
      PLACE,
      IN_LIQUID,
      ON_LIQUID,
      LIQUID_EDGE;

      public static final Codec<EffectStep.Where> CODEC = StringRepresentable.fromEnum(EffectStep.Where::values);

      public String getSerializedName() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }
}
