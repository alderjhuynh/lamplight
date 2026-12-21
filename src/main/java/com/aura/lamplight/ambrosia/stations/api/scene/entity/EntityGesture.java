package com.aura.lamplight.ambrosia.stations.api.scene.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record EntityGesture(float seconds, boolean loop, float fade, Map<String, EntityGesture.Track> parts) {
   public static final Codec<EntityGesture> CODEC = StrictCodecs.<EntityGesture>record(
      instance -> instance.group(
            StrictCodecs.optional(Codec.floatRange(0.05F, 60.0F), "seconds", 1.0F).forGetter(EntityGesture::seconds),
            StrictCodecs.optional(Codec.BOOL, "loop", false).forGetter(EntityGesture::loop),
            StrictCodecs.optional(Codec.floatRange(0.0F, 5.0F), "fade", 0.2F).forGetter(EntityGesture::fade),
            StrictCodecs.optional(Codec.unboundedMap(Codec.STRING, EntityGesture.Track.CODEC), "parts", Map.of()).forGetter(EntityGesture::parts)
         )
         .apply(instance, EntityGesture::new)
   );
   public static final Map<String, EntityGesture> PRESETS = presets();

   public EntityGesture {
      parts = Map.copyOf(parts);
   }

   public static Vector3f sample(List<EntityGesture.Key> keys, float time, Vector3f out) {
      if (keys.isEmpty()) {
         return out.zero();
      }

      EntityGesture.Key first = keys.get(0);
      if (time <= first.time()) {
         return out.set(first.value());
      }

      for (int i = 1; i < keys.size(); i++) {
         EntityGesture.Key next = keys.get(i);
         if (time <= next.time()) {
            EntityGesture.Key previous = keys.get(i - 1);
            float span = next.time() - previous.time();
            float t = span <= 0.0F ? 1.0F : (time - previous.time()) / span;
            float eased = t * t * (3.0F - 2.0F * t);
            return out.set(previous.value()).lerp(next.value(), eased);
         }
      }

      return out.set(keys.get(keys.size() - 1).value());
   }

   private static Map<String, EntityGesture> presets() {
      Map<String, EntityGesture> presets = new LinkedHashMap<>();
      EntityGesture.Track wag = new EntityGesture.Track(
         List.of(
            new EntityGesture.Key(0.0F, 0.0F, 0.0F, 0.0F),
            new EntityGesture.Key(0.125F, 0.0F, 32.0F, 0.0F),
            new EntityGesture.Key(0.375F, 0.0F, -32.0F, 0.0F),
            new EntityGesture.Key(0.5F, 0.0F, 0.0F, 0.0F)
         ),
         List.of()
      );
      presets.put("wag", new EntityGesture(0.5F, true, 0.25F, Map.of("tail", wag, "tail1", wag)));
      presets.put(
         "tilt",
         new EntityGesture(
            1.8F,
            false,
            0.2F,
            Map.of(
               "head",
               rotate(
                  new EntityGesture.Key(0.0F, 0.0F, 0.0F, 0.0F),
                  new EntityGesture.Key(0.35F, -6.0F, 0.0F, 24.0F),
                  new EntityGesture.Key(1.3F, -6.0F, 0.0F, 24.0F),
                  new EntityGesture.Key(1.8F, 0.0F, 0.0F, 0.0F)
               )
            )
         )
      );
      presets.put(
         "nod",
         new EntityGesture(
            1.0F,
            false,
            0.1F,
            Map.of(
               "head",
               rotate(
                  new EntityGesture.Key(0.0F, 0.0F, 0.0F, 0.0F),
                  new EntityGesture.Key(0.25F, 16.0F, 0.0F, 0.0F),
                  new EntityGesture.Key(0.5F, 0.0F, 0.0F, 0.0F),
                  new EntityGesture.Key(0.75F, 16.0F, 0.0F, 0.0F),
                  new EntityGesture.Key(1.0F, 0.0F, 0.0F, 0.0F)
               )
            )
         )
      );
      presets.put(
         "shake_head",
         new EntityGesture(
            0.9F,
            false,
            0.1F,
            Map.of(
               "head",
               rotate(
                  new EntityGesture.Key(0.0F, 0.0F, 0.0F, 0.0F),
                  new EntityGesture.Key(0.15F, 0.0F, 22.0F, 0.0F),
                  new EntityGesture.Key(0.35F, 0.0F, -22.0F, 0.0F),
                  new EntityGesture.Key(0.55F, 0.0F, 16.0F, 0.0F),
                  new EntityGesture.Key(0.75F, 0.0F, -10.0F, 0.0F),
                  new EntityGesture.Key(0.9F, 0.0F, 0.0F, 0.0F)
               )
            )
         )
      );
      presets.put(
         "nuzzle",
         new EntityGesture(
            1.6F,
            false,
            0.2F,
            Map.of(
               "head",
               new EntityGesture.Track(
                  List.of(
                     new EntityGesture.Key(0.0F, 0.0F, 0.0F, 0.0F),
                     new EntityGesture.Key(0.35F, -18.0F, 0.0F, 14.0F),
                     new EntityGesture.Key(0.7F, -14.0F, 6.0F, -12.0F),
                     new EntityGesture.Key(1.05F, -18.0F, -4.0F, 14.0F),
                     new EntityGesture.Key(1.6F, 0.0F, 0.0F, 0.0F)
                  ),
                  List.of(
                     new EntityGesture.Key(0.0F, 0.0F, 0.0F, 0.0F),
                     new EntityGesture.Key(0.35F, 0.0F, 0.5F, -1.0F),
                     new EntityGesture.Key(1.05F, 0.0F, 0.5F, -1.0F),
                     new EntityGesture.Key(1.6F, 0.0F, 0.0F, 0.0F)
                  )
               )
            )
         )
      );
      presets.put(
         "chew",
         new EntityGesture(
            1.2F,
            false,
            0.1F,
            Map.of(
               "head",
               rotate(
                  new EntityGesture.Key(0.0F, 0.0F, 0.0F, 0.0F),
                  new EntityGesture.Key(0.15F, 7.0F, 0.0F, 0.0F),
                  new EntityGesture.Key(0.3F, 0.0F, 0.0F, 0.0F),
                  new EntityGesture.Key(0.45F, 7.0F, 0.0F, 0.0F),
                  new EntityGesture.Key(0.6F, 0.0F, 0.0F, 0.0F),
                  new EntityGesture.Key(0.75F, 7.0F, 0.0F, 0.0F),
                  new EntityGesture.Key(0.9F, 0.0F, 0.0F, 0.0F),
                  new EntityGesture.Key(1.05F, 5.0F, 0.0F, 0.0F),
                  new EntityGesture.Key(1.2F, 0.0F, 0.0F, 0.0F)
               )
            )
         )
      );
      presets.put(
         "paw",
         new EntityGesture(
            1.6F,
            false,
            0.2F,
            Map.of(
               "right_front_leg",
               rotate(
                  new EntityGesture.Key(0.0F, 0.0F, 0.0F, 0.0F),
                  new EntityGesture.Key(0.35F, -72.0F, 0.0F, -8.0F),
                  new EntityGesture.Key(1.2F, -72.0F, 0.0F, -8.0F),
                  new EntityGesture.Key(1.6F, 0.0F, 0.0F, 0.0F)
               ),
               "head",
               rotate(
                  new EntityGesture.Key(0.0F, 0.0F, 0.0F, 0.0F),
                  new EntityGesture.Key(0.4F, -10.0F, 0.0F, -8.0F),
                  new EntityGesture.Key(1.2F, -10.0F, 0.0F, -8.0F),
                  new EntityGesture.Key(1.6F, 0.0F, 0.0F, 0.0F)
               )
            )
         )
      );
      presets.put(
         "rub",
         new EntityGesture(
            1.8F,
            false,
            0.25F,
            Map.of(
               "body",
               rotate(
                  new EntityGesture.Key(0.0F, 0.0F, 0.0F, 0.0F),
                  new EntityGesture.Key(0.45F, 0.0F, 0.0F, 9.0F),
                  new EntityGesture.Key(0.9F, 0.0F, 0.0F, -3.0F),
                  new EntityGesture.Key(1.35F, 0.0F, 0.0F, 9.0F),
                  new EntityGesture.Key(1.8F, 0.0F, 0.0F, 0.0F)
               ),
               "head",
               rotate(
                  new EntityGesture.Key(0.0F, 0.0F, 0.0F, 0.0F),
                  new EntityGesture.Key(0.45F, -6.0F, 28.0F, 12.0F),
                  new EntityGesture.Key(0.9F, -6.0F, 10.0F, 4.0F),
                  new EntityGesture.Key(1.35F, -6.0F, 28.0F, 12.0F),
                  new EntityGesture.Key(1.8F, 0.0F, 0.0F, 0.0F)
               ),
               "tail1",
               rotate(
                  new EntityGesture.Key(0.0F, 0.0F, 0.0F, 0.0F),
                  new EntityGesture.Key(0.6F, -20.0F, 10.0F, 0.0F),
                  new EntityGesture.Key(1.2F, -20.0F, -10.0F, 0.0F),
                  new EntityGesture.Key(1.8F, 0.0F, 0.0F, 0.0F)
               )
            )
         )
      );
      presets.put(
         "perk",
         new EntityGesture(
            1.4F,
            false,
            0.15F,
            Map.of(
               "head",
               new EntityGesture.Track(
                  List.of(
                     new EntityGesture.Key(0.0F, 0.0F, 0.0F, 0.0F),
                     new EntityGesture.Key(0.2F, -16.0F, 0.0F, 0.0F),
                     new EntityGesture.Key(1.0F, -16.0F, 0.0F, 0.0F),
                     new EntityGesture.Key(1.4F, 0.0F, 0.0F, 0.0F)
                  ),
                  List.of(
                     new EntityGesture.Key(0.0F, 0.0F, 0.0F, 0.0F),
                     new EntityGesture.Key(0.2F, 0.0F, 0.5F, 0.0F),
                     new EntityGesture.Key(1.0F, 0.0F, 0.5F, 0.0F),
                     new EntityGesture.Key(1.4F, 0.0F, 0.0F, 0.0F)
                  )
               )
            )
         )
      );
      return Map.copyOf(presets);
   }

   private static EntityGesture.Track rotate(EntityGesture.Key... keys) {
      return new EntityGesture.Track(List.of(keys), List.of());
   }

   public static Optional<EntityGesture> preset(String name) {
      return Optional.ofNullable(PRESETS.get(name));
   }

   public record Key(float time, Vector3fc value) {
      public static final Codec<EntityGesture.Key> CODEC = Codec.FLOAT
         .listOf()
         .comapFlatMap(
            list -> list.size() == 4
               ? DataResult.success(new EntityGesture.Key((Float)list.get(0), new Vector3f((Float)list.get(1), (Float)list.get(2), (Float)list.get(3))))
               : DataResult.error(() -> "A key is [time, x, y, z], got " + list.size() + " numbers"),
            key -> List.of(key.time, key.value.x(), key.value.y(), key.value.z())
         );

      public Key(float time, Vector3fc value) {
         Vector3fc var3 = new Vector3f(value);
         this.time = time;
         this.value = var3;
      }

      public Key(float time, float x, float y, float z) {
         this(time, new Vector3f(x, y, z));
      }
   }

   public record Track(List<EntityGesture.Key> rotate, List<EntityGesture.Key> move) {
      public static final Codec<EntityGesture.Track> CODEC = StrictCodecs.<EntityGesture.Track>record(
         instance -> instance.group(
               StrictCodecs.optional(EntityGesture.Key.CODEC.listOf(), "rotate", List.of()).forGetter(EntityGesture.Track::rotate),
               StrictCodecs.optional(EntityGesture.Key.CODEC.listOf(), "move", List.of()).forGetter(EntityGesture.Track::move)
            )
            .apply(instance, EntityGesture.Track::new)
      );

      public Track {
         rotate = sorted(rotate);
         move = sorted(move);
      }

      private static List<EntityGesture.Key> sorted(List<EntityGesture.Key> keys) {
         return keys.stream().sorted(Comparator.comparingDouble(EntityGesture.Key::time)).toList();
      }
   }
}
