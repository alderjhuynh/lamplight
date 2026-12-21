package com.aura.lamplight.ambrosia.stations.api.client;

import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import com.aura.lamplight.ambrosia.stations.impl.client.mesh.Mesh;
import java.util.Arrays;
import org.jetbrains.annotations.ApiStatus.Internal;

public final class MeshShape {
   private final Mesh mesh;

   private MeshShape(Mesh mesh) {
      this.mesh = mesh;
   }

   public static MeshShape.Builder builder() {
      return new MeshShape.Builder();
   }

   public Box bounds() {
      return this.mesh.bounds();
   }

   @Internal
   public Mesh mesh() {
      return this.mesh;
   }

   public static final class Builder {
      private float[] vertices = new float[2048];
      private int size;

      private Builder() {
      }

      public MeshShape.Builder corner(float x, float y, float z, float u, float v, float normalX, float normalY, float normalZ) {
         if (this.size + 8 > this.vertices.length) {
            this.vertices = Arrays.copyOf(this.vertices, this.vertices.length * 2);
         }

         this.vertices[this.size++] = x;
         this.vertices[this.size++] = y;
         this.vertices[this.size++] = z;
         this.vertices[this.size++] = u;
         this.vertices[this.size++] = v;
         this.vertices[this.size++] = normalX;
         this.vertices[this.size++] = normalY;
         this.vertices[this.size++] = normalZ;
         return this;
      }

      public MeshShape build() {
         if (this.size % 32 != 0) {
            throw new IllegalStateException("A face has four corners");
         } else {
            return new MeshShape(Mesh.of(Arrays.copyOf(this.vertices, this.size)));
         }
      }
   }
}
