package com.aura.lamplight.ambrosia.stations.impl.codec;

import com.mojang.datafixers.kinds.App;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mojang.serialization.codecs.RecordCodecBuilder.Instance;
import com.mojang.serialization.codecs.RecordCodecBuilder.Mu;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.util.ExtraCodecs;
import org.joml.Vector3f;

public final class StrictCodecs {
   public static final Codec<Vector3f> VEC3 = ExtraCodecs.VECTOR3F.xmap(Vector3f::new, vector -> vector);
   public static final Codec<float[]> RANGE = Codec.FLOAT
      .listOf()
      .comapFlatMap(
         list -> list.size() == 2
            ? DataResult.success(new float[]{(Float)list.get(0), (Float)list.get(1)})
            : DataResult.error(() -> "Expected [min, max], got " + list),
         range -> List.of(range[0], range[1])
      );

   private StrictCodecs() {
   }

   public static <O> Codec<O> record(Function<Instance<O>, ? extends App<Mu<O>, O>> builder) {
      return closed(RecordCodecBuilder.mapCodec(builder)).codec();
   }

   public static <A> MapCodec<A> closed(final MapCodec<A> codec) {
      return new MapCodec<A>() {
         public <T> Stream<T> keys(DynamicOps<T> ops) {
            return codec.keys(ops);
         }

         public <T> DataResult<A> decode(DynamicOps<T> ops, MapLike<T> input) {
            DataResult<A> result = codec.decode(ops, input);
            List<String> known = codec.keys(ops).map(key -> ops.getStringValue(key).result().orElse("")).toList();
            List<String> unknown = new ArrayList<>();
            input.entries()
               .forEach(
                  entry -> ops.getStringValue(entry.getFirst()).result().filter(key -> !key.startsWith("$") && !known.contains(key)).ifPresent(unknown::add)
               );
            if (unknown.isEmpty()) {
               return result;
            }

            String message = StrictCodecs.describeUnknown(unknown, known);
            return result.flatMap(value -> DataResult.error(() -> message, value));
         }

         public <T> RecordBuilder<T> encode(A input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
            return codec.encode(input, ops, prefix);
         }

         public String toString() {
            return "Closed[" + codec + "]";
         }
      };
   }

   private static String describeUnknown(List<String> unknown, List<String> known) {
      StringBuilder message = new StringBuilder();

      for (String key : unknown) {
         if (!message.isEmpty()) {
            message.append("; ");
         }

         message.append("Unknown field \"").append(key).append('"');
         String closest = null;
         int best = Integer.MAX_VALUE;

         for (String candidate : known) {
            int distance = distance(key, candidate);
            if (distance < best) {
               best = distance;
               closest = candidate;
            }
         }

         if (closest != null && best <= Math.max(2, key.length() / 3)) {
            message.append(" (did you mean \"").append(closest).append("\"?)");
         }
      }

      return message.append(", this object has: ").append(String.join(", ", known)).toString();
   }

   private static int distance(String a, String b) {
      int[] previous = new int[b.length() + 1];
      int[] current = new int[b.length() + 1];
      int j = 0;

      while (j <= b.length()) {
         previous[j] = j++;
      }

      for (int i = 1; i <= a.length(); i++) {
         current[0] = i;

         for (int jx = 1; jx <= b.length(); jx++) {
            int cost = a.charAt(i - 1) == b.charAt(jx - 1) ? 0 : 1;
            current[jx] = Math.min(Math.min(current[jx - 1] + 1, previous[jx] + 1), previous[jx - 1] + cost);
         }

         int[] swap = previous;
         previous = current;
         current = swap;
      }

      return previous[b.length()];
   }

   public static <A> MapCodec<Optional<A>> optional(final Codec<A> codec, final String name) {
      return new MapCodec<Optional<A>>() {
         public <T> Stream<T> keys(DynamicOps<T> ops) {
            return Stream.of((T)ops.createString(name));
         }

         public <T> DataResult<Optional<A>> decode(DynamicOps<T> ops, MapLike<T> input) {
            T value = (T)input.get(name);
            return value == null
               ? DataResult.success(Optional.empty())
               : codec.parse(ops, value).map(Optional::of).mapError(error -> "\"" + name + "\": " + error);
         }

         public <T> RecordBuilder<T> encode(Optional<A> input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
            return input.<RecordBuilder<T>>map(value -> prefix.add(name, codec.encodeStart(ops, value))).orElse(prefix);
         }

         public String toString() {
            return "StrictOptional[" + name + " " + codec + "]";
         }
      };
   }

   public static <A> MapCodec<A> optional(Codec<A> codec, String name, A defaultValue) {
      return optional(codec, name).xmap(value -> value.orElse(defaultValue), value -> value.equals(defaultValue) ? Optional.empty() : Optional.of(value));
   }
}
