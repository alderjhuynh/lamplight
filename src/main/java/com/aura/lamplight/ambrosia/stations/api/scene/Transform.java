package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record Transform(Vector3fc pos, Vector3fc rotation, Vector3fc scale) {
   public static final Transform IDENTITY = new Transform(new Vector3f(), new Vector3f(), new Vector3f(1.0F));
   private static final Codec<Vector3f> SCALE = Codec.either(Codec.FLOAT, StrictCodecs.VEC3)
      .xmap(
         either -> (Vector3f)either.map(Vector3f::new, vector -> vector),
         vector -> vector.x == vector.y && vector.y == vector.z ? Either.left(vector.x) : Either.right(vector)
      );
   public static final MapCodec<Transform> MAP_CODEC = RecordCodecBuilder.<Transform>mapCodec(
      instance -> instance.group(
            StrictCodecs.optional(StrictCodecs.VEC3, "pos", new Vector3f()).forGetter(t -> new Vector3f(t.pos)),
            StrictCodecs.optional(StrictCodecs.VEC3, "rotation", new Vector3f()).forGetter(t -> new Vector3f(t.rotation)),
            StrictCodecs.optional(SCALE, "scale", new Vector3f(1.0F)).forGetter(t -> new Vector3f(t.scale))
         )
         .apply(instance, Transform::new)
   );

   public Transform(Vector3fc pos, Vector3fc rotation, Vector3fc scale) {
      Vector3fc var4 = new Vector3f(pos);
      Vector3fc var5 = new Vector3f(rotation);
      Vector3fc var6 = new Vector3f(scale);
      this.pos = var4;
      this.rotation = var5;
      this.scale = var6;
   }

   public static Transform at(float x, float y, float z) {
      return new Transform(new Vector3f(x, y, z), new Vector3f(), new Vector3f(1.0F));
   }

   public Transform withPos(Vector3fc newPos) {
      return new Transform(newPos, this.rotation, this.scale);
   }

   public Transform withRotation(float x, float y, float z) {
      return new Transform(this.pos, new Vector3f(x, y, z), this.scale);
   }

   public Transform withScale(float factor) {
      return new Transform(this.pos, this.rotation, new Vector3f(factor));
   }

   public Quaternionf quaternion() {
      return toQuaternion(this.rotation, new Quaternionf());
   }

   public static Quaternionf toQuaternion(Vector3fc degrees, Quaternionf dest) {
      return dest.rotationYXZ((float)Math.toRadians(degrees.y()), (float)Math.toRadians(degrees.x()), (float)Math.toRadians(degrees.z()));
   }
}
