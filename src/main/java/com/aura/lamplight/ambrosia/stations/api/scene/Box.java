package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record Box(Vector3fc from, Vector3fc to) {
   public static final Codec<Box> CODEC = StrictCodecs.<Box>record(
      instance -> instance.group(
            StrictCodecs.VEC3.fieldOf("from").forGetter(b -> new Vector3f(b.from)), StrictCodecs.VEC3.fieldOf("to").forGetter(b -> new Vector3f(b.to))
         )
         .apply(instance, Box::new)
   );

   public Box(Vector3fc from, Vector3fc to) {
      Vector3f min = new Vector3f(from).min(to);
      Vector3f max = new Vector3f(from).max(to);
      Vector3fc var5 = min;
      Vector3fc var6 = max;
      this.from = var5;
      this.to = var6;
   }

   public static Box standing(float width, float height, float depth) {
      return new Box(new Vector3f(-width / 2.0F, 0.0F, -depth / 2.0F), new Vector3f(width / 2.0F, height, depth / 2.0F));
   }

   public Box inflate(float amount) {
      return new Box(new Vector3f(this.from).sub(amount, amount, amount), new Vector3f(this.to).add(amount, amount, amount));
   }

   public float height() {
      return this.to.y() - this.from.y();
   }
}
