package com.aura.lamplight.ambrosia.stations.impl.client.hud;

import com.aura.lamplight.ambrosia.stations.api.scene.HudOptions;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix3x2fc;
import org.joml.Vector2f;

public final class HudSlide {
   public static final String CHAT = "chat";
   public static final String HOTBAR = "hotbar";
   private static final float WHOLE_SCREEN = 0.6F;
   private static final float PAST = 4.0F;
   private static float amount;
   private static float target;
   private static float seconds = HudOptions.DEFAULT.seconds();
   private static long lastNanos = Util.getNanos();
   private static final Map<String, float[]> BOXES = new HashMap<>();
   private static final Map<String, HudSlide.Edge> EDGES = new HashMap<>();
   private static String current;
   private static int depth;
   private static boolean moved;
   private static float shiftX;
   private static float shiftY;
   private static float minX;
   private static float minY;
   private static float maxX;
   private static float maxY;
   private static boolean measured;
   private static int below;
   private static int partBase;
   private static int owed;
   private static int owedBase;
   private static final Vector2f CORNER = new Vector2f();
   private static boolean hotbarKept;

   private HudSlide() {
   }

   public static void keepHotbar(boolean value) {
      hotbarKept = value;
   }

   public static void out(HudOptions options) {
      if (amount <= 0.0F) {
         EDGES.clear();
      }

      seconds = options.seconds();
      target = 1.0F;
      if (!options.slide()) {
         amount = 1.0F;
      }
   }

   public static void outAtOnce() {
      amount = 1.0F;
      target = 1.0F;
   }

   public static void in(HudOptions options) {
      seconds = options.seconds();
      target = 0.0F;
      if (!options.slide()) {
         amount = 0.0F;
      }
   }

   public static void reset() {
      hotbarKept = false;
      amount = 0.0F;
      target = 0.0F;
      EDGES.clear();
   }

   public static void frame() {
      long now = Util.getNanos();
      float dt = Math.min((float)(now - lastNanos) / 1.0E9F, 0.1F);
      lastNanos = now;
      float step = dt / Math.max(seconds, 0.01F);
      amount = amount < target ? Math.min(target, amount + step) : Math.max(target, amount - step);
   }

   public static boolean gone() {
      return amount >= 1.0F && target >= 1.0F;
   }

   public static boolean moving() {
      return amount > 0.0F || target > 0.0F;
   }

   public static void begin(String key, GuiGraphicsExtractor graphics) {
      if (depth++ <= 0) {
         current = key;
         measured = false;
         minX = Float.POSITIVE_INFINITY;
         minY = Float.POSITIVE_INFINITY;
         maxX = Float.NEGATIVE_INFINITY;
         maxY = Float.NEGATIVE_INFINITY;
         moved = moving();
         if (!moved) {
            shiftX = 0.0F;
            shiftY = 0.0F;
         } else {
            offset(key, graphics.guiWidth(), graphics.guiHeight());
            below = HudSlide.StackDepth.of(graphics.pose());
            graphics.pose().pushMatrix();
            graphics.pose().translate(shiftX, shiftY);
         }
      }
   }

   public static void end(GuiGraphicsExtractor graphics) {
      if (depth != 0 && --depth <= 0) {
         if (moved) {
            unwind(graphics.pose());
         }

         if (measured) {
            BOXES.put(current, new float[]{minX, minY, maxX, maxY});
         }

         current = null;
      }
   }

   public static void frameStart() {
      owed = 0;
   }

   public static void partListeners(GuiGraphicsExtractor graphics) {
      settle(graphics);
      partBase = HudSlide.StackDepth.of(graphics.pose());
   }

   public static void hidden(GuiGraphicsExtractor graphics) {
      int left = HudSlide.StackDepth.of(graphics.pose()) - partBase;
      if (left > 0) {
         if (owed == 0) {
            owedBase = partBase;
         }

         owed += left;
      }
   }

   public static void settle(GuiGraphicsExtractor graphics) {
      if (owed != 0) {
         Matrix3x2fStack pose = graphics.pose();

         for (int extra = HudSlide.StackDepth.of(pose) - owedBase; extra > 0 && owed > 0; extra--) {
            pose.popMatrix();
            owed--;
         }

         owed = 0;
      }
   }

