package com.aura.lamplight.ambrosia.stations.api.scene.player;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.util.StringRepresentable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record PlayerGrip(Vector3fc at, Optional<Vector3fc> other, PlayerGrip.When when) {
   public static final PlayerGrip ORIGIN = at(0.0F, 0.0F, 0.0F);
   private static final Codec<PlayerGrip> FULL = StrictCodecs.<PlayerGrip>record(
      instance -> instance.group(
            StrictCodecs.VEC3.fieldOf("at").forGetter(grip -> new Vector3f(grip.at)),
            StrictCodecs.optional(StrictCodecs.VEC3, "other").forGetter(grip -> grip.other.map(Vector3f::new)),
            StrictCodecs.optional(PlayerGrip.When.CODEC, "when", PlayerGrip.When.WORKED).forGetter(PlayerGrip::when)
         )
         .apply(instance, (at, other, when) -> new PlayerGrip(at, other.map(point -> (Vector3fc)point), when))
   );
   public static final Codec<PlayerGrip> CODEC = Codec.either(StrictCodecs.VEC3, FULL)
      .xmap(
         either -> (PlayerGrip)either.map(point -> new PlayerGrip(point, Optional.empty(), PlayerGrip.When.WORKED), grip -> grip),
         grip -> grip.other.isEmpty() && grip.when == PlayerGrip.When.WORKED ? Either.left(new Vector3f(grip.at)) : Either.right(grip)
      );

   @SuppressWarnings("unused")
   public PlayerGrip {
      Vector3fc var4 = new Vector3f(at);
      other = other.map(Vector3f::new);
   }

   public static PlayerGrip at(float x, float y, float z) {
      return new PlayerGrip(new Vector3f(x, y, z), Optional.empty(), PlayerGrip.When.WORKED);
   }

   public PlayerGrip withOther(float x, float y, float z) {
      return new PlayerGrip(this.at, Optional.of(new Vector3f(x, y, z)), this.when);
   }

   public PlayerGrip when(PlayerGrip.When value) {
      return new PlayerGrip(this.at, this.other, value);
   }

   public enum When implements StringRepresentable {
      WORKED,
      SHOWN;

      public static final Codec<PlayerGrip.When> CODEC = StringRepresentable.fromEnum(PlayerGrip.When::values);

      public String getSerializedName() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }
}
