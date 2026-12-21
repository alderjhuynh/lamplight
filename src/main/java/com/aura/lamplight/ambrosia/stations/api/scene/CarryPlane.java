package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.Mth;
import org.joml.Vector2f;
import org.joml.Vector2fc;
import org.joml.Vector3f;

public record CarryPlane(Vector2fc from, Vector2fc to, Optional<Float> height, float blend, boolean closed, List<String> nodes) {
   private static final Codec<Vector2fc> XZ = Codec.FLOAT
      .listOf()
      .comapFlatMap(
         list -> list.size() == 2
            ? DataResult.success(new Vector2f((Float)list.get(0), (Float)list.get(1)))
            : DataResult.error(() -> "Expected [x, z], got " + list),
         vector -> List.of(vector.x(), vector.y())
      );
   public static final Codec<CarryPlane> CODEC = StrictCodecs.<CarryPlane>record(
      instance -> instance.group(
            XZ.fieldOf("from").forGetter(CarryPlane::from),
            XZ.fieldOf("to").forGetter(CarryPlane::to),
            StrictCodecs.optional(Codec.FLOAT, "height").forGetter(CarryPlane::height),
            StrictCodecs.optional(Codec.floatRange(0.0F, 64.0F), "blend", 4.0F).forGetter(CarryPlane::blend),
            StrictCodecs.optional(Codec.BOOL, "closed", false).forGetter(CarryPlane::closed),
            StrictCodecs.optional(NodeDefinition.ID_CODEC.listOf(), "nodes", List.of()).forGetter(CarryPlane::nodes)
         )
         .apply(instance, CarryPlane::new)
   );

   @SuppressWarnings("unused")
   public CarryPlane {
      Vector2f low = new Vector2f(Math.min(from.x(), to.x()), Math.min(from.y(), to.y()));
      Vector2f high = new Vector2f(Math.max(from.x(), to.x()), Math.max(from.y(), to.y()));
      Vector2fc var9 = low;
      Vector2fc var10 = high;
      nodes = List.copyOf(nodes);
   }

   public boolean appliesTo(String node) {
      return this.nodes.isEmpty() || this.nodes.contains(node);
   }

   public float heightAt(float x, float z, float base) {
      if (this.height.isEmpty()) {
         return base;
      }

      float dx = Math.max(0.0F, Math.max(this.from.x() - x, x - this.to.x()));
      float dz = Math.max(0.0F, Math.max(this.from.y() - z, z - this.to.y()));
      float distance = (float)Math.sqrt(dx * dx + dz * dz);
      if (distance >= this.blend) {
         return base;
      }

      float t = this.blend <= 0.0F ? 1.0F : 1.0F - distance / this.blend;
      t = t * t * (3.0F - 2.0F * t);
      return Mth.lerp(t, base, this.height.get());
   }

   public void keepOut(Vector3f point) {
      if (this.closed) {
         float minX = this.from.x() - this.blend;
         float maxX = this.to.x() + this.blend;
         float minZ = this.from.y() - this.blend;
         float maxZ = this.to.y() + this.blend;
         if (!(point.x <= minX) && !(point.x >= maxX) && !(point.z <= minZ) && !(point.z >= maxZ)) {
            float left = point.x - minX;
            float right = maxX - point.x;
            float near = point.z - minZ;
            float far = maxZ - point.z;
            float least = Math.min(Math.min(left, right), Math.min(near, far));
            if (least == left) {
               point.x = minX;
            } else if (least == right) {
               point.x = maxX;
            } else if (least == near) {
               point.z = minZ;
            } else {
               point.z = maxZ;
            }
         }
      }
   }
}