   private static void unwind(Matrix3x2fStack pose) {
      int above = HudSlide.StackDepth.of(pose) - below - 1;
      if (above >= 0) {
         Matrix3x2f[] left = new Matrix3x2f[above];

         for (int i = above - 1; i >= 0; i--) {
            left[i] = new Matrix3x2f(pose);
            pose.popMatrix();
         }

         pose.popMatrix();
         if (above != 0) {
            Matrix3x2f undo = null;
            if (pose.determinant() != 0.0F) {
               undo = new Matrix3x2f(pose).translate(-shiftX, -shiftY).mul(new Matrix3x2f(pose).invert());
            }

            for (Matrix3x2f level : left) {
               pose.pushMatrix();
               pose.set(undo != null ? level.mulLocal(undo) : level);
            }
         }
      }
   }

   public static boolean coversScreen(String key, int width, int height) {
      float[] box = BOXES.get(key);
      return box != null && wholeScreen(box, width, height);
   }

   private static boolean wholeScreen(float[] box, int width, int height) {
      return box[2] - box[0] > width * 0.6F && box[3] - box[1] > height * 0.6F;
   }

   public static void include(Matrix3x2fc pose, float x0, float y0, float x1, float y1) {
      if (current != null) {
         corner(pose, x0, y0);
         corner(pose, x1, y0);
         corner(pose, x0, y1);
         corner(pose, x1, y1);
         measured = true;
      }
   }

   private static void corner(Matrix3x2fc pose, float x, float y) {
      pose.transformPosition(CORNER.set(x, y));
      float atX = CORNER.x - shiftX;
      float atY = CORNER.y - shiftY;
      minX = Math.min(minX, atX);
      minY = Math.min(minY, atY);
      maxX = Math.max(maxX, atX);
      maxY = Math.max(maxY, atY);
   }

   private static void offset(String key, int width, int height) {
      shiftX = 0.0F;
      shiftY = 0.0F;
      if (hotbarKept && "hotbar".equals(key)) {
         if (target > 0.0F) {
            shiftY = height * 2.0F;
         }
      } else {
         float[] box = BOXES.get(key);
         if (box == null) {
            if (amount > 0.5F) {
               shiftY = height * 2.0F;
            }
         } else {
            HudSlide.Edge edge = EDGES.computeIfAbsent(key, k -> nearest(k, box, width, height));
            float eased = amount * amount * (3.0F - 2.0F * amount);
            switch (edge) {
               case LEFT:
                  shiftX = -(box[2] + 4.0F) * eased;
                  break;
               case RIGHT:
                  shiftX = (width - box[0] + 4.0F) * eased;
                  break;
               case UP:
                  shiftY = -(box[3] + 4.0F) * eased;
                  break;
               case DOWN:
                  shiftY = (height - box[1] + 4.0F) * eased;
               case NONE:
            }
         }
      }
   }

   private static HudSlide.Edge nearest(String key, float[] box, int width, int height) {
      if ("chat".equals(key)) {
         return HudSlide.Edge.LEFT;
      }

      if ("hotbar".equals(key)) {
         return HudSlide.Edge.DOWN;
      }

      if (wholeScreen(box, width, height)) {
         return HudSlide.Edge.NONE;
      }

      float left = box[0];
      float right = width - box[2];
      float up = box[1];
      float down = height - box[3];
      float least = Math.min(Math.min(left, right), Math.min(up, down));
      return least == down ? HudSlide.Edge.DOWN : (least == left ? HudSlide.Edge.LEFT : (least == right ? HudSlide.Edge.RIGHT : HudSlide.Edge.UP));
   }

   private enum Edge {
      LEFT,
      RIGHT,
      UP,
      DOWN,
      NONE;
   }

   private static final class StackDepth extends ObjectOutputStream {
      private static HudSlide.StackDepth stream;
      private int depth;

      private StackDepth() throws IOException {
      }

      static int of(Matrix3x2fStack pose) {
         try {
            if (stream == null) {
               stream = new HudSlide.StackDepth();
            }

            stream.depth = 0;
            pose.writeExternal(stream);
            return stream.depth;
         } catch (IOException e) {
            throw new IllegalStateException("Could not read the depth of the HUD's pose stack", e);
         }
      }

      @Override
      public void writeFloat(float value) {
      }

      @Override
      public void writeInt(int value) {
         this.depth = value;
      }

      @Override
      protected void writeObjectOverride(Object object) {
      }
   }
}
