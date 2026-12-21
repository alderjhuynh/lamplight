package com.aura.lamplight.ambrosia.stations.api.scene.player;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public record PlayerGait(
   float speed,
   float swing,
   float bounce,
   float dip,
   float arms,
   float lean,
   float sway,
   float toes,
   float hops,
   float head,
   boolean side,
   Optional<String> pose
) {
   public static final PlayerGait WALK = new PlayerGait(1.0F, 26.0F, 0.6F, 0.6F, 0.6F, 3.0F, 3.0F, 0.0F, 0.0F, 2.0F, false, Optional.empty());
   public static final Codec<PlayerGait> CODEC = StrictCodecs.<PlayerGait>record(
      instance -> instance.group(
            StrictCodecs.optional(Codec.floatRange(0.1F, 3.0F), "speed", WALK.speed).forGetter(PlayerGait::speed),
            StrictCodecs.optional(Codec.floatRange(2.0F, 60.0F), "swing", WALK.swing).forGetter(PlayerGait::swing),
            StrictCodecs.optional(Codec.floatRange(0.0F, 4.0F), "bounce", WALK.bounce).forGetter(PlayerGait::bounce),
            StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "dip", WALK.dip).forGetter(PlayerGait::dip),
            StrictCodecs.optional(Codec.floatRange(0.0F, 2.0F), "arms", WALK.arms).forGetter(PlayerGait::arms),
            StrictCodecs.optional(Codec.floatRange(-20.0F, 30.0F), "lean", WALK.lean).forGetter(PlayerGait::lean),
            StrictCodecs.optional(Codec.floatRange(0.0F, 12.0F), "sway", WALK.sway).forGetter(PlayerGait::sway),
            StrictCodecs.optional(Codec.floatRange(0.0F, 3.0F), "toes", WALK.toes).forGetter(PlayerGait::toes),
            StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "hops", WALK.hops).forGetter(PlayerGait::hops),
            StrictCodecs.optional(Codec.floatRange(0.0F, 10.0F), "head", WALK.head).forGetter(PlayerGait::head),
            StrictCodecs.optional(Codec.BOOL, "side", WALK.side).forGetter(PlayerGait::side),
            StrictCodecs.optional(Codec.STRING, "pose").forGetter(PlayerGait::pose)
         )
         .apply(instance, PlayerGait::new)
   );
   public static final Map<String, PlayerGait> BUILT_IN = builtIn();

   private static Map<String, PlayerGait> builtIn() {
      Map<String, PlayerGait> gaits = new LinkedHashMap<>();
      gaits.put("walk", WALK);
      gaits.put("shuffle", new PlayerGait(0.45F, 13.0F, 0.3F, 0.4F, 0.35F, 2.0F, 2.0F, 0.0F, 0.0F, 1.0F, false, Optional.empty()));
      gaits.put("skip", new PlayerGait(1.1F, 30.0F, 1.6F, 0.7F, 1.1F, -3.0F, 5.0F, 0.0F, 0.3F, 3.0F, false, Optional.empty()));
      gaits.put("amble", new PlayerGait(0.55F, 20.0F, 0.5F, 0.5F, 0.0F, -2.0F, 4.0F, 0.0F, 0.0F, 2.5F, false, Optional.of("amble")));
      gaits.put("tiptoe", new PlayerGait(0.45F, 15.0F, 0.35F, 0.3F, 0.15F, 7.0F, 2.0F, 1.0F, 0.0F, 1.5F, false, Optional.of("careful")));
      gaits.put("side", new PlayerGait(0.5F, 14.0F, 0.4F, 0.5F, 0.2F, 1.0F, 3.0F, 0.0F, 0.0F, 1.0F, true, Optional.empty()));
      gaits.put("back", new PlayerGait(0.45F, 13.0F, 0.3F, 0.4F, 0.3F, -1.0F, 2.0F, 0.0F, 0.0F, 1.0F, false, Optional.empty()));
      return Collections.unmodifiableMap(gaits);
   }

   public static PlayerGait builtIn(String name) {
      return BUILT_IN.getOrDefault(name, WALK);
   }
}
