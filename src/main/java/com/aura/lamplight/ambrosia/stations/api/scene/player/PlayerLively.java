package com.aura.lamplight.ambrosia.stations.api.scene.player;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public record PlayerLively(
   float wander,
   float pause,
   float notice,
   float shift,
   float glance,
   float flow,
   Map<String, PlayerGait> gaits,
   String work,
   String near,
   String done,
   String stroll,
   String back,
   String stances
) {
   public static final PlayerLively DEFAULT = new PlayerLively(5.0F, 0.35F, 0.25F, 4.0F, 0.4F, 0.35F, Map.of(), "walk", "shuffle", "skip", "amble", "back", "");
   public static final Codec<PlayerLively> CODEC = StrictCodecs.<PlayerLively>record(
         instance -> instance.group(
               StrictCodecs.optional(Codec.floatRange(0.0F, 16.0F), "wander", DEFAULT.wander).forGetter(PlayerLively::wander),
               StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "pause", DEFAULT.pause).forGetter(PlayerLively::pause),
               StrictCodecs.optional(Codec.floatRange(0.0F, 1.5F), "notice", DEFAULT.notice).forGetter(PlayerLively::notice),
               StrictCodecs.optional(Codec.floatRange(0.0F, 30.0F), "shift", DEFAULT.shift).forGetter(PlayerLively::shift),
               StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "glance", DEFAULT.glance).forGetter(PlayerLively::glance),
               StrictCodecs.optional(Codec.floatRange(0.0F, 1.5F), "flow", DEFAULT.flow).forGetter(PlayerLively::flow),
               StrictCodecs.optional(Codec.unboundedMap(Codec.STRING, PlayerGait.CODEC), "gaits", Map.of()).forGetter(PlayerLively::gaits),
               StrictCodecs.optional(Codec.STRING, "work", DEFAULT.work).forGetter(PlayerLively::work),
               StrictCodecs.optional(Codec.STRING, "near", DEFAULT.near).forGetter(PlayerLively::near),
               StrictCodecs.optional(Codec.STRING, "done", DEFAULT.done).forGetter(PlayerLively::done),
               StrictCodecs.optional(Codec.STRING, "stroll", DEFAULT.stroll).forGetter(PlayerLively::stroll),
               StrictCodecs.optional(Codec.STRING, "back", DEFAULT.back).forGetter(PlayerLively::back),
               StrictCodecs.optional(Codec.STRING, "stances", DEFAULT.stances).forGetter(PlayerLively::stances)
            )
            .apply(instance, PlayerLively::new)
      )
      .comapFlatMap(PlayerLively::validate, lively -> lively);

   public PlayerLively {
      gaits = Map.copyOf(gaits);
   }

   public Optional<PlayerGait> gait(String name) {
      PlayerGait own = this.gaits.get(name);
      return own != null ? Optional.of(own) : Optional.ofNullable(PlayerGait.BUILT_IN.get(name));
   }

   public static List<String> names(String list) {
      List<String> names = new ArrayList<>();

      for (String entry : list.split(",")) {
         int star = entry.indexOf(42);
         String name = (star < 0 ? entry : entry.substring(0, star)).trim();
         if (!name.isEmpty()) {
            names.add(name);
         }
      }

      return names;
   }

   private static DataResult<PlayerLively> validate(PlayerLively lively) {
      for (String list : new String[]{lively.work, lively.near, lively.done, lively.stroll, lively.back}) {
         for (String name : names(list)) {
            if (lively.gait(name).isEmpty()) {
               return DataResult.error(
                  () -> "\"lively\": no gait \"" + name + "\"; there are " + PlayerGait.BUILT_IN.keySet() + " and the scene's own " + lively.gaits.keySet()
               );
            }
         }
      }

      return DataResult.success(lively);
   }
}
