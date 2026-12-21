package com.aura.lamplight.ambrosia.stations.impl.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

final class RecordedBuffers implements SceneBuffers {
   private final Map<RenderType, RecordedBuffers.Recorder> recorders = new LinkedHashMap<>();

   @Override
   public VertexConsumer getBuffer(RenderType type) {
      return this.recorders.computeIfAbsent(type, key -> new RecordedBuffers.Recorder());
   }

   void submit(OrderedSubmitNodeCollector collector, RenderType type) {
      RecordedBuffers.Recorder recorder = this.recorders.get(type);
      if (recorder != null && recorder.count > 0) {
         recorder.submit(collector, type);
      }
   }

   void submitAll(OrderedSubmitNodeCollector collector) {
      this.recorders.forEach((type, recorder) -> {
         if (recorder.count > 0) {
            recorder.submit(collector, type);
         }
      });
   }

   void submitInOrder(SubmitNodeCollector collector, int first) {
      int order = first;

      for (Entry<RenderType, RecordedBuffers.Recorder> entry : this.recorders.entrySet()) {
         if (entry.getValue().count > 0) {
            entry.getValue().submit(collector.order(order++), entry.getKey());
         }
      }
   }

   boolean has(RenderType type) {
      RecordedBuffers.Recorder recorder = this.recorders.get(type);
      return recorder != null && recorder.count > 0;
   }

   void clear() {
      this.recorders.values().forEach(recorder -> recorder.count = 0);
   }

   private static final class Recorder implements VertexConsumer {
      private static final int COLOR = 1;
      private static final int UV = 2;
      private static final int UV1 = 4;
      private static final int UV2 = 8;
      private static final int NORMAL = 16;
      private static final int LINE_WIDTH = 32;
      private static final int UV3 = 64;
      private static final int STRIDE = 15;
      private int[] data = new int[3840];
      private int count;
      private int at = -15;

      public VertexConsumer addVertex(float x, float y, float z) {
         if ((this.count + 1) * 15 > this.data.length) {
            this.data = Arrays.copyOf(this.data, this.data.length * 2);
         }

         this.at = this.count++ * 15;
         this.data[this.at] = 0;
         this.data[this.at + 1] = Float.floatToRawIntBits(x);
         this.data[this.at + 2] = Float.floatToRawIntBits(y);
         this.data[this.at + 3] = Float.floatToRawIntBits(z);
         return this;
      }

      public VertexConsumer setColor(int r, int g, int b, int a) {
         return this.setColor((a & 0xFF) << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | b & 0xFF);
      }

      public VertexConsumer setColor(int color) {
         this.data[this.at] = this.data[this.at] | 1;
         this.data[this.at + 4] = color;
         return this;
      }

      public VertexConsumer setUv(float u, float v) {
         this.data[this.at] = this.data[this.at] | 2;
         this.data[this.at + 5] = Float.floatToRawIntBits(u);
         this.data[this.at + 6] = Float.floatToRawIntBits(v);
         return this;
      }

      public VertexConsumer setUv1(int u, int v) {
         this.data[this.at] = this.data[this.at] | 4;
         this.data[this.at + 7] = (v & 65535) << 16 | u & 65535;
         return this;
      }

      public VertexConsumer setUv2(int u, int v) {
         this.data[this.at] = this.data[this.at] | 8;
         this.data[this.at + 8] = (v & 65535) << 16 | u & 65535;
         return this;
      }

      public VertexConsumer setNormal(float x, float y, float z) {
         this.data[this.at] = this.data[this.at] | 16;
         this.data[this.at + 9] = Float.floatToRawIntBits(x);
         this.data[this.at + 10] = Float.floatToRawIntBits(y);
         this.data[this.at + 11] = Float.floatToRawIntBits(z);
         return this;
      }

      public VertexConsumer setLineWidth(float width) {
         this.data[this.at] = this.data[this.at] | 32;
         this.data[this.at + 12] = Float.floatToRawIntBits(width);
         return this;
      }

      void submit(OrderedSubmitNodeCollector collector, RenderType type) {
         int[] vertices = Arrays.copyOf(this.data, this.count * 15);
         int vertexCount = this.count;
         this.count = 0;
         collector.submitCustomGeometry(new PoseStack(), type, (pose, buffer) -> replay(vertices, vertexCount, buffer));
      }

      private static void replay(int[] vertices, int vertexCount, VertexConsumer buffer) {
         for (int i = 0; i < vertexCount; i++) {
            int at = i * 15;
            int flags = vertices[at];
            buffer.addVertex(Float.intBitsToFloat(vertices[at + 1]), Float.intBitsToFloat(vertices[at + 2]), Float.intBitsToFloat(vertices[at + 3]));
            if ((flags & 1) != 0) {
               buffer.setColor(vertices[at + 4]);
            }

            if ((flags & 2) != 0) {
               buffer.setUv(Float.intBitsToFloat(vertices[at + 5]), Float.intBitsToFloat(vertices[at + 6]));
            }

            if ((flags & 4) != 0) {
               buffer.setUv1(vertices[at + 7] & 65535, vertices[at + 7] >>> 16);
            }

            if ((flags & 8) != 0) {
               buffer.setUv2(vertices[at + 8] & 65535, vertices[at + 8] >>> 16);
            }

            if ((flags & 16) != 0) {
               buffer.setNormal(Float.intBitsToFloat(vertices[at + 9]), Float.intBitsToFloat(vertices[at + 10]), Float.intBitsToFloat(vertices[at + 11]));
            }

            if ((flags & 32) != 0) {
               buffer.setLineWidth(Float.intBitsToFloat(vertices[at + 12]));
            }

            if ((flags & 64) != 0) { 
            }
         }
      }
   }
}
