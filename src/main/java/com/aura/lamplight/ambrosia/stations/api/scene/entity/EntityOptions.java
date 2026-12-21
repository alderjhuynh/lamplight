package com.aura.lamplight.ambrosia.stations.api.scene.entity;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.StringRepresentable;

public record EntityOptions(EntityOptions.Look look, Optional<String> idle, Map<String, EntityGesture> gestures) {
   public static final EntityOptions DEFAULT = new EntityOptions(EntityOptions.Look.HELD, Optional.empty(), Map.of());
   public static final Codec<EntityOptions> CODEC = StrictCodecs.<EntityOptions>record(
      instance -> instance.group(
            StrictCodecs.optional(EntityOptions.Look.CODEC, "look", DEFAULT.look).forGetter(EntityOptions::look),
            StrictCodecs.optional(Codec.STRING, "idle").forGetter(EntityOptions::idle),
            StrictCodecs.optional(Codec.unboundedMap(Codec.STRING, EntityGesture.CODEC), "gestures", Map.of()).forGetter(EntityOptions::gestures)
         )
         .apply(instance, EntityOptions::new)
   );

   public EntityOptions {
      gestures = Map.copyOf(gestures);
   }

   public Optional<EntityGesture> gesture(String name) {
      EntityGesture own = this.gestures.get(name);
      return own != null ? Optional.of(own) : EntityGesture.preset(name);
   }

   public enum Look implements StringRepresentable {
      HELD,
      PLAYER,
      AHEAD,
      FREE;

      public static final Codec<EntityOptions.Look> CODEC = StringRepresentable.fromEnum(EntityOptions.Look::values);

      public String getSerializedName() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }
}
