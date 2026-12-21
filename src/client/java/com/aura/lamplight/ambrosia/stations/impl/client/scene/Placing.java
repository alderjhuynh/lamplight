package com.aura.lamplight.ambrosia.stations.impl.client.scene;

import com.aura.lamplight.ambrosia.stations.api.scene.PlaceSurface;
import com.aura.lamplight.ambrosia.stations.api.scene.PlacingOptions;
import com.aura.lamplight.ambrosia.stations.api.state.ItemPose;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntFunction;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class Placing {
   private static final float AIM_MARGIN = 1.5F;
   private static final float CEILING_SKIN = 0.05F;
   private static final float TOP_FACE = 0.02F;
   private static final int PILE_MOST = 32;
   private static final float DETENT_LEVEL = 10.0F;
   private static final Quaternionf[] SQUARE_TURNS = squareTurns();
   public static final float SHOVE_STEP = 0.5F;
   public static final float GRIP_STILL = 3.0F;
   private static final float SPOT_GAP = 0.25F;
   private static final float SPOT_STEP = 0.5F;
   private static final float SPOT_SHRINK = 0.15F;
   private static final int GAP_SAMPLES = 8;

   private Placing() {
   }

   public static Placing.Aim aim(PlacingOptions options, Vector3fc origin, Vector3fc direction) {
      return aim(options, origin, direction, null);
   }

   public static Placing.Aim aim(PlacingOptions options, Vector3fc rayOrigin, Vector3fc rayDirection, SceneInstance scene) {
      Placing.Aim best = null;
      float nearest = Float.MAX_VALUE;

      for (int index = 0; index < options.surfaces().size(); index++) {
         PlaceSurface surface = options.surfaces().get(index);
         if (scene == null || scene.isSurfaceVisible(index)) {
            float[] hit = hit(surface, index, rayOrigin, rayDirection, scene);
            if (hit != null
               && !(hit[0] >= nearest)
               && !(hit[1] < surface.from().x() - 1.5F)
               && !(hit[1] > surface.to().x() + 1.5F)
               && !(hit[2] < surface.from().y() - 1.5F)
               && !(hit[2] > surface.to().y() + 1.5F)) {
               nearest = hit[0];
               best = new Placing.Aim(surface, hit[1], hit[2]);
            }
         }
      }

      return best;
   }

   public static Placing.Aim aimOn(PlacingOptions options, PlaceSurface surface, Vector3fc rayOrigin, Vector3fc rayDirection, SceneInstance scene) {
      float[] hit = hit(surface, options.surfaces().indexOf(surface), rayOrigin, rayDirection, scene);
      return hit == null ? null : new Placing.Aim(surface, hit[1], hit[2]);
   }

   private static float[] hit(PlaceSurface surface, int index, Vector3fc rayOrigin, Vector3fc rayDirection, SceneInstance scene) {
      Matrix4f move = scene != null && index >= 0 ? scene.surfaceMove(index) : null;
      Vector3fc origin = rayOrigin;
      Vector3fc direction = rayDirection;
      if (move != null) {
         Matrix4f back = new Matrix4f(move).invert();
         origin = back.transformPosition(new Vector3f(rayOrigin));
         direction = back.transformDirection(new Vector3f(rayDirection));
      }

      float depth = Math.max(0.01F, surface.to().y() - surface.from().y());
      float slope = surface.aimHeight() / depth;
      float denominator = direction.y() - slope * direction.z();
      if (Math.abs(denominator) < 1.0E-6F) {
         return null;
      }

      float t = (surface.height() + slope * (origin.z() - surface.from().y()) - origin.y()) / denominator;
      return t <= 0.0F ? null : new float[]{t, origin.x() + direction.x() * t, origin.z() + direction.z() * t};
   }

   public static boolean isOnTop(PlacingOptions options, ItemPose below, float hitY) {
      float height = below.lift() * 2.0F;
      PlacingOptions.Handling handling = options.handling();
      return height < handling.stackLow() * options.itemSize() || hitY >= below.top() - 0.02F || hitY >= below.y() + height * handling.stackFrom();
   }

   public static float[] onTopOf(float aimX, float aimZ, float[] box, float halfX, float halfZ, float snap, float edge) {
      return new float[]{onTopAlong(aimX, box[0], box[1], halfX, snap, edge), onTopAlong(aimZ, box[4], box[5], halfZ, snap, edge)};
   }

   private static float onTopAlong(float aim, float low, float high, float half, float snap, float edge) {
      float middle = (low + high) / 2.0F;
      float reach = (high - low) / 2.0F;
      if (Math.abs(aim - middle) <= snap * reach + 1.0E-4F) {
         return middle;
      }

      float in = edge * half;
      return low + in > high - in ? middle : Clamp.clamp(aim, low + in, high - in);
   }

   public static Quaternionf detent(Quaternionfc rotation, float every, float detent) {
      Quaternionf turned = new Quaternionf(rotation);
      Vector3f side = turned.transform(new Vector3f(1.0F, 0.0F, 0.0F));
      if (!(detent <= 0.0F) && !(every <= 0.0F) && !(Math.abs(side.y) > Math.sin(Math.toRadians(10.0)))) {
         double yaw = Math.toDegrees(Math.atan2(-side.z, side.x));
         double nearest = (float)Math.round(yaw / every) * every;
         double off = nearest - yaw;
         return Math.abs(off) > detent ? turned : new Quaternionf().rotateY((float)Math.toRadians(off)).mul(turned).normalize();
      } else {
         return turned;
      }
   }

   private static Quaternionf[] squareTurns() {
      List<Quaternionf> turns = new ArrayList<>();

      for (int x = 0; x < 4; x++) {
         for (int y = 0; y < 4; y++) {
            for (int z = 0; z < 4; z++) {
               Quaternionf turn = new Quaternionf()
                  .rotateX(x * (float) (Math.PI / 2))
                  .rotateY(y * (float) (Math.PI / 2))
                  .rotateZ(z * (float) (Math.PI / 2))
                  .normalize();
               if (turns.stream().noneMatch(seen -> Math.abs(seen.dot(turn)) > 0.999F)) {
                  turns.add(turn);
               }
            }
         }
      }

      return turns.toArray(new Quaternionf[0]);
   }

   public static Quaternionf square(Quaternionfc rotation, float every, float within) {
      Quaternionf turned = new Quaternionf(rotation).normalize();
      if (within <= 0.0F) {
         return turned;
      }

      double step = Math.toRadians(every > 0.0F ? every : 90.0);
      Quaternionf best = null;
      double nearest = Math.toRadians(within);

      for (Quaternionf side : SQUARE_TURNS) {
         Quaternionf rest = new Quaternionf(turned).mul(new Quaternionf(side).conjugate());
         double yaw = 2.0 * Math.atan2(rest.y, rest.w);
         Quaternionf candidate = new Quaternionf().rotationY((float)(Math.round(yaw / step) * step)).mul(side).normalize();
         double angle = 2.0 * Math.acos(Math.min(1.0, Math.abs(candidate.dot(turned))));
         if (angle <= nearest) {
            best = candidate;
            nearest = angle;
         }
      }

      return best != null ? best : turned;
   }

   public static float angleBetween(Quaternionfc a, Quaternionfc b) {
      return (float)Math.toDegrees(2.0 * Math.acos(Math.min(1.0, Math.abs(new Quaternionf(a).normalize().dot(new Quaternionf(b).normalize())))));
   }

   public static float shoveLevel(float level, float ground, float height, float ceiling) {
      if (ground <= level) {
         return ground;
      } else {
         return ground - level <= 0.5F && ground + height <= ceiling ? ground : level;
      }
   }

   public static float gripShare(double travel, float blend) {
      if (travel < 3.0) {
         return 1.0F;
      } else {
         return blend <= 0.0F ? 0.0F : (float)Clamp.clamp(1.0 - (travel - 3.0) / blend, 0.0, 1.0);
      }
   }

   public static int topOfPile(
      int start, int count, IntFunction<ItemPose> poses, IntFunction<float[]> boxes, IntFunction<float[]> aim, float halfX, float halfZ
   ) {
      int at = start;

      for (int depth = 0; depth < 32; depth++) {
         ItemPose base = poses.apply(at);
         if (base == null) {
            break;
         }

         float[] spot = aim == null ? null : aim.apply(at);
         float x = spot == null ? base.x() : spot[0];
         float z = spot == null ? base.z() : spot[1];
         int next = -1;
         float nearest = Float.MAX_VALUE;

         for (int i = 0; i < count; i++) {
            ItemPose rider = i == at ? null : poses.apply(i);
            if (rider != null && rider.on() == at) {
               float[] box = boxes.apply(i);
               if (box != null && !(x + halfX <= box[0]) && !(x - halfX >= box[1]) && !(z + halfZ <= box[4]) && !(z - halfZ >= box[5])) {
                  float distance = (rider.x() - x) * (rider.x() - x) + (rider.z() - z) * (rider.z() - z);
                  if (distance < nearest) {
                     nearest = distance;
                     next = i;
                  }
               }
            }
         }

         if (next < 0) {
            break;
         }

         at = next;
      }

      return at;
   }

   public static PlaceSurface surfaceOf(PlacingOptions options, ItemPose pose) {
      PlaceSurface found = null;

      for (PlaceSurface surface : options.surfaces()) {
         if (surface.holds(pose.x(), pose.y(), pose.z()) && (found == null || surface.height() > found.height())) {
            found = surface;
         }
      }

      return found;
   }

   public static PlaceSurface surfaceOf(PlacingOptions options, ItemPose pose, IntFunction<ItemPose> support) {
      ItemPose at = pose;

      for (int depth = 0; at.on() >= 0 && depth < 32; depth++) {
         ItemPose under = support.apply(at.on());
         if (under == null) {
            break;
         }

         at = under;
      }

      return surfaceOf(options, at);
   }

   public static float stackFloor(PlacingOptions options, float wanted) {
      return Math.max(options.scaleRange()[0], wanted * options.handling().stackShrink());
   }

   public static float fittingScale(PlacingOptions options, Placing.Shape shape, Quaternionfc rotation, float scale, float room) {
      float height = shape.extents(rotation, options.itemSize() * scale).y * 2.0F;
      return height <= room ? scale : scale * room / height;
   }

   public static ItemPose standing(
      PlacingOptions options, Placing.Shape shape, PlaceSurface surface, float x, float y, float z, Quaternionfc rotation, float wantedScale, int on
   ) {
      float room = surface.height() + surface.clearance() - y - 0.05F;
      float scale = fittingScale(options, shape, rotation, wantedScale, room);
      Vector3f extents = shape.extents(rotation, options.itemSize() * scale);
      float keptX = keepWithin(snapped(options, x), surface.from().x(), surface.to().x(), extents.x);
      float keptZ = keepWithin(snapped(options, z), surface.from().y(), surface.to().y(), extents.z);
      return new ItemPose(keptX, y, keptZ, Math.max(extents.y, leastHalf(options, shape)), rotation, scale, on, wantedScale);
   }

   public static float leastHalf(PlacingOptions options, Placing.Shape shape) {
      return shape.isFlat() ? options.physics().map(PlacedPhysics::flatHalf).orElse(0.0F) : 0.0F;
   }

   private static float keepWithin(float value, float low, float high, float half) {
      return low + half > high - half ? (low + high) / 2.0F : Clamp.clamp(value, low + half, high - half);
   }

   private static float snapped(PlacingOptions options, float value) {
      return options.snap() <= 0.0F ? value : Math.round(value / options.snap()) * options.snap();
   }

   public static Quaternionf baseTurn(PlaceSurface surface, Placing.Shape shape) {
      return baseTurn(surface, shape.isFlat());
   }

   public static Quaternionf baseTurn(PlaceSurface surface, boolean flat) {
      return flat && surface.flatLies() ? new Quaternionf().rotateX((float) (Math.PI / 2)) : new Quaternionf();
   }

   public static ItemPose freeSpot(PlacingOptions options, Placing.Shape shape, List<PlaceSurface> surfaces, List<float[]> taken, float least, float cameraX) {
      return freeSpot(options, shape, surfaces, taken, least, cameraX, List.of());
   }

   public static ItemPose freeSpot(
      PlacingOptions options, Placing.Shape shape, List<PlaceSurface> surfaces, List<float[]> taken, float least, float cameraX, List<Placing.PileTop> piles
   ) {
      for (Placing.PileTop pile : piles) {
         PlaceSurface surface = surfaceOf(options, pile.pose());
         Vector3f extents = shape.extents(pile.pose().rotation(), options.itemSize() * pile.pose().scale());
         float height = Math.max(extents.y, least) * 2.0F;
         if (surface != null && pile.pose().top() + height <= surface.height() + surface.clearance() + 0.001F) {
            return new ItemPose(pile.pose().x(), pile.pose().top(), pile.pose().z(), height / 2.0F, pile.pose().rotation(), pile.pose().scale(), pile.slot());
         }
      }

      float smallest = Math.min(1.0F, options.scaleRange()[0]);

      for (float scale = 1.0F; scale >= smallest - 1.0E-4F; scale -= 0.15F) {
         for (PlaceSurface surface : surfaces) {
            Quaternionf upright = baseTurn(surface, shape);
            Vector3f extents = shape.extents(upright, options.itemSize() * scale);
            float halfX = Math.max(extents.x, least) + 0.125F;
            float halfZ = Math.max(extents.z, least) + 0.125F;
            float halfY = Math.max(extents.y, least);
            if (!(halfY * 2.0F > surface.clearance() + 0.001F)) {
               float bottom = surface.height();
               float top = bottom + halfY * 2.0F;
               float lowX = surface.from().x() + halfX;
               float highX = surface.to().x() - halfX;
               if (!(lowX > highX + 0.001F)) {
                  float middle = (lowX + highX) / 2.0F;
                  float farSide = !Float.isNaN(cameraX) && cameraX > middle ? -1.0F : 1.0F;
                  if (surface.fillsFromMiddle()) {
                     ItemPose spot = middleOut(surface, taken, lowX, highX, halfX, halfY, halfZ, farSide, upright, scale);
                     if (spot != null) {
                        return spot;
                     }
                  } else {
                     int steps = (int)Math.floor((highX - lowX) / 2.0F / 0.5F + 0.001F);

                     for (float z = surface.to().y() - halfZ; z >= surface.from().y() + halfZ - 0.001F; z -= 0.5F) {
                        for (int step = 0; step <= steps * 2; step++) {
                           float x = middle + (step % 2 == 1 ? farSide : -farSide) * ((step + 1) / 2) * 0.5F;
                           if (clear(taken, x - halfX, x + halfX, bottom, top, z - halfZ, z + halfZ)) {
                              return new ItemPose(x, bottom, z, halfY, upright, scale, -1);
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      return null;
   }

   private static ItemPose middleOut(
      PlaceSurface surface,
      List<float[]> taken,
      float lowX,
      float highX,
      float halfX,
      float halfY,
      float halfZ,
      float farSide,
      Quaternionf upright,
      float scale
   ) {
      float lowZ = surface.from().y() + halfZ;
      float highZ = surface.to().y() - halfZ;
      if (lowZ > highZ + 0.001F) {
         return null;
      }

      float middleX = (lowX + highX) / 2.0F;
      float middleZ = (lowZ + highZ) / 2.0F;
      List<Float> xs = offsets(middleX, lowX, highX);
      List<Float> zs = offsets(middleZ, lowZ, highZ);
      List<float[]> spots = new ArrayList<>();

      for (float x : xs) {
         for (float z : zs) {
            spots.add(new float[]{x - middleX, z - middleZ});
         }
      }

      spots.sort(
         Comparator.<float[]>comparingDouble(spotx -> Math.round((spotx[0] * spotx[0] + spotx[1] * spotx[1]) * 64.0F))
            .thenComparingDouble(spotx -> Math.abs(spotx[1]))
            .thenComparingDouble(spotx -> -Math.signum(spotx[0]) * farSide)
            .thenComparingDouble(spotx -> -spotx[1])
      );
      float bottom = surface.height();
      float top = bottom + halfY * 2.0F;

      for (float[] spot : spots) {
         float x = middleX + spot[0];
         float z = middleZ + spot[1];
         if (clear(taken, x - halfX, x + halfX, bottom, top, z - halfZ, z + halfZ)) {
            return new ItemPose(x, bottom, z, halfY, upright, scale, -1);
         }
      }

      return null;
   }

   private static List<Float> offsets(float middle, float low, float high) {
      List<Float> values = new ArrayList<>();
      values.add(middle);
      int steps = (int)Math.floor((high - low) / 2.0F / 0.5F + 0.001F);

      for (int i = 1; i <= steps; i++) {
         values.add(middle + i * 0.5F);
         values.add(middle - i * 0.5F);
      }

      if (high - low > 0.001F) {
         values.add(high);
         values.add(low);
      }

      return values;
   }

   private static boolean clear(List<float[]> taken, float minX, float maxX, float minY, float maxY, float minZ, float maxZ) {
      for (float[] box : taken) {
         if (box[1] > minX && box[0] < maxX && box[3] > minY + 0.02F && box[2] < maxY - 0.02F && box[5] > minZ && box[4] < maxZ) {
            return false;
         }
      }

      return true;
   }

   public static float[] boxOf(PlacingOptions options, Placing.Shape shape, ItemPose pose, float least) {
      Vector3f extents = shape.extents(pose.rotation(), options.itemSize() * pose.scale());
      float halfX = Math.max(extents.x, least);
      float halfZ = Math.max(extents.z, least);
      float middle = pose.y() + pose.lift();
      return new float[]{pose.x() - halfX, pose.x() + halfX, middle - extents.y, middle + extents.y, pose.z() - halfZ, pose.z() + halfZ};
   }

   public static Placing.Picked pick(List<Placing.Pickable> items, Vector3fc origin, Vector3fc direction, float before) {
      Vector3f localOrigin = new Vector3f();
      Vector3f localDirection = new Vector3f();
      int best = -1;
      float bestT = before;

      for (int i = 0; i < items.size(); i++) {
         Placing.Pickable item = items.get(i);
         if (item != null) {
            item.toLocal().transformPosition(origin, localOrigin);
            item.toLocal().transformDirection(direction, localDirection);
            float[] span = through(item.half(), localOrigin, localDirection);
            if (span != null && span[0] < bestT) {
               best = i;
               bestT = span[0];
            }
         }
      }

      if (best >= 0) {
         return new Placing.Picked(best, bestT);
      }

      float bestGap = Float.MAX_VALUE;
      Vector3f point = new Vector3f();

      for (int i = 0; i < items.size(); i++) {
         Placing.Pickable item = items.get(i);
         if (item != null) {
            item.toLocal().transformPosition(origin, localOrigin);
            item.toLocal().transformDirection(direction, localDirection);
            float[] span = through(item.padded(), localOrigin, localDirection);
            if (span != null && !(span[0] >= before)) {
               point.set(direction).mul(span[0]).add(origin);
               if (item.toSurface() != null) {
                  item.toSurface().transformPosition(point);
               }

               if (!(point.y < item.floor() - 0.01F)) {
                  float gap = Float.MAX_VALUE;

                  for (int sample = 0; sample <= 8; sample++) {
                     float t = span[0] + (span[1] - span[0]) * sample / 8.0F;
                     point.set(localDirection).mul(t).add(localOrigin);
                     gap = Math.min(gap, outside(item.half(), point));
                  }

                  if (gap < bestGap - 1.0E-5F || gap < bestGap + 1.0E-5F && span[0] < bestT) {
                     best = i;
                     bestGap = gap;
                     bestT = span[0];
                  }
               }
            }
         }
      }

      return best < 0 ? null : new Placing.Picked(best, bestT);
   }

   public static float[] through(Vector3fc half, Vector3fc origin, Vector3fc direction) {
      float tMin = 0.0F;
      float tMax = Float.MAX_VALUE;

      for (int axis = 0; axis < 3; axis++) {
         float o = origin.get(axis);
         float d = direction.get(axis);
         float max = half.get(axis);
         if (Math.abs(d) < 1.0E-7F) {
            if (o < -max || o > max) {
               return null;
            }
         } else {
            float t1 = (-max - o) / d;
            float t2 = (max - o) / d;
            tMin = Math.max(tMin, Math.min(t1, t2));
            tMax = Math.min(tMax, Math.max(t1, t2));
            if (tMin > tMax) {
               return null;
            }
         }
      }

      return new float[]{tMin, tMax};
   }

   private static float outside(Vector3fc half, Vector3fc point) {
      float x = Math.max(0.0F, Math.abs(point.x()) - half.x());
      float y = Math.max(0.0F, Math.abs(point.y()) - half.y());
      float z = Math.max(0.0F, Math.abs(point.z()) - half.z());
      return (float)Math.sqrt(x * x + y * y + z * z);
   }

   static ItemPose fallback(PlacingOptions options, int index, Placing.Shape shape, boolean[] hidden) {
      List<PlaceSurface> open = new ArrayList<>();

      for (int i = 0; i < options.surfaces().size(); i++) {
         if (i >= hidden.length || !hidden[i]) {
            open.add(options.surfaces().get(i));
         }
      }

      if (open.isEmpty()) {
         open = options.surfaces();
      }

      PlaceSurface surface = open.get(index % open.size());
      int place = index / open.size();
      float width = surface.to().x() - surface.from().x();
      int perRow = Math.max(1, (int)(width / options.itemSize()));
      float x = surface.from().x() + (place % perRow + 0.5F) * width / perRow;
      float z = (surface.from().y() + surface.to().y()) / 2.0F;
      return standing(options, shape, surface, x, surface.height(), z, baseTurn(surface, shape), 1.0F, -1);
   }

   public record Aim(PlaceSurface surface, float x, float z) {
   }

   public record Pickable(Matrix4fc toLocal, Vector3fc half, Vector3fc padded, Matrix4fc toSurface, float floor) {
   }

   public record Picked(int index, float distance) {
   }

   public record PileTop(int slot, ItemPose pose) {
   }

   public interface Shape {
      Vector3f extents(Quaternionfc var1, float var2);

      boolean isFlat();
   }
}
