package com.aura.lamplight.ambrosia.stations.impl.client.scene;

import com.aura.lamplight.ambrosia.stations.api.scene.PlaceSurface;
import com.aura.lamplight.ambrosia.stations.api.scene.PlacingOptions;
import com.aura.lamplight.ambrosia.stations.api.scene.PlacingPhysics;
import com.aura.lamplight.ambrosia.stations.api.state.ItemPose;
import com.aura.lamplight.ambrosia.stations.api.state.SlotRef;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.action.StationAction;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class PlacedPhysics {
   private static final float STEP = 0.008333334F;
   private static final int MAX_STEPS = 6;
   private static final float DRIVE_TIME = 0.04F;
   private static final float UNDER_SLAB = 0.25F;
   private static final int SUBSTEPS = 4;
   private static final float CONTACT_SLACK = 0.02F;
   private static final float WAKE_DEPTH = 0.02F;
   private static final float KNOCK_DEPTH = 0.05F;
   private static final float KINETIC = 0.8F;
   private static final float BOUNCE_LEAST = 20.0F;
   private static final float AIR = 0.1F;
   private static final float AIR_TURN = 1.5F;
   private static final float ROCK_PULL = 1600.0F;
   private static final float ROCK_DAMPING = 40.0F;
   private static final float SWEEP_STEP = 0.25F;
   private static final int MAX_SWEEP_STEPS = 16;
   private static final float SLEEP_MOTION = 0.004F;
   private static final float SLEEP_TIME = 0.2F;
   private static final float WINDOW_MOVE = 0.01F;
   private static final float WINDOW_TURN = (float)Math.cos(Math.toRadians(0.3) / 2.0);
   private static final float WINDOW_TIME = 0.3F;
   private static final float WEDGED_TIME = 1.0F;
   private static final float TOUCH_TURNED = (float)Math.cos(Math.toRadians(1.0) / 2.0);
   private static final float SLEPT_MOVE = 0.05F;
   private static final float SLEPT_TURN = (float)Math.cos(Math.toRadians(1.0) / 2.0);
   private static final int TOUCHES = 6;
   private static final float GIVE_UP = 5.0F;
   private static final float TOSS_MOST = 24.0F;
   private static final float SPIN_MOST = (float)Math.toRadians(540.0);
   private static final float THINNEST = 0.2F;
   private static final float FLAT_SKIN = 0.02F;
   private static final float STANDS = 10.0F;
   private static final float LIE_BACK = 5.0F;
   private static final float MOVED = 0.005F;
   private static final float FRESH_MOST = 0.3F;
   private static final float QUIET_FROM = 0.01F;
   private static final int PASSES = 2;
   private static final float GROUNDED_SHARE = 0.2F;
   private static final float OVERLAP = 0.05F;
   private static final float WOBBLE = 0.04F;
   private static final float FALLEN = 1.5F;
   private static final long ECHO_MILLIS = 4000L;
   private static final long TAKE_MILLIS = 1500L;
   private static final float CONTACT_MARGIN = 0.05F;
   private final PlacedContacts touch = new PlacedContacts();
   private final PlacedContacts.Manifold manifold = new PlacedContacts.Manifold();
   private final byte[] pairAxis;
   private final byte[] handAxis;
   private final List<PlacedPhysics.Contact> contacts = new ArrayList<>();
   private int used;
   private static final float CLEAR_GRAZE = 0.02F;
   private static final int CLEAR_PASSES = 4;
   private static final float PUSHED_SLACK = 0.02F;
   private static final float PERCH_SHIFT = 0.05F;
   private static final float PILE_TIP = 8.0F;
   private static final int HAND = -2;
   private static final int MAX_IMPACTS = 8;
   private static final float IMPACT_SECONDS = 0.1F;
   private int impactsThisFrame;
   private float clock;
   private final boolean[] fellTold;
   private final Quaternionf handTurn = new Quaternionf();
   private final PlacedPhysics.Host host;
   private final PlacingOptions options;
   private final PlacingPhysics physics;
   private final int slots;
   private final PlacedPhysics.Body[] bodies;
   private final ItemPose[] known;
   private final ItemPose[] committed;
   private final List<List<PlacedPhysics.Echo>> echoes = new ArrayList<>();
   private final boolean[] dirty;
   private final boolean[] forced;
   private int held = -1;
   private boolean heldTurns;
   private ItemPose handPose;
   private ItemPose heldStart;
   private final List<List<PlacedPhysics.Echo>> stale = new ArrayList<>();
   private float accumulator;
   private float running;
   private PlacedPhysics.Body hand;
   private final Vector3f handFrom = new Vector3f();
   private final Vector3f handTo = new Vector3f();
   private boolean handTouched;
   private final Vector3f handStuck = new Vector3f();
   private final Vector3f handStuckUp = new Vector3f();
   private final Vector3f handStuckDown = new Vector3f();
   private final Vector3f heldFrom = new Vector3f();
   private final Vector3f heldTo = new Vector3f();
   private final Quaternionf heldTurnFrom = new Quaternionf();
   private final Quaternionf heldTurnTo = new Quaternionf();
   private float handStepLength;
   private final Vector3f[] tossed;
   private static final float LAND_QUIET = 3.0F;
   private static final float LAND_WAIT = 1.0F;
   private static final float INTERIM = 0.25F;
   private float heldFor;
   private static final float EDGE_IN = 0.01F;
   private static final float EDGE_REACH = 2.0F;
   private static final float LAND_LEVEL = 3.0F;
   private static final float STANDING = 0.7F;
   private static final Set<SoundType> METAL_SOUNDS = Set.of(
      SoundType.METAL,
      SoundType.IRON,
      SoundType.ANVIL,
      SoundType.NETHERITE_BLOCK,
      SoundType.COPPER,
      SoundType.CHAIN,
      SoundType.LANTERN,
      SoundType.LODESTONE
   );
   private static final Set<SoundType> STONE_SOUNDS = Set.of(
      SoundType.STONE,
      SoundType.DEEPSLATE,
      SoundType.DEEPSLATE_BRICKS,
      SoundType.POLISHED_DEEPSLATE,
      SoundType.TUFF,
      SoundType.BASALT,
      SoundType.NETHER_BRICKS,
      SoundType.GLASS,
      SoundType.AMETHYST,
      SoundType.CALCITE,
      SoundType.DRIPSTONE_BLOCK,
      SoundType.NETHERRACK,
      SoundType.GILDED_BLACKSTONE
   );
   private static final Set<SoundType> WOOD_SOUNDS = Set.of(
      SoundType.WOOD,
      SoundType.BAMBOO_WOOD,
      SoundType.CHERRY_WOOD,
      SoundType.NETHER_WOOD,
      SoundType.SCAFFOLDING,
      SoundType.BAMBOO
   );
   private static final Set<SoundType> SOFT_SOUNDS = Set.of(
      SoundType.WOOL,
      SoundType.MOSS,
      SoundType.MOSS_CARPET,
      SoundType.SNOW,
      SoundType.POWDER_SNOW,
      SoundType.AZALEA_LEAVES,
      SoundType.GRASS
   );

   public static float flatHalf(PlacingPhysics physics) {
      return Math.max(physics.flatDepth(), 0.2F) * 0.5F + 0.01F;
   }

   public PlacedPhysics(PlacedPhysics.Host host, PlacingOptions options, PlacingPhysics physics, int slots) {
      this.host = host;
      this.options = options;
      this.physics = physics;
      this.slots = slots;
      this.bodies = new PlacedPhysics.Body[slots];
      this.fellTold = new boolean[slots];
      this.known = new ItemPose[slots];
      this.committed = new ItemPose[slots];
      this.dirty = new boolean[slots];
      this.forced = new boolean[slots];
      this.tossed = new Vector3f[slots];
      this.pairAxis = new byte[slots * slots];
      this.handAxis = new byte[slots];

      for (int i = 0; i < slots; i++) {
         this.echoes.add(new ArrayList<>());
         this.stale.add(new ArrayList<>());
      }
   }

   public void hold(int index) {
      this.hold(index, false);
   }

   public void hold(int index, boolean turning) {
      if (this.held != index) {
         this.held = index;
         this.heldTurns = turning;
         this.handPose = index >= 0 && index < this.known.length ? this.known[index] : null;
         this.heldStart = this.handPose;
         PlacedPhysics.Body body = index >= 0 && index < this.bodies.length ? this.bodies[index] : null;
         if (body != null) {
            body.gripped = true;
            body.perched = false;
            body.fresh = false;
            body.wake();
            this.heldFrom.set(body.center);
            this.heldTo.set(body.center);
            this.heldTurnFrom.set(body.rotation);
            this.heldTurnTo.set(body.rotation);
         }
      }
   }

   public boolean holds(int index) {
      return this.held == index && index >= 0;
   }

   public boolean rides(int index) {
      return index >= 0 && index < this.bodies.length && this.bodies[index] != null && this.bodies[index].perched;
   }

   public float deepestOverlap() {
      float deepest = 0.0F;

      for (int a = 0; a < this.bodies.length; a++) {
         for (int b = a + 1; b < this.bodies.length; b++) {
            if (this.bodies[a] != null && this.bodies[b] != null && this.bodies[a].room == this.bodies[b].room) {
               deepest = Math.max(deepest, penetration(this.bodies[a], this.bodies[b]));
            }
         }
      }

      return deepest;
   }

   private static float penetration(PlacedPhysics.Body a, PlacedPhysics.Body b) {
      Quaternionf frameA = a.frame();
      Quaternionf frameB = b.frame();
      Vector3f[] axesA = new Vector3f[]{
         frameA.transform(new Vector3f(1.0F, 0.0F, 0.0F)), frameA.transform(new Vector3f(0.0F, 1.0F, 0.0F)), frameA.transform(new Vector3f(0.0F, 0.0F, 1.0F))
      };
      Vector3f[] axesB = new Vector3f[]{
         frameB.transform(new Vector3f(1.0F, 0.0F, 0.0F)), frameB.transform(new Vector3f(0.0F, 1.0F, 0.0F)), frameB.transform(new Vector3f(0.0F, 0.0F, 1.0F))
      };
      Vector3f between = new Vector3f(b.center).sub(a.center);
      float least = Float.MAX_VALUE;
      Vector3f axis = new Vector3f();

      for (int test = 0; test < 15; test++) {
         if (test < 3) {
            axis.set(axesA[test]);
         } else if (test < 6) {
            axis.set(axesB[test - 3]);
         } else {
            axesA[(test - 6) / 3].cross(axesB[(test - 6) % 3], axis);
            if (axis.lengthSquared() < 1.0E-6F) {
               continue;
            }

            axis.normalize();
         }

         float reachA = a.half.x * Math.abs(axesA[0].dot(axis)) + a.half.y * Math.abs(axesA[1].dot(axis)) + a.half.z * Math.abs(axesA[2].dot(axis));
         float reachB = b.half.x * Math.abs(axesB[0].dot(axis)) + b.half.y * Math.abs(axesB[1].dot(axis)) + b.half.z * Math.abs(axesB[2].dot(axis));
         float overlap = reachA + reachB - Math.abs(between.dot(axis));
         if (overlap <= 0.0F) {
            return 0.0F;
         }

         least = Math.min(least, overlap);
      }

      return least;
   }

   public int awake() {
      int count = 0;

      for (int i = 0; i < this.bodies.length; i++) {
         if (this.bodies[i] != null && this.bodies[i].awake && i != this.held) {
            count++;
         }
      }

      return count;
   }

   public float outside() {
      float worst = 0.0F;

      for (PlacedPhysics.Body body : this.bodies) {
         if (body != null) {
            PlaceSurface room = body.room;
            float lowX = Math.min(room.from().x(), room.to().x());
            float highX = Math.max(room.from().x(), room.to().x());
            float lowZ = Math.min(room.from().y(), room.to().y());
            float highZ = Math.max(room.from().y(), room.to().y());

            for (Vector3f point : body.points) {
               if (!room.open().contains(PlaceSurface.Side.RIGHT)) {
                  worst = Math.max(worst, lowX - point.x);
               }

               if (!room.open().contains(PlaceSurface.Side.LEFT)) {
                  worst = Math.max(worst, point.x - highX);
               }

               if (!room.open().contains(PlaceSurface.Side.FRONT)) {
                  worst = Math.max(worst, lowZ - point.z);
               }

               if (!room.open().contains(PlaceSurface.Side.BACK)) {
                  worst = Math.max(worst, point.z - highZ);
               }

               worst = Math.max(worst, room.height() - point.y);
               worst = Math.max(worst, point.y - room.height() - room.clearance());
            }
         }
      }

      return worst;
   }

   public boolean isAsleep() {
      for (PlacedPhysics.Body body : this.bodies) {
         if (body != null && body.awake) {
            return false;
         }
      }

      return true;
   }

   public boolean moving(int index) {
      return index >= 0 && index < this.bodies.length && this.bodies[index] != null && this.bodies[index].awake;
   }

   public boolean pileRides() {
      return this.physics.pileRides();
   }

   public void steer(int index, ItemPose pose) {
      if (index == this.held && pose != null) {
         this.handPose = pose;
      }
   }

   public void release(int index) {
      if (this.held == index) {
         this.held = -1;
         this.handPose = null;
         if (this.heldStart != null && index >= 0 && index < this.stale.size()) {
            this.stale.get(index).add(new PlacedPhysics.Echo(this.heldStart, this.host.millis() + 4000L));
         }

         this.heldStart = null;
         PlacedPhysics.Body body = index >= 0 && index < this.bodies.length ? this.bodies[index] : null;
         if (body != null) {
            body.gripped = false;
            body.letGo();
            body.arm(false);
         }

         if (index >= 0 && index < this.forced.length) {
            this.forced[index] = true;
            this.dirty[index] = true;
         }

         if (this.wakesAll()) {
            this.wakeAll();
         }
      }
   }

   public void toss(int index, float speedX, float speedZ) {
      if (index >= 0 && index < this.tossed.length) {
         Vector3f speed = new Vector3f(speedX, 0.0F, speedZ).mul(this.physics.toss());
         if (speed.length() > 24.0F) {
            speed.normalize(24.0F);
         }

         this.tossed[index] = speed;
      }
   }

   public void carry(ItemStack stack, PlacedPhysics.Solid shape, ItemPose pose, PlaceSurface room) {
      if (pose != null && room != null && !stack.isEmpty()) {
         Vector3f center = new Vector3f(pose.x(), pose.y() + pose.lift(), pose.z());
         if (this.hand == null || this.hand.stack != stack || this.hand.room != room || Math.abs(this.hand.scale - pose.scale()) > 1.0E-4F) {
            this.hand = new PlacedPhysics.Body(-1, stack, shape, pose, room);
            this.hand.awake = true;
            this.handTurn.set(this.hand.rotation);
            this.hand.fresh = false;
            this.handFrom.set(center);
         }

         this.handTo.set(center);
         this.handTurn.set(pose.rotation()).normalize();
      } else {
         this.hand = null;
      }
   }

   public PlacedPhysics.Ground groundUnder(PlaceSurface room, float minX, float maxX, float minZ, float maxZ) {
      float top = room.height();
      int index = -1;

      for (int i = 0; i < this.bodies.length; i++) {
         PlacedPhysics.Body body = this.bodies[i];
         if (body != null && body.room == room && i != this.held && (this.held < 0 || !this.under(this.held, i))) {
            float lowX = Float.MAX_VALUE;
            float highX = -Float.MAX_VALUE;
            float lowZ = Float.MAX_VALUE;
            float highZ = -Float.MAX_VALUE;
            float high = -Float.MAX_VALUE;

            for (Vector3f point : body.points) {
               lowX = Math.min(lowX, point.x);
               highX = Math.max(highX, point.x);
               lowZ = Math.min(lowZ, point.z);
               highZ = Math.max(highZ, point.z);
               high = Math.max(high, point.y);
            }

            if (highX > minX && lowX < maxX && highZ > minZ && lowZ < maxZ && high > top) {
               top = high;
               index = i;
            }
         }
      }

      return new PlacedPhysics.Ground(top, index);
   }

   public Vector3f clearSpot(PlaceSurface room, Vector3fc at, float halfX, float halfZ, float bottom, float top) {
      List<float[]> boxes = new ArrayList<>();

      for (int i = 0; i < this.bodies.length; i++) {
         PlacedPhysics.Body body = this.bodies[i];
         if (body != null && body.room == room && i != this.held) {
            float[] box = new float[]{Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE};

            for (Vector3f point : body.points) {
               box[0] = Math.min(box[0], point.x);
               box[1] = Math.max(box[1], point.x);
               box[2] = Math.min(box[2], point.z);
               box[3] = Math.max(box[3], point.z);
               box[4] = Math.min(box[4], point.y);
               box[5] = Math.max(box[5], point.y);
            }

            if (box[5] > bottom + 0.02F && box[4] < top - 0.02F) {
               boxes.add(box);
            }
         }
      }

      Vector3f spot = new Vector3f(at.x(), 0.0F, at.z());
      keepInRoom(room, spot, halfX, halfZ);
      if (boxes.isEmpty()) {
         return spot;
      }

      Vector3f best = new Vector3f(spot);
      float bestOverlap = overlap(boxes, spot, halfX, halfZ);

      for (int pass = 0; pass < 4 && bestOverlap > 0.0F; pass++) {
         for (float[] box : boxes) {
            float intoX = Math.min(spot.x + halfX - box[0], box[1] - (spot.x - halfX));
            float intoZ = Math.min(spot.z + halfZ - box[2], box[3] - (spot.z - halfZ));
            if (!(intoX <= 0.0F) && !(intoZ <= 0.0F)) {
               if (intoX <= intoZ) {
                  spot.x = spot.x < (box[0] + box[1]) / 2.0F ? box[0] - halfX : box[1] + halfX;
               } else if (room.aimHeight() > 0.0F) {
                  spot.z = box[2] - halfZ >= room.from().y() + halfZ - 0.02F ? box[2] - halfZ : box[3] + halfZ;
               } else {
                  spot.z = spot.z < (box[2] + box[3]) / 2.0F ? box[2] - halfZ : box[3] + halfZ;
               }
            }
         }

         keepInRoom(room, spot, halfX, halfZ);
         float left = overlap(boxes, spot, halfX, halfZ);
         if (left < bestOverlap) {
            bestOverlap = left;
            best.set(spot);
         }
      }

      if (bestOverlap <= 0.0F) {
         this.flush(room, boxes, best, halfX, halfZ);
      }

      return best;
   }

   private void flush(PlaceSurface room, List<float[]> boxes, Vector3f spot, float halfX, float halfZ) {
      float most = this.physics.flush();
      if (!(most <= 0.0F)) {
         for (int axis = 0; axis < 2; axis++) {
            boolean alongX = axis == 0;
            float at = alongX ? spot.x : spot.z;
            float half = alongX ? halfX : halfZ;
            float across = alongX ? spot.z : spot.x;
            float acrossHalf = alongX ? halfZ : halfX;
            float low = alongX
               ? (room.open().contains(PlaceSurface.Side.RIGHT) ? -Float.MAX_VALUE : room.from().x())
               : (room.open().contains(PlaceSurface.Side.FRONT) ? -Float.MAX_VALUE : room.from().y());
            float high = alongX
               ? (room.open().contains(PlaceSurface.Side.LEFT) ? Float.MAX_VALUE : room.to().x())
               : (room.open().contains(PlaceSurface.Side.BACK) ? Float.MAX_VALUE : room.to().y());

            for (float[] box : boxes) {
               float boxLow = alongX ? box[0] : box[2];
               float boxHigh = alongX ? box[1] : box[3];
               float acrossLow = alongX ? box[2] : box[0];
               float acrossHigh = alongX ? box[3] : box[1];
               if (!(acrossHigh <= across - acrossHalf + 0.02F) && !(acrossLow >= across + acrossHalf - 0.02F)) {
                  if (boxHigh <= at - half + 0.02F) {
                     low = Math.max(low, boxHigh);
                  } else if (boxLow >= at + half - 0.02F) {
                     high = Math.min(high, boxLow);
                  }
               }
            }

            float gapLow = at - half - low;
            float gapHigh = high - (at + half);
            float move = 0.0F;
            if (!(gapLow > 0.0F) || !(gapLow <= most) || !(gapLow <= gapHigh) && !(gapHigh <= 0.0F)) {
               if (gapHigh > 0.0F && gapHigh <= most) {
                  move = gapHigh;
               }
            } else {
               move = -gapLow;
            }

            if (move != 0.0F) {
               if (alongX) {
                  spot.x += move;
               } else {
                  spot.z += move;
               }

               if (overlap(boxes, spot, halfX, halfZ) > 0.0F) {
                  if (alongX) {
                     spot.x -= move;
                  } else {
                     spot.z -= move;
                  }
               }
            }
         }
      }
   }

   private static void keepInRoom(PlaceSurface room, Vector3f spot, float halfX, float halfZ) {
      float lowX = room.from().x() + halfX;
      float highX = room.to().x() - halfX;
      float lowZ = room.from().y() + halfZ;
      float highZ = room.to().y() - halfZ;
      spot.x = lowX > highX ? (room.from().x() + room.to().x()) / 2.0F : Clamp.clamp(spot.x, lowX, highX);
      spot.z = lowZ > highZ ? (room.from().y() + room.to().y()) / 2.0F : Clamp.clamp(spot.z, lowZ, highZ);
   }

   private static float overlap(List<float[]> boxes, Vector3f spot, float halfX, float halfZ) {
      float area = 0.0F;

      for (float[] box : boxes) {
         float x = Math.min(spot.x + halfX, box[1]) - Math.max(spot.x - halfX, box[0]);
         float z = Math.min(spot.z + halfZ, box[3]) - Math.max(spot.z - halfZ, box[2]);
         if (x > 0.02F && z > 0.02F) {
            area += x * z;
         }
      }

      return area;
   }

   public Vector3f handStuck() {
      return this.handStuck;
   }

   public void expect(int index, ItemPose pose) {
      if (index >= 0 && index < this.echoes.size() && pose != null) {
         this.echoes.get(index).add(new PlacedPhysics.Echo(pose, this.host.millis() + 4000L));
      }
   }

   public void update(float dt) {
      this.impactsThisFrame = 0;
      this.clock += dt;
      boolean local = this.host.focused();
      boolean changed = this.sync(local);
      if (!local) {
         this.hand = null;
         this.accumulator = 0.0F;

         for (PlacedPhysics.Body body : this.bodies) {
            if (body != null && body.awake) {
               body.sleep();
            }
         }

         this.sendRested();
      } else {
         if (changed) {
            this.running = 0.0F;
         }

         if (!this.anyAwake() && this.held < 0 && this.hand == null) {
            this.accumulator = 0.0F;
            this.sendRested();
         } else {
            this.running += dt;
            this.accumulator = Math.min(this.accumulator + dt, 0.050000004F);
            int steps = (int)(this.accumulator / 0.008333334F);
            int sweep = 0;
            if (steps > 0 && this.hand != null) {
               float way = this.hand != null ? this.handFrom.distance(this.handTo) : 0.0F;
               sweep = Math.min(16, (int)Math.ceil(way / 0.25F)) - steps;
            }

            this.handTouched = false;
            if (steps > 0) {
               this.handStuckUp.zero();
               this.handStuckDown.zero();
            }

            int total = steps + Math.max(0, sweep);

            for (int done = 1; done <= total; done++) {
               if (done <= steps) {
                  this.accumulator -= 0.008333334F;
               }

               this.handStepLength = 0.0F;
               if (this.hand != null) {
                  Vector3f to = new Vector3f(this.handFrom).lerp(this.handTo, (float)done / total);
                  this.handStepLength = to.distance(this.hand.center);
                  this.hand.aim(to, this.handTurn);
               }

               PlacedPhysics.Body grabbed = this.held >= 0 ? this.bodies[this.held] : null;
               if (grabbed != null) {
                  float k = (float)done / total;
                  Vector3f at = new Vector3f(this.heldFrom).lerp(this.heldTo, k);
                  Quaternionf turned = this.heldTurns
                     ? new Quaternionf(this.heldTurnFrom).slerp(this.heldTurnTo, k).normalize()
                     : new Quaternionf(grabbed.rotation);
                  grabbed.aim(at, turned);
               }

               this.step();

               for (PlacedPhysics.Body body : this.bodies) {
                  if (body != null && body.handPushed) {
                     body.handPushed = false;
                     body.limitSpeed(this.handStepLength + 0.02F);
                  }
               }
            }

            if (steps > 0 && this.held >= 0 && this.bodies[this.held] != null) {
               ItemPose pose = this.bodies[this.held].pose(-1);
               this.known[this.held] = pose;
               this.host.setPose(this.held, pose);
            }

            if (steps > 0) {
               this.handStuck.set(this.handStuckUp).add(this.handStuckDown);
               this.handStuck.y = 0.0F;
               this.handFrom.set(this.handTo);
               this.heldFrom.set(this.heldTo);
               this.heldTurnFrom.set(this.heldTurnTo);
            }

            if (this.handTouched || this.held >= 0) {
               this.running = 0.0F;
            }

            this.sendHeld(dt);
            if (this.running > 5.0F) {
               for (PlacedPhysics.Body body : this.bodies) {
                  if (body != null) {
                     body.sleep();
                  }
               }
            }

            for (int i = 0; i < this.bodies.length; i++) {
               PlacedPhysics.Body body = this.bodies[i];
               if (body != null && i != this.held && body.center.y < body.room.height() - 1.5F) {
                  this.fellOff(i, body);
               } else if (body != null && body.moved && i != this.held) {
                  body.moved = false;
                  ItemPose pose = body.pose(this.supportOf(body));
                  this.known[i] = pose;
                  this.dirty[i] = true;
                  this.host.setPose(i, pose);
               }
            }

            this.sendRested();
         }
      }
   }

   private void sendHeld(float dt) {
      if (this.held >= 0 && this.bodies[this.held] != null) {
         float before = this.heldFor;
         this.heldFor += dt;
         if ((int)(this.heldFor / 0.25F) != (int)(before / 0.25F)) {
            for (int i = 0; i < this.bodies.length; i++) {
               if (this.bodies[i] != null && this.known[i] != null && (i == this.held || this.under(this.held, i) && this.dirty[i])) {
                  ItemPose pose = this.known[i];
                  this.expect(i, pose);
                  this.host.perform(new StationAction.Pose(this.host.slot(i), pose));
               }
            }
         }
      } else {
         this.heldFor = 0.0F;
      }
   }

   private boolean sync(boolean local) {
      boolean changed = false;
      long now = this.host.millis();

      for (int i = 0; i < this.slots; i++) {
         ItemPose pose = this.host.pose(i);
         List<PlacedPhysics.Echo> expected = this.echoes.get(i);
         expected.removeIf(echo -> echo.until() < now);
         List<PlacedPhysics.Echo> old = this.stale.get(i);
         old.removeIf(echo -> echo.until() < now);
         if (pose == null) {
            if (this.bodies[i] != null) {
               this.bodies[i] = null;
               changed = true;
            }

            this.fellTold[i] = false;
            this.known[i] = null;
            this.committed[i] = null;
            this.dirty[i] = false;
            expected.clear();
         } else {
            PlacedPhysics.Body body = this.bodies[i];
            boolean same = this.known[i] != null && close(this.known[i], pose);
            ItemStack stack = this.host.stack(i);
            if (!same || body == null || body.stack != stack) {
               if (i == this.held && body != null) {
                  if (this.handPose != null && !close(this.handPose, pose) && this.known[i] != null) {
                     this.host.setPose(i, this.known[i]);
                  } else {
                     this.heldTo.set(pose.x(), pose.y() + pose.lift(), pose.z());
                     this.heldTurnTo.set(pose.rotation()).normalize();
                     if (this.heldTurns) {
                        body.restAt(this.heldTurnTo);
                     }

                     this.known[i] = pose;
                     body.wake();
                  }
               } else if (same
                  || this.known[i] == null
                  || body == null
                  || i == this.held
                  || !expected.stream().anyMatch(echo -> close(echo.pose(), pose)) && !old.stream().anyMatch(echo -> close(echo.pose(), pose))) {
                  if (!same && this.known[i] != null && body != null && i != this.held && this.committed[i] != null && close(this.committed[i], pose)) {
                     this.host.setPose(i, this.known[i]);
                     this.dirty[i] = true;
                  } else {
                     PlaceSurface room = this.roomOf(pose);
                     PlacedPhysics.Solid solid = this.host.solid(i);
                     if (room != null && solid != null) {
                        boolean arrived = body == null;
                        boolean lowered = body != null
                           && this.known[i] != null
                           && Math.abs(this.known[i].x() - pose.x()) < 0.002F
                           && Math.abs(this.known[i].z() - pose.z()) < 0.002F
                           && pose.y() < this.known[i].y() - 0.01F
                           && Math.abs(new Quaternionf(this.known[i].rotation()).dot(new Quaternionf(pose.rotation()))) > 0.99995F;
                        this.bodies[i] = new PlacedPhysics.Body(i, stack, solid, pose, room);
                        if (lowered) {
                           this.bodies[i].spin.zero();
                        }

                        if (!this.bodies[i].perched && !this.wakesAll()) {
                           this.bodies[i].wake();
                        }

                        this.known[i] = pose;
                        this.committed[i] = pose;
                        if (arrived) {
                           this.expect(i, pose);
                           if (this.tossed[i] != null) {
                              this.bodies[i].push(this.tossed[i]);
                              this.bodies[i].arm(true);
                              this.tossed[i] = null;
                           }
                        }

                        changed = true;
                     } else {
                        this.bodies[i] = null;
                        this.known[i] = pose;
                     }
                  }
               } else {
                  this.host.setPose(i, this.known[i]);
               }
            }
         }
      }

      for (PlacedPhysics.Body body : this.bodies) {
         if (body != null && body.perched && (body.restingOn < 0 || body.restingOn >= this.bodies.length || this.bodies[body.restingOn] == null)) {
            body.perched = false;
            body.wake();
            changed = true;
         }
      }

      if (changed && local && this.wakesAll()) {
         this.wakeAll();
      }

      return changed;
   }

   private void fellOff(int index, PlacedPhysics.Body body) {
      PlaceSurface below = null;

      for (PlaceSurface surface : this.options.surfaces()) {
         if (surface != body.room
            && surface.height() < body.room.height()
            && !this.host.surfaceMoved(this.options.surfaces().indexOf(surface))
            && body.center.x >= surface.from().x()
            && body.center.x <= surface.to().x()
            && body.center.z >= surface.from().y()
            && body.center.z <= surface.to().y()
            && (below == null || surface.height() > below.height())) {
            below = surface;
         }
      }

      if (below != null) {
         body.room = below;
      } else {
         ItemPose start = body.start;
         this.bodies[index] = null;
         this.dirty[index] = false;
         this.forced[index] = false;
         if (start != null) {
            this.host.setPose(index, start);
            this.known[index] = start;
         }

         this.host.hideWhileTaken(index, 1500L);
         if (!this.fellTold[index]) {
            this.fellTold[index] = true;
            this.host.fellOff(index);
         }

         this.host.perform(new StationAction.Click(new StationAction.Target.Station(this.host.slot(index)), 0, StationAction.ClickKind.SPILL));
         if (this.wakesAll()) {
            this.wakeAll();
         }
      }
   }

   private PlaceSurface roomOf(ItemPose pose) {
      PlaceSurface surface = this.host.surfaceOf(pose);
      if (surface != null) {
         return surface;
      }

      for (PlaceSurface candidate : this.options.surfaces()) {
         if (!candidate.open().isEmpty() && !(pose.y() < candidate.height() - 0.01F) && !(pose.y() > candidate.height() + candidate.clearance())) {
            float reach = pose.lift() * 2.0F + 2.0F;
            if (pose.x() >= candidate.from().x() - reach
               && pose.x() <= candidate.to().x() + reach
               && pose.z() >= candidate.from().y() - reach
               && pose.z() <= candidate.to().y() + reach) {
               return candidate;
            }
         }
      }

      return null;
   }

   private boolean wakesAll() {
      return this.physics.wake() == PlacingPhysics.Wake.ALL;
   }

   private void wakeAll() {
      for (PlacedPhysics.Body body : this.bodies) {
         if (body != null && !body.perched) {
            body.wake();
         }
      }
   }

   private boolean anyAwake() {
      for (int i = 0; i < this.bodies.length; i++) {
         if (this.bodies[i] != null && this.bodies[i].awake && i != this.held) {
            return true;
         }
      }

      return false;
   }

   private boolean supportsAtRest(int index) {
      int at = this.bodies[index].restingOn;

      for (int depth = 0; depth < this.bodies.length && at >= 0 && at < this.bodies.length && this.bodies[at] != null; depth++) {
         if (this.bodies[at].awake || at == this.held) {
            return false;
         }

         at = this.bodies[at].restingOn;
      }

      return true;
   }

   private void sendRested() {
      for (int i = 0; i < this.dirty.length; i++) {
         if (this.dirty[i]) {
            this.dirty[i] = false;
            PlacedPhysics.Body body = this.bodies[i];
            if (body != null && i != this.held) {
               if (this.held >= 0 && this.under(this.held, i)) {
                  this.dirty[i] = true;
               } else if (!body.awake && this.supportsAtRest(i)) {
                  ItemPose pose = body.restingPose(this.supportOf(body));
                  boolean force = this.forced[i];
                  this.forced[i] = false;
                  if (!force && this.committed[i] != null && close(this.committed[i], pose, 0.005F) && this.committed[i].on() == pose.on()) {
                     this.known[i] = this.committed[i];
                     this.host.setPose(i, this.committed[i]);
                  } else {
                     this.known[i] = pose;
                     this.committed[i] = pose;
                     this.expect(i, pose);
                     this.host.setPose(i, pose);
                     this.host.perform(new StationAction.Pose(this.host.slot(i), pose));
                     body.start = pose;
                  }
               } else {
                  this.dirty[i] = true;
               }
            }
         }
      }
   }

   private void step() {
      this.wakeTouched();

      for (int i = 0; i < this.bodies.length; i++) {
         PlacedPhysics.Body body = this.bodies[i];
         if (body != null) {
            body.driven = i == this.held;
         }
      }

      for (PlacedPhysics.Body body : this.bodies) {
         if (body != null && body.perched) {
            if (this.physics.pileRides()) {
               if (body.restingOn < 0 || body.restingOn >= this.bodies.length || this.bodies[body.restingOn] == null) {
                  body.perched = false;
                  body.wake();
               }
            } else {
               PlacedPhysics.Body support = body.restingOn >= 0 && body.restingOn < this.bodies.length ? this.bodies[body.restingOn] : null;
               if (support != null && !body.supportSeen) {
                  body.supportSeen = true;
                  body.supportAt.set(support.center);
               }

               if (support == null || body.restingOn == this.held || support.center.distance(body.supportAt) > 0.05F) {
                  body.perched = false;
                  body.wake();
               }
            }
         }
      }

      for (int i = 0; i < this.bodies.length; i++) {
         PlacedPhysics.Body body = this.bodies[i];
         if (body != null && body.awake) {
            body.onFloor = false;
            body.restingOn = -1;
         }
      }

      float h = 0.0020833334F;

      for (int sub = 1; sub <= 4; sub++) {
         float along = sub / 4.0F;
         boolean last = sub == 4;
         if (this.hand != null) {
            this.hand.driveTo(along, h);
         }

         if (this.held >= 0 && this.bodies[this.held] != null) {
            this.bodies[this.held].pull(h, this.heldTurns);
         }

         for (int i = 0; i < this.bodies.length; i++) {
            PlacedPhysics.Body body = this.bodies[i];
            if (body != null && body.awake) {
               body.integrate(h);
            }
         }

         this.used = 0;

         for (int i = 0; i < this.bodies.length; i++) {
            PlacedPhysics.Body body = this.bodies[i];
            if (body != null) {
               body.grounded = !body.awake;
               if (body.awake) {
                  this.roomContacts(body, i);
               }
            }
         }

         int room = this.used;

         for (int a = 0; a < this.bodies.length; a++) {
            for (int b = a + 1; b < this.bodies.length; b++) {
               this.pairContacts(a, b);
            }

            if (this.hand != null) {
               this.handContacts(a);
            }
         }

         this.sortUp(room);

         for (int c = 0; c < this.used; c++) {
            this.contacts.get(c).outDone = 0.0F;
         }

         for (int pass = 0; pass < 2; pass++) {
            for (int c = 0; c < this.used; c++) {
               this.solvePosition(this.contacts.get(c), h, pass == 0);
            }
         }

         for (int c = 0; c < this.used; c++) {
            this.holdStill(this.contacts.get(c));
         }

         for (int i = 0; i < this.bodies.length; i++) {
            PlacedPhysics.Body body = this.bodies[i];
            if (body != null && body.awake) {
               body.takeSpeed(h);
            }
         }

         for (int c = 0; c < this.used; c++) {
            this.solveSpeed(this.contacts.get(c), h);
         }

         for (int i = 0; i < this.bodies.length; i++) {
            PlacedPhysics.Body body = this.bodies[i];
            if (body != null && body.awake) {
               body.limit();
            }
         }

         if (last) {
            this.noteTouches();
         }

         if (last && this.hand != null) {
            this.stuckHand();
         }
      }

      for (int i = 0; i < this.bodies.length; i++) {
         PlacedPhysics.Body body = this.bodies[i];
         if (body != null && body.awake) {
            body.settle(0.008333334F);
         }
      }

      if (this.physics.pileRides()) {
         this.ride();
      }
   }

   private void wakeTouched() {
      for (PlacedPhysics.Body body : this.bodies) {
         if (body != null && !body.awake && !body.perched && body.touchedCount != 0) {
            for (int k = 0; k < body.touchedCount; k++) {
               int index = body.touched[k];
               PlacedPhysics.Body other = index >= 0 && index < this.bodies.length ? this.bodies[index] : null;
               if (other == null
                  || other != body.touchedBody[k]
                  || other.center.distance(body.touchedAt[k]) > 0.05F
                  || Math.abs(other.rotation.dot(body.touchedTurn[k])) < TOUCH_TURNED) {
                  body.wake();
                  break;
               }
            }
         }
      }
   }

   private void ride() {
      int[] depth = new int[this.bodies.length];
      int deepest = 0;

      for (int i = 0; i < this.bodies.length; i++) {
         PlacedPhysics.Body body = this.bodies[i];
         if (body != null) {
            body.rode = false;
            depth[i] = this.pileDepth(i);
            deepest = Math.max(deepest, depth[i]);
         }
      }

      for (int level = 1; level <= deepest; level++) {
         for (int i = 0; i < this.bodies.length; i++) {
            PlacedPhysics.Body body = this.bodies[i];
            if (body != null && body.perched && depth[i] == level) {
               PlacedPhysics.Body support = body.restingOn >= 0 && body.restingOn < this.bodies.length ? this.bodies[body.restingOn] : null;
               if (support != null) {
                  if (!body.supportSeen) {
                     body.supportSeen = true;
                     body.supportAt.set(support.center);
                     body.supportTurn.set(support.rotation);
                  } else {
                     Quaternionf change = new Quaternionf(support.rotation).mul(new Quaternionf(body.supportTurn).conjugate()).normalize();
                     Vector3f up = change.transform(new Vector3f(0.0F, 1.0F, 0.0F));
                     if (up.y < Math.cos(Math.toRadians(8.0))) {
                        body.perched = false;
                        body.wake();
                     } else if (!support.driven && !support.rode) {
                        if (support.center.distance(body.supportAt) > 0.05F || Math.abs(support.rotation.dot(body.supportTurn)) < TOUCH_TURNED) {
                           body.perched = false;
                           body.wake();
                        }
                     } else {
                        Quaternionf twist = new Quaternionf(0.0F, change.y(), 0.0F, change.w());
                        if (twist.lengthSquared() < 1.0E-8F) {
                           twist.identity();
                        }

                        twist.normalize();
                        boolean turned = Math.abs(twist.y()) > 1.0E-6F;
                        if (turned || !(support.center.distanceSquared(body.supportAt) < 1.0E-10F)) {
                           Vector3f offset = twist.transform(new Vector3f(body.center).sub(body.supportAt));
                           body.supportAt.set(support.center);
                           body.supportTurn.set(support.rotation);
                           if (turned) {
                              body.rotation.set(new Quaternionf(twist).mul(body.rotation)).normalize();
                              body.rest.set(new Quaternionf(twist).mul(body.rest)).normalize();
                           }

                           body.place(offset.add(support.center));
                           body.moved = true;
                           body.rode = true;
                           body.fresh = false;
                           if (outOfRoom(body)) {
                              body.perched = false;
                              body.wake();
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private int pileDepth(int index) {
      int depth = 0;

      for (int at = index; depth < this.bodies.length && at >= 0 && at < this.bodies.length && this.bodies[at] != null && this.bodies[at].perched; depth++) {
         at = this.bodies[at].restingOn;
      }

      return depth;
   }

   private boolean under(int below, int index) {
      int at = index;

      for (int depth = 0; depth < this.bodies.length && at >= 0 && at < this.bodies.length && this.bodies[at] != null && this.bodies[at].perched; depth++) {
         at = this.bodies[at].restingOn;
         if (at == below) {
            return true;
         }
      }

      return false;
   }

   private static boolean outOfRoom(PlacedPhysics.Body body) {
      PlaceSurface room = body.room;
      float lowX = Math.min(room.from().x(), room.to().x());
      float highX = Math.max(room.from().x(), room.to().x());
      float lowZ = Math.min(room.from().y(), room.to().y());
      float highZ = Math.max(room.from().y(), room.to().y());
      float ceiling = room.height() + room.clearance();

      for (Vector3f point : body.points) {
         if (point.x < lowX - 0.02F && !room.open().contains(PlaceSurface.Side.RIGHT)
            || point.x > highX + 0.02F && !room.open().contains(PlaceSurface.Side.LEFT)
            || point.z < lowZ - 0.02F && !room.open().contains(PlaceSurface.Side.FRONT)
            || point.z > highZ + 0.02F && !room.open().contains(PlaceSurface.Side.BACK)
            || point.y > ceiling + 0.02F) {
            return true;
         }
      }

      return false;
   }

   private boolean fixed(int index) {
      return index == -2;
   }

   private PlacedPhysics.Body bodyAt(int index) {
      return index == -2 ? this.hand : (index >= 0 && index < this.bodies.length ? this.bodies[index] : null);
   }

   private void sortUp(int from) {
      for (int i = from + 1; i < this.used; i++) {
         PlacedPhysics.Contact contact = this.contacts.get(i);

         int at;
         for (at = i; at > from && this.contacts.get(at - 1).height > contact.height; at--) {
            this.contacts.set(at, this.contacts.get(at - 1));
         }

         this.contacts.set(at, contact);
      }
   }

   private PlacedPhysics.Contact nextContact() {
      if (this.used == this.contacts.size()) {
         this.contacts.add(new PlacedPhysics.Contact());
      }

      return this.contacts.get(this.used++);
   }

   private void roomContacts(PlacedPhysics.Body body, int index) {
      PlaceSurface room = body.room;
      boolean mayFall = body.leaving || body.gripped || this.physics.fallOff() == PlacingPhysics.FallOff.ANY;
      float lowX = Math.min(room.from().x(), room.to().x());
      float highX = Math.max(room.from().x(), room.to().x());
      float lowZ = Math.min(room.from().y(), room.to().y());
      float highZ = Math.max(room.from().y(), room.to().y());
      float floor = room.height();
      float ceiling = room.height() + room.clearance();

      for (Vector3f point : body.points) {
         boolean outX = mayFall
            && (point.x < lowX && room.open().contains(PlaceSurface.Side.RIGHT) || point.x > highX && room.open().contains(PlaceSurface.Side.LEFT));
         boolean outZ = mayFall
            && (point.z < lowZ && room.open().contains(PlaceSurface.Side.FRONT) || point.z > highZ && room.open().contains(PlaceSurface.Side.BACK));
         boolean over = !outX && !outZ;
         float edge = !mayFall ? Float.MAX_VALUE : nearestOpenEdge(room, point, lowX, highX, lowZ, highZ);
         if (over && floor - point.y > 0.25F && edge < floor - point.y && body.beyondOpenEdge()) {
            this.outThroughEdge(body, index, point, room, lowX, highX, lowZ, highZ, edge);
         } else if (over && point.y < floor) {
            this.wall(body, index, point, 0.0F, 1.0F, 0.0F, point.x, floor, point.z);
            body.onFloor = true;
         } else if (over && point.y > ceiling && body.center.y < ceiling) {
            this.wall(body, index, point, 0.0F, -1.0F, 0.0F, point.x, ceiling, point.z);
            this.contacts.get(this.used - 1).slippery = true;
         }

         if (!outX && point.x < lowX) {
            this.wall(body, index, point, 1.0F, 0.0F, 0.0F, lowX, point.y, point.z);
         } else if (!outX && point.x > highX) {
            this.wall(body, index, point, -1.0F, 0.0F, 0.0F, highX, point.y, point.z);
         }

         if (!outZ && point.z < lowZ) {
            this.wall(body, index, point, 0.0F, 0.0F, 1.0F, point.x, point.y, lowZ);
         } else if (!outZ && point.z > highZ) {
            this.wall(body, index, point, 0.0F, 0.0F, -1.0F, point.x, point.y, highZ);
         }
      }

      if (mayFall) {
         for (PlaceSurface.Side side : room.open()) {
            this.edgeContacts(body, index, side, lowX, highX, lowZ, highZ, floor);
         }
      }
   }

   private void edgeContacts(PlacedPhysics.Body body, int index, PlaceSurface.Side side, float lowX, float highX, float lowZ, float highZ, float floor) {
      boolean alongX = side == PlaceSurface.Side.FRONT || side == PlaceSurface.Side.BACK;

      float line = switch (side) {
         case FRONT -> lowZ;
         case BACK -> highZ;
         case RIGHT -> lowX;
         case LEFT -> highX;
      };
      float from = Float.MAX_VALUE;
      float to = -Float.MAX_VALUE;

      for (int corner = 0; corner < 8; corner++) {
         for (int bit = 1; bit < 8; bit <<= 1) {
            if ((corner & bit) == 0) {
               Vector3f a = body.points[corner];
               Vector3f b = body.points[corner | bit];
               float sa = (alongX ? a.z : a.x) - line;
               float sb = (alongX ? b.z : b.x) - line;
               if (!(sa * sb > 0.0F) && sa != sb) {
                  float k = sa / (sa - sb);
                  float at = alongX ? a.x + (b.x - a.x) * k : a.z + (b.z - a.z) * k;
                  from = Math.min(from, at);
                  to = Math.max(to, at);
               }
            }
         }
      }

      from = Math.max(from, alongX ? lowX : lowZ) + 0.01F;
      to = Math.min(to, alongX ? highX : highZ) - 0.01F;
      if (!(from > to)) {
         Quaternionf back = body.frame().conjugate();

         for (float at : new float[]{from, to}) {
            float x = alongX ? at : line;
            float z = alongX ? line : at;
            Vector3f origin = back.transform(new Vector3f(x, floor - 2.0F, z).sub(body.center));
            Vector3f up = back.transform(new Vector3f(0.0F, 1.0F, 0.0F));
            float[] span = Placing.through(body.half, origin, up);
            if (span != null) {
               float bottom = floor - 2.0F + span[0];
               if (bottom < floor && bottom > floor - 2.0F + 0.001F) {
                  this.wall(body, index, new Vector3f(x, bottom, z), 0.0F, 1.0F, 0.0F, x, floor, z);
                  body.onFloor = true;
               }
            }
         }
      }
   }

   private static float nearestOpenEdge(PlaceSurface room, Vector3f point, float lowX, float highX, float lowZ, float highZ) {
      float nearest = Float.MAX_VALUE;
      if (room.open().contains(PlaceSurface.Side.FRONT)) {
         nearest = Math.min(nearest, point.z - lowZ);
      }

      if (room.open().contains(PlaceSurface.Side.BACK)) {
         nearest = Math.min(nearest, highZ - point.z);
      }

      if (room.open().contains(PlaceSurface.Side.RIGHT)) {
         nearest = Math.min(nearest, point.x - lowX);
      }

      if (room.open().contains(PlaceSurface.Side.LEFT)) {
         nearest = Math.min(nearest, highX - point.x);
      }

      return nearest;
   }

   private void outThroughEdge(
      PlacedPhysics.Body body, int index, Vector3f point, PlaceSurface room, float lowX, float highX, float lowZ, float highZ, float edge
   ) {
      if (room.open().contains(PlaceSurface.Side.FRONT) && point.z - lowZ == edge) {
         this.wall(body, index, point, 0.0F, 0.0F, -1.0F, point.x, point.y, lowZ);
      } else if (room.open().contains(PlaceSurface.Side.BACK) && highZ - point.z == edge) {
         this.wall(body, index, point, 0.0F, 0.0F, 1.0F, point.x, point.y, highZ);
      } else if (room.open().contains(PlaceSurface.Side.RIGHT) && point.x - lowX == edge) {
         this.wall(body, index, point, -1.0F, 0.0F, 0.0F, lowX, point.y, point.z);
      } else {
         this.wall(body, index, point, 1.0F, 0.0F, 0.0F, highX, point.y, point.z);
      }
   }

   private void wall(PlacedPhysics.Body body, int index, Vector3f point, float nx, float ny, float nz, float x, float y, float z) {
      PlacedPhysics.Contact contact = this.nextContact();
      contact.set(body, index, null, -1, nx, ny, nz);
      body.anchor(point, contact.anchorA);
      contact.anchorB.set(x, y, z);
      contact.normalSpeedBefore = body.speedAt(point, new Vector3f()).dot(contact.normal);
   }

   private void pairContacts(int a, int b) {
      PlacedPhysics.Body first = this.bodies[a];
      PlacedPhysics.Body second = this.bodies[b];
      if (first != null && second != null && (first.awake || second.awake || first.rode || second.rode) && first.room == second.room && first.overlaps(second)) {
         if (!this.physics.pileRides() || !this.under(a, b) && !this.under(b, a)) {
            this.boxContacts(first, a, second, b);
         }
      }
   }

   private void handContacts(int index) {
      PlacedPhysics.Body body = this.bodies[index];
      if (body != null && index != this.held && body.room == this.hand.room && body.overlaps(this.hand)) {
         this.boxContacts(body, index, this.hand, -2);
      }
   }

   private void boxContacts(PlacedPhysics.Body a, int ai, PlacedPhysics.Body b, int bi) {
      int memory = bi == -2 ? ai : ai * this.slots + bi;
      byte[] axes = bi == -2 ? this.handAxis : this.pairAxis;
      if (ai < 0 || memory < 0 || memory >= axes.length) {
         axes = null;
      }

      int kept = axes == null ? -1 : axes[memory] - 1;
      if (!this.touch.boxBox(a.center, a.axes, a.half, b.center, b.axes, b.half, 0.05F, kept, this.manifold)) {
         if (axes != null) {
            axes[memory] = 0;
         }
      } else {
         if (axes != null) {
            axes[memory] = (byte)(this.manifold.axis + 1);
         }

         Vector3f normal = this.manifold.normal;
         PlacedPhysics.Contact lead = null;

         for (int k = 0; k < this.manifold.count; k++) {
            PlacedPhysics.Contact contact = this.nextContact();
            contact.set(a, ai, b, bi, normal.x, normal.y, normal.z);
            a.anchor(this.manifold.onA[k], contact.anchorA);
            b.anchor(this.manifold.onB[k], contact.anchorB);
            contact.height = this.manifold.onA[k].y;
            if (lead == null) {
               lead = contact;
            }

            contact.lead = lead;
            contact.normalSpeedBefore = relativeSpeed(contact, this.manifold.onA[k], this.manifold.onB[k]);
         }
      }
   }

   private static float relativeSpeed(PlacedPhysics.Contact contact, Vector3f onA, Vector3f onB) {
      Vector3f speed = contact.a.speedAt(onA, new Vector3f());
      if (contact.b != null) {
         speed.sub(contact.b.speedAt(onB, new Vector3f()));
      }

      return speed.dot(contact.normal);
   }

   private void landing(PlacedPhysics.Body body, int index, float speed, PlacedPhysics.Body under, int underIndex) {
      if (body.armed && index >= 0) {
         body.armed = false;
         if (body.fromHand || speed >= 3.0F) {
            if (this.physics.landingSound()) {
               this.host.landed(index, Math.max(0.0F, speed), 1.0F / body.inverseMass, body.flat);
            }

            this.host.settled(index, under != null && underIndex >= 0 ? underIndex : -1, Math.max(0.0F, speed), 1.0F / body.inverseMass, body.flat);
         }

         if (body.fromHand
            && this.physics.pileRides()
            && under != null
            && underIndex >= 0
            && underIndex != this.held
            && body.faceUp()
            && under.faceUp()
            && this.clearOfAllBut(body, under)) {
            float into = penetration(body, under);
            if (into > 0.0F) {
               body.shift(new Vector3f(0.0F, into, 0.0F));
            }

            body.sleep();
            body.perched = true;
            body.restingOn = underIndex;
            body.onFloor = false;
            body.supportSeen = false;
         }
      }
   }

   private void knock(PlacedPhysics.Contact contact, Vector3f onA, Vector3f onB) {
      PlacedPhysics.Body a = contact.a;
      PlacedPhysics.Body b = contact.b;
      if (this.impactsThisFrame < 8
         && contact.ai >= 0
         && (b == null || contact.bi >= 0)
         && (!(contact.normal.y > 0.5F) || !a.armed)
         && (!(contact.normal.y < -0.5F) || b == null || !b.armed)) {
         if (!(this.clock - a.lastImpact < 0.1F) && (b == null || !(this.clock - b.lastImpact < 0.1F))) {
            a.lastImpact = this.clock;
            if (b != null) {
               b.lastImpact = this.clock;
            }

            this.impactsThisFrame++;
            Vector3f point = new Vector3f(onA).add(onB).mul(0.5F);
            this.host.impact(contact.ai, b == null ? -1 : contact.bi, -contact.normalSpeedBefore, 1.0F / a.inverseMass, point);
         }
      }
   }

   private boolean clearOfAllBut(PlacedPhysics.Body body, PlacedPhysics.Body but) {
      for (PlacedPhysics.Body other : this.bodies) {
         if (other != null && other != body && other != but && other.room == body.room && body.overlaps(other) && penetration(body, other) > 0.02F) {
            return false;
         }
      }

      return true;
   }

   private boolean underHeld(PlacedPhysics.Contact contact, boolean a) {
      if (this.held < 0) {
         return false;
      } else {
         return a ? contact.bi == this.held && contact.normal.y < -0.7F : contact.ai == this.held && contact.normal.y > 0.7F;
      }
   }

   private boolean gives(PlacedPhysics.Body body, int index, PlacedPhysics.Body other) {
      return body != null && !this.fixed(index) && body.awake && (other == null || !other.fresh || body.fresh);
   }

   private void solvePosition(PlacedPhysics.Contact contact, float h, boolean first) {
      PlacedPhysics.Body a = contact.a;
      PlacedPhysics.Body b = contact.b;
      a.straight = b == null && a.upright;
      if (b != null) {
         b.straight = false;
      }

      Vector3f onA = a.world(contact.anchorA, new Vector3f());
      Vector3f onB = b == null ? new Vector3f(contact.anchorB) : b.world(contact.anchorB, new Vector3f());
      float depth = new Vector3f(onB).sub(onA).dot(contact.normal);
      if (first) {
         contact.lambda = 0.0F;
      }

      if (!(depth <= 0.0F)
         && (
            b == null
               || !this.physics.pileRides()
               || contact.ai < 0
               || contact.bi < 0
               || !this.under(contact.ai, contact.bi) && !this.under(contact.bi, contact.ai)
         )) {
         if (first && depth > 0.02F) {
            if (!a.awake && !this.fixed(contact.ai) && (b == null || depth > 0.05F || b.driven || this.fixed(contact.bi))) {
               a.wake();
            }

            if (b != null && !b.awake && !this.fixed(contact.bi) && (depth > 0.05F || a.driven || this.fixed(contact.ai))) {
               b.wake();
            }

            if (contact.ai == -2 || contact.bi == -2) {
               this.handTouched = true;
            }
         }

         if (first && -contact.normalSpeedBefore >= this.host.impactMinSpeed()) {
            this.knock(contact, onA, onB);
         }

         if (first && contact.normal.y > 0.5F) {
            this.landing(a, contact.ai, -contact.normalSpeedBefore, b, contact.bi);
         } else if (first && contact.normal.y < -0.5F && b != null) {
            this.landing(b, contact.bi, -contact.normalSpeedBefore, a, contact.ai);
         }

         if (b != null && depth > 0.05F) {
            a.overlapping = true;
            b.overlapping = true;
         }

         boolean givesA = this.gives(a, contact.ai, b) && !this.underHeld(contact, true);
         boolean givesB = this.gives(b, contact.bi, a) && !this.underHeld(contact, false);
         if (givesA || givesB) {
            if (this.fixed(contact.bi) && givesA) {
               a.handPushed = true;
            } else if (this.fixed(contact.ai) && givesB) {
               b.handPushed = true;
            }

            Vector3f normal = contact.normal;
            this.grounding(contact);
            float weightA = givesA ? a.weightAt(onA, normal) * contact.shareA : 0.0F;
            float weightB = givesB ? b.weightAt(onB, normal) * contact.shareB : 0.0F;
            Vector3f before = a.previousWorld(contact.anchorA, new Vector3f());
            Vector3f beforeB = b == null ? new Vector3f(contact.anchorB) : b.previousWorld(contact.anchorB, new Vector3f());
            float old = Clamp.clamp(beforeB.sub(before).dot(normal), 0.0F, depth);
            if (b == null || old <= 0.01F) {
               old = 0.0F;
            }

            if (b != null && (a.insideFor > 1.0F || b.insideFor > 1.0F)) {
               depth -= old;
               old = 0.0F;
            }

            float struck = depth - old;
            PlacedPhysics.Contact lead = contact.lead;
            float out = this.physics.pushOut() <= 0.0F ? old : Math.min(old, Math.max(0.0F, this.physics.pushOut() * h - lead.outDone));
            lead.outDone += out;
            float weight = weightA + weightB;
            if (struck > 0.0F) {
               if (givesA) {
                  a.nudge(onA, new Vector3f(normal).mul(struck / weight * contact.shareA), false);
               }

               if (givesB) {
                  b.nudge(onB, new Vector3f(normal).mul(-struck / weight * contact.shareB), false);
               }
            }

            if (out > 0.0F) {
               if (givesA) {
                  a.nudge(onA, new Vector3f(normal).mul(out / weight * contact.shareA), true);
               }

               if (givesB) {
                  b.nudge(onB, new Vector3f(normal).mul(-out / weight * contact.shareB), true);
               }
            }

            float lambda = (struck + out) / weight + contact.lambda;
            if (b != null && (a.driven || this.fixed(contact.ai)) && givesB) {
               b.driven = true;
            } else if (b != null && (b.driven || this.fixed(contact.bi)) && givesA) {
               a.driven = true;
            }

            if (b == null && normal.y > 0.7F) {
               a.grounded = true;
            } else if (b != null && normal.y > 0.7F && b.grounded) {
               a.grounded = true;
            } else if (b != null && normal.y < -0.7F && a.grounded) {
               b.grounded = true;
            }

            contact.lambda = lambda;
            if (normal.y > 0.5F && contact.bi >= 0) {
               a.restingOn = contact.bi;
            } else if (normal.y < -0.5F && b != null && contact.ai >= 0) {
               b.restingOn = contact.ai;
            }
         }
      }
   }

   private void grounding(PlacedPhysics.Contact contact) {
      contact.shareA = 1.0F;
      contact.shareB = 1.0F;
      PlacedPhysics.Body a = contact.a;
      PlacedPhysics.Body b = contact.b;
      if (b != null) {
         if (contact.normal.y > 0.7F && b.grounded && contact.bi != this.held && contact.bi != -2) {
            contact.shareB = 0.2F;
         } else if (contact.normal.y < -0.7F && a.grounded && contact.ai != this.held && contact.ai != -2) {
            contact.shareA = 0.2F;
         }
      }
   }

   private void holdStill(PlacedPhysics.Contact contact) {
      if (!(contact.lambda <= 0.0F) && !contact.slippery) {
         PlacedPhysics.Body a = contact.a;
         PlacedPhysics.Body b = contact.b;
         a.straight = b == null && a.upright;
         if (b != null) {
            b.straight = false;
         }

         boolean givesA = this.gives(a, contact.ai, b) && !this.underHeld(contact, true);
         boolean givesB = this.gives(b, contact.bi, a) && !this.underHeld(contact, false);
         if (givesA || givesB) {
            Vector3f normal = contact.normal;
            float lambda = contact.lambda;
            Vector3f onA = new Vector3f();
            Vector3f onB = new Vector3f(contact.anchorB);
            a.world(contact.anchorA, onA);
            Vector3f slid = new Vector3f(onA).sub(a.previousWorld(contact.anchorA, new Vector3f()));
            if (b != null) {
               b.world(contact.anchorB, onB);
               slid.sub(new Vector3f(onB).sub(b.previousWorld(contact.anchorB, new Vector3f())));
            }

            slid.fma(-slid.dot(normal), normal);
            float length = slid.length();
            if (!(length < 1.0E-7F)) {
               Vector3f across = new Vector3f(slid).div(length);
               float tangentA = givesA ? a.weightAt(onA, across) * contact.shareA : 0.0F;
               float tangentB = givesB ? b.weightAt(onB, across) * contact.shareB : 0.0F;
               float hold = length / (tangentA + tangentB);
               if (hold < this.physics.friction() * lambda) {
                  if (givesA) {
                     a.nudge(onA, new Vector3f(across).mul(-hold * contact.shareA));
                  }

                  if (givesB) {
                     b.nudge(onB, new Vector3f(across).mul(hold * contact.shareB));
                  }
               }
            }
         }
      }
   }

   private void solveSpeed(PlacedPhysics.Contact contact, float h) {
      if (!(contact.lambda <= 0.0F)) {
         PlacedPhysics.Body a = contact.a;
         PlacedPhysics.Body b = contact.b;
         a.straight = b == null && a.upright;
         if (b != null) {
            b.straight = false;
         }

         boolean givesA = this.gives(a, contact.ai, b) && !this.underHeld(contact, true);
         boolean givesB = this.gives(b, contact.bi, a) && !this.underHeld(contact, false);
         if (givesA || givesB) {
            Vector3f normal = contact.normal;
            Vector3f onA = a.world(contact.anchorA, new Vector3f());
            Vector3f onB = b == null ? new Vector3f(contact.anchorB) : b.world(contact.anchorB, new Vector3f());
            Vector3f speed = a.speedAt(onA, new Vector3f());
            if (b != null) {
               speed.sub(b.speedAt(onB, new Vector3f()));
            }

            float along = speed.dot(normal);
            Vector3f across = new Vector3f(speed).fma(-along, normal);
            float sliding = across.length();
            if (sliding > 1.0E-6F && !contact.slippery) {
               across.div(sliding);
               float weight = (givesA ? a.weightAt(onA, across) * contact.shareA : 0.0F) + (givesB ? b.weightAt(onB, across) * contact.shareB : 0.0F);
               float most = this.physics.friction() * 0.8F * contact.lambda / h;
               float impulse = Math.min(sliding / weight, most);
               if (givesA) {
                  a.strike(onA, new Vector3f(across).mul(-impulse * contact.shareA));
               }

               if (givesB) {
                  b.strike(onB, new Vector3f(across).mul(impulse * contact.shareB));
               }
            }

            speed = a.speedAt(onA, new Vector3f());
            if (b != null) {
               speed.sub(b.speedAt(onB, new Vector3f()));
            }

            along = speed.dot(normal);
            float wanted = contact.normalSpeedBefore < -20.0F ? -this.physics.bounce() * contact.normalSpeedBefore : 0.0F;
            float change = wanted - along;
            if (Math.abs(change) > 1.0E-6F) {
               float weight = (givesA ? a.weightAt(onA, normal) * contact.shareA : 0.0F) + (givesB ? b.weightAt(onB, normal) * contact.shareB : 0.0F);
               float impulse = change / weight;
               if (givesA) {
                  a.strike(onA, new Vector3f(normal).mul(impulse * contact.shareA));
               }

               if (givesB) {
                  b.strike(onB, new Vector3f(normal).mul(-impulse * contact.shareB));
               }
            }
         }
      }
   }

   private void noteTouches() {
      for (PlacedPhysics.Body body : this.bodies) {
         if (body != null && body.awake) {
            body.touchedCount = 0;
         }
      }

      for (int c = 0; c < this.used; c++) {
         PlacedPhysics.Contact contact = this.contacts.get(c);
         if (contact.b != null && contact.ai >= 0 && contact.bi >= 0) {
            if (contact.a.awake) {
               contact.a.touches(contact.bi, contact.b);
            }

            if (contact.b.awake) {
               contact.b.touches(contact.ai, contact.a);
            }
         }
      }
   }

   private void stuckHand() {
      for (int c = 0; c < this.used; c++) {
         PlacedPhysics.Contact contact = this.contacts.get(c);
         if (contact.ai == -2 || contact.bi == -2) {
            Vector3f onA = contact.a.world(contact.anchorA, new Vector3f());
            Vector3f onB = contact.b.world(contact.anchorB, new Vector3f());
            float depth = new Vector3f(onB).sub(onA).dot(contact.normal);
            if (!(depth <= 0.0F)) {
               Vector3f out = new Vector3f(contact.normal).mul(contact.ai == -2 ? depth : -depth);
               this.handStuckUp.max(out);
               this.handStuckDown.min(out);
            }
         }
      }
   }

   private int supportOf(PlacedPhysics.Body body) {
      return body.onFloor ? -1 : body.restingOn;
   }

   private static boolean close(ItemPose a, ItemPose b) {
      return close(a, b, 0.002F) && a.on() == b.on();
   }

   private static boolean close(ItemPose a, ItemPose b, float pixels) {
      return Math.abs(a.x() - b.x()) < pixels
         && Math.abs(a.y() + a.lift() - b.y() - b.lift()) < pixels
         && Math.abs(a.z() - b.z()) < pixels
         && Math.abs(a.scale() - b.scale()) < 1.0E-4F
         && Math.abs(new Quaternionf(a.rotation()).dot(new Quaternionf(b.rotation()))) > 0.99995F;
   }

   static float density(ItemStack stack) {
      if (stack.getItem() instanceof BlockItem item) {
         SoundType sound = item.getBlock().defaultBlockState().getSoundType();
         if (sound == null) {
            return 1.5F;
         } else if (METAL_SOUNDS.contains(sound)) {
            return 4.0F;
         } else if (STONE_SOUNDS.contains(sound)) {
            return 2.5F;
         } else if (WOOD_SOUNDS.contains(sound)) {
            return 0.7F;
         } else {
            return SOFT_SOUNDS.contains(sound) ? 0.3F : 1.5F;
         }
      } else {
         return 1.0F;
      }
   }

   private final class Body {
      final ItemStack stack;
      PlaceSurface room;
      final Vector3f half;
      final Quaternionf hitTurn;
      final float inverseMass;
      final Vector3f inverseInertia = new Vector3f();
      boolean upright;
      final boolean flat;
      private final Vector3f boxInertia = new Vector3f();
      final Quaternionf rest = new Quaternionf();
      boolean leaving;
      boolean gripped;
      boolean perched;
      final Vector3f supportAt = new Vector3f();
      final Quaternionf supportTurn = new Quaternionf();
      boolean rode;
      boolean straight;
      boolean armed;
      boolean fromHand;
      float lastImpact = -1.0F;
      private float armedFor;
      boolean handPushed;
      boolean grounded;
      boolean driven;
      final int[] touched = new int[6];
      final PlacedPhysics.Body[] touchedBody = new PlacedPhysics.Body[6];
      final Vector3f[] touchedAt = new Vector3f[]{new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
      final Quaternionf[] touchedTurn = new Quaternionf[]{
         new Quaternionf(), new Quaternionf(), new Quaternionf(), new Quaternionf(), new Quaternionf(), new Quaternionf()
      };
      int touchedCount;
      final Vector3f sleptAt = new Vector3f();
      final Quaternionf sleptTurn = new Quaternionf();
      boolean slept;
      final Vector3f windowAt = new Vector3f();
      final Quaternionf windowTurn = new Quaternionf();
      private float windowTime;
      private float insideFor;
      boolean supportSeen;
      final Vector3f[] points = new Vector3f[8];
      final Vector3f[] axes = new Vector3f[]{new Vector3f(), new Vector3f(), new Vector3f()};
      private final Quaternionf frameNow = new Quaternionf();
      final Vector3f[] corners = new Vector3f[8];
      final Vector3f center = new Vector3f();
      final Quaternionf rotation = new Quaternionf();
      final Vector3f previousCenter = new Vector3f();
      final Quaternionf previousRotation = new Quaternionf();
      final Vector3f velocity = new Vector3f();
      final Vector3f spin = new Vector3f();
      final Vector3f driveFrom = new Vector3f();
      final Vector3f driveTo = new Vector3f();
      final Quaternionf driveTurnFrom = new Quaternionf();
      final Quaternionf driveTurnTo = new Quaternionf();
      final float scale;
      final float wanted;
      ItemPose start;
      boolean awake;
      boolean moved;
      boolean fresh = true;
      boolean overlapping;
      boolean onFloor;
      int restingOn = -1;
      private float still;
      private float freshFor;

      Body(int index, ItemStack stack, PlacedPhysics.Solid shape, ItemPose pose, PlaceSurface room) {
         this.stack = stack;
         this.room = room;
         this.start = pose;
         this.scale = pose.scale();
         this.wanted = pose.wanted();
         this.half = shape.half(pose.scale() * PlacedPhysics.this.options.itemSize());
         this.hitTurn = new Quaternionf(shape.hitTurn());
         float longest = Math.max(this.half.x, Math.max(this.half.y, this.half.z));
         this.flat = shape.flat();
         this.half.max(new Vector3f(this.flat ? PlacedPhysics.flatHalf(PlacedPhysics.this.physics) : 0.1F));
         float mass = Math.max(0.05F, PlacedPhysics.density(stack) * 8.0F * this.half.x * this.half.y * this.half.z);
         this.inverseMass = 1.0F / mass;
         float x2 = 4.0F * this.half.x * this.half.x;
         float y2 = 4.0F * this.half.y * this.half.y;
         float z2 = 4.0F * this.half.z * this.half.z;
         this.boxInertia.set(12.0F / (mass * (y2 + z2)), 12.0F / (mass * (x2 + z2)), 12.0F / (mass * (x2 + y2)));
         this.center.set(pose.x(), pose.y() + pose.lift(), pose.z());
         this.rotation.set(pose.rotation()).normalize();
         this.restAt(this.rotation);

         for (int corner = 0; corner < 8; corner++) {
            this.corners[corner] = this.hitTurn
               .transform(
                  new Vector3f(
                     (corner & 1) != 0 ? this.half.x : -this.half.x,
                     (corner & 2) != 0 ? this.half.y : -this.half.y,
                     (corner & 4) != 0 ? this.half.z : -this.half.z
                  )
               );
            this.points[corner] = new Vector3f();
         }

         this.previousCenter.set(this.center);
         this.previousRotation.set(this.rotation);
         this.driveFrom.set(this.center);
         this.driveTo.set(this.center);
         this.driveTurnFrom.set(this.rotation);
         this.driveTurnTo.set(this.rotation);
         this.refresh();
         this.restingOn = pose.on();
         this.onFloor = pose.on() < 0;
         this.perched = index >= 0 && pose.on() >= 0;
         Vector3f thin = !this.upright && index >= 0 ? this.thinSide() : null;
         if (thin != null) {
            thin.y = 0.0F;
            thin.normalize(index % 2 == 0 ? 1.0F : -1.0F);
            this.spin.set(0.0F, 1.0F, 0.0F).cross(thin).mul(4.7999997F / Math.max(0.01F, this.half.length()));
         }

         if (longest <= 0.0F) {
            this.awake = false;
         }
      }

      void restAt(Quaternionfc turn) {
         this.rest.set(turn).normalize();
         this.upright = PlacedPhysics.this.physics.uprightFlat() && this.flat && Math.abs(this.thinSide(this.rest).y) < Math.sin(Math.toRadians(10.0));
         if (this.upright && PlacedPhysics.this.physics.rock() <= 0.0F) {
            this.inverseInertia.zero();
         } else {
            this.inverseInertia.set(this.boxInertia);
         }
      }

      boolean lies(Quaternionfc turn) {
         return Math.abs(this.thinSide(turn).y) > Math.sqrt(0.5);
      }

      private Vector3f thinSide(Quaternionfc turn) {
         float thinnest = Math.min(this.half.x, Math.min(this.half.y, this.half.z));
         Vector3f thin = this.half.x == thinnest
            ? new Vector3f(1.0F, 0.0F, 0.0F)
            : (this.half.y == thinnest ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(0.0F, 0.0F, 1.0F));
         return new Quaternionf(turn).mul(this.hitTurn).transform(thin);
      }

      Quaternionf frame() {
         return new Quaternionf(this.rotation).mul(this.hitTurn);
      }

      boolean faceUp() {
         Quaternionf frame = this.frame();
         float level = (float)Math.cos(Math.toRadians(3.0));
         return Math.abs(frame.transform(new Vector3f(1.0F, 0.0F, 0.0F)).y) > level
            || Math.abs(frame.transform(new Vector3f(0.0F, 1.0F, 0.0F)).y) > level
            || Math.abs(frame.transform(new Vector3f(0.0F, 0.0F, 1.0F)).y) > level;
      }

      void arm(boolean hand) {
         this.armed = true;
         this.fromHand = hand;
         this.armedFor = 0.0F;
      }

      void wake() {
         this.awake = true;
         this.perched = false;
         this.still = 0.0F;
         this.windowTime = 0.0F;
         this.windowAt.set(this.center);
         this.windowTurn.set(this.rotation);
      }

      private Vector3f thinSide() {
         float thinnest = Math.min(this.half.x, Math.min(this.half.y, this.half.z));
         float longest = Math.max(this.half.x, Math.max(this.half.y, this.half.z));
         if (thinnest > longest * 0.25F) {
            return null;
         }

         Vector3f thin = this.half.x == thinnest
            ? new Vector3f(1.0F, 0.0F, 0.0F)
            : (this.half.y == thinnest ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(0.0F, 0.0F, 1.0F));
         this.frame().transform(thin);
         return Math.abs(thin.y) < 0.5F ? thin : null;
      }

      void refresh() {
         for (int corner = 0; corner < 8; corner++) {
            this.rotation.transform(this.points[corner].set(this.corners[corner])).add(this.center);
         }

         this.rotation.mul(this.hitTurn, this.frameNow);
         this.frameNow.transform(this.axes[0].set(1.0F, 0.0F, 0.0F));
         this.frameNow.transform(this.axes[1].set(0.0F, 1.0F, 0.0F));
         this.frameNow.transform(this.axes[2].set(0.0F, 0.0F, 1.0F));
      }

      void anchor(Vector3f point, Vector3f into) {
         new Quaternionf(this.rotation).conjugate().transform(into.set(point).sub(this.center));
      }

      Vector3f world(Vector3f anchor, Vector3f into) {
         return this.rotation.transform(into.set(anchor)).add(this.center);
      }

      Vector3f previousWorld(Vector3f anchor, Vector3f into) {
         return this.previousRotation.transform(into.set(anchor)).add(this.previousCenter);
      }

      Vector3f speedAt(Vector3f point, Vector3f into) {
         Vector3f arm = new Vector3f(point).sub(this.center);
         return this.spin.cross(arm, into).add(this.velocity);
      }

      private boolean keepsTurn() {
         return this.fresh || this.gripped && this.upright || this.straight;
      }

      private Vector3f turned(Vector3f torque) {
         Quaternionf frame = this.frame();
         Vector3f local = new Quaternionf(frame).conjugate().transform(new Vector3f(torque));
         local.mul(this.inverseInertia);
         return frame.transform(local);
      }

      float weightAt(Vector3f at, Vector3f way) {
         if (this.keepsTurn()) {
            return this.inverseMass;
         }

         Vector3f arm = new Vector3f(at).sub(this.center).cross(way);
         return this.inverseMass + arm.dot(this.turned(new Vector3f(arm)));
      }

      void nudge(Vector3f at, Vector3f push) {
         this.nudge(at, push, false);
      }

      void nudge(Vector3f at, Vector3f push, boolean quiet) {
         if (quiet) {
            this.previousCenter.fma(this.inverseMass, push);
         }

         this.center.fma(this.inverseMass, push);
         if (!this.keepsTurn()) {
            Vector3f turn = this.turned(new Vector3f(at).sub(this.center).cross(push));
            this.turnBy(turn, 1.0F);
            if (quiet) {
               turnBy(this.previousRotation, turn);
            }
         }

         this.refresh();
      }

      private static void turnBy(Quaternionf what, Vector3f angles) {
         Quaternionf delta = new Quaternionf(angles.x * 0.5F, angles.y * 0.5F, angles.z * 0.5F, 0.0F).mul(what);
         what.set(what.x() + delta.x(), what.y() + delta.y(), what.z() + delta.z(), what.w() + delta.w()).normalize();
      }

      void strike(Vector3f at, Vector3f blow) {
         this.velocity.fma(this.inverseMass, blow);
         if (!this.keepsTurn()) {
            this.spin.add(this.turned(new Vector3f(at).sub(this.center).cross(blow)));
         }
      }

      private void turnBy(Vector3f angles, float times) {
         Quaternionf delta = new Quaternionf(angles.x * times * 0.5F, angles.y * times * 0.5F, angles.z * times * 0.5F, 0.0F).mul(this.rotation);
         this.rotation
            .set(this.rotation.x() + delta.x(), this.rotation.y() + delta.y(), this.rotation.z() + delta.z(), this.rotation.w() + delta.w())
            .normalize();
      }

      void driveTo(float along, float h) {
         this.previousCenter.set(this.center);
         this.previousRotation.set(this.rotation);
         new Vector3f(this.driveFrom).lerp(this.driveTo, along, this.center);
         new Quaternionf(this.driveTurnFrom).slerp(this.driveTurnTo, along, this.rotation).normalize();
         this.takeSpeed(h);
         this.refresh();
      }

      void aim(Vector3f at, Quaternionfc turned) {
         this.driveFrom.set(this.center);
         this.driveTurnFrom.set(this.rotation);
         this.driveTo.set(at);
         this.driveTurnTo.set(turned).normalize();
      }

      void place(Vector3f at, Quaternionf turned) {
         this.rotation.set(turned);
         this.place(at);
      }

      void push(Vector3f speed) {
         this.velocity.add(speed);
         this.wake();
      }

      void letGo() {
         float keep = PlacedPhysics.this.physics.toss();
         this.velocity.x *= keep;
         this.velocity.z *= keep;
         float level = (float)Math.sqrt(this.velocity.x * this.velocity.x + this.velocity.z * this.velocity.z);
         if (level > 24.0F) {
            this.velocity.x *= 24.0F / level;
            this.velocity.z *= 24.0F / level;
         }

         this.spin.mul(keep);
         if (this.spin.length() > PlacedPhysics.SPIN_MOST) {
            this.spin.normalize(PlacedPhysics.SPIN_MOST);
         }

         this.restAt(this.rotation);
         this.leaving = this.beyondOpenEdge();
         this.fresh = false;
         this.wake();
      }

      void pull(float h, boolean turning) {
         float mass = 1.0F / this.inverseMass;
         float most = PlacedPhysics.this.physics.handForce() * h / mass;
         Vector3f change = new Vector3f(this.driveTo).sub(this.center).div(0.04F).sub(this.velocity);
         change.y = Math.min(0.0F, change.y);
         if (change.length() > most) {
            change.normalize(most);
         }

         this.velocity.add(change);
         if (!turning) {
            if (this.upright) {
               this.rotation.set(this.rest);
               this.spin.zero();
               this.refresh();
            }
         } else {
            Quaternionf delta = new Quaternionf(this.driveTurnTo).mul(new Quaternionf(this.rotation).conjugate());
            if (delta.w() < 0.0F) {
               delta.set(-delta.x(), -delta.y(), -delta.z(), -delta.w());
            }

            float angle = 2.0F * (float)Math.acos(Math.min(1.0F, delta.w()));
            Vector3f axis = new Vector3f(delta.x(), delta.y(), delta.z());
            if (!(axis.length() < 1.0E-7F)) {
               if (this.inverseInertia.lengthSquared() <= 0.0F) {
                  this.rotation.set(new Quaternionf(this.rotation).slerp(this.driveTurnTo, Math.min(1.0F, h / 0.04F))).normalize();
                  this.restAt(this.rotation);
                  this.refresh();
               } else {
                  Vector3f turnChange = axis.normalize(angle / 0.04F).sub(this.spin);
                  Vector3f twist = this.inertiaTimes(turnChange);
                  float twistMost = PlacedPhysics.this.physics.handForce() * h * Math.max(0.5F, this.half.length());
                  if (twist.length() > twistMost) {
                     turnChange.mul(twistMost / twist.length());
                  }

                  this.spin.add(turnChange);
               }
            }
         }
      }

      private Vector3f inertiaTimes(Vector3f turning) {
         Quaternionf frame = this.frame();
         Vector3f local = new Quaternionf(frame).conjugate().transform(new Vector3f(turning));
         local.set(
            this.inverseInertia.x > 0.0F ? local.x / this.inverseInertia.x : 0.0F,
            this.inverseInertia.y > 0.0F ? local.y / this.inverseInertia.y : 0.0F,
            this.inverseInertia.z > 0.0F ? local.z / this.inverseInertia.z : 0.0F
         );
         return frame.transform(local);
      }

      boolean beyondOpenEdge() {
         return this.center.x < this.room.from().x() && this.room.open().contains(PlaceSurface.Side.RIGHT)
            || this.center.x > this.room.to().x() && this.room.open().contains(PlaceSurface.Side.LEFT)
            || this.center.z < this.room.from().y() && this.room.open().contains(PlaceSurface.Side.FRONT)
            || this.center.z > this.room.to().y() && this.room.open().contains(PlaceSurface.Side.BACK);
      }

      void place(Vector3f at) {
         this.center.set(at);
         this.previousCenter.set(this.center);
         this.previousRotation.set(this.rotation);
         this.driveFrom.set(this.center);
         this.driveTo.set(this.center);
         this.driveTurnFrom.set(this.rotation);
         this.driveTurnTo.set(this.rotation);
         this.velocity.zero();
         this.spin.zero();
         this.refresh();
      }

      void limitSpeed(float most) {
         float fastest = most / 0.008333334F;
         if (this.velocity.length() > fastest) {
            this.velocity.normalize(fastest);
         }

         float turning = this.spin.length() * this.half.length();
         if (turning > fastest) {
            this.spin.mul(fastest / turning);
         }
      }

      void shift(Vector3f by) {
         this.center.add(by);
         this.previousCenter.add(by);
         this.driveFrom.add(by);
         this.driveTo.add(by);
         this.refresh();
      }

      void sleep() {
         this.awake = false;
         this.velocity.zero();
         this.spin.zero();
         if (this.slept
            && !this.gripped
            && this.center.distance(this.sleptAt) < 0.05F
            && Math.abs(this.rotation.dot(this.sleptTurn)) > PlacedPhysics.SLEPT_TURN) {
            this.center.set(this.sleptAt);
            this.rotation.set(this.sleptTurn);
            this.refresh();
         }

         this.slept = true;
         this.sleptAt.set(this.center);
         this.sleptTurn.set(this.rotation);
         this.previousCenter.set(this.center);
         this.previousRotation.set(this.rotation);

         for (int k = 0; k < this.touchedCount; k++) {
            PlacedPhysics.Body other = this.touchedBody[k];
            this.touchedAt[k].set(other.center);
            this.touchedTurn[k].set(other.rotation);
         }
      }

      void touches(int index, PlacedPhysics.Body other) {
         for (int k = 0; k < this.touchedCount; k++) {
            if (this.touched[k] == index) {
               return;
            }
         }

         if (this.touchedCount < 6) {
            this.touched[this.touchedCount] = index;
            this.touchedBody[this.touchedCount] = other;
            this.touchedCount++;
         }
      }

      void integrate(float h) {
         this.previousCenter.set(this.center);
         this.previousRotation.set(this.rotation);
         this.velocity.y = this.velocity.y - PlacedPhysics.this.physics.gravity() * h;
         this.velocity.mul(1.0F / (1.0F + 0.1F * h));
         this.spin.mul(1.0F / (1.0F + 1.5F * h));
         if (this.upright && PlacedPhysics.this.physics.rock() > 0.0F) {
            Vector3f away = this.awayFromRest();
            this.spin.add(away.mul(-1600.0F * h)).fma(-40.0F * h, this.spin);
         }

         this.limit();
         this.center.fma(h, this.velocity);
         this.turnBy(this.spin, h);
         this.refresh();
      }

      private Vector3f awayFromRest() {
         Quaternionf away = new Quaternionf(this.rotation).mul(new Quaternionf(this.rest).conjugate());
         if (away.w() < 0.0F) {
            away.set(-away.x(), -away.y(), -away.z(), -away.w());
         }

         float angle = 2.0F * (float)Math.acos(Math.min(1.0F, away.w()));
         Vector3f axis = new Vector3f(away.x(), away.y(), away.z());
         float length = axis.length();
         return length < 1.0E-7F ? axis.zero() : axis.mul(angle / length);
      }

      void takeSpeed(float h) {
         this.velocity.set(this.center).sub(this.previousCenter).div(h);
         Quaternionf delta = new Quaternionf(this.rotation).mul(new Quaternionf(this.previousRotation).conjugate());
         if (delta.w() < 0.0F) {
            delta.set(-delta.x(), -delta.y(), -delta.z(), -delta.w());
         }

         this.spin.set(delta.x(), delta.y(), delta.z()).mul(2.0F / h);
      }

      void limit() {
         float most = PlacedPhysics.this.physics.maxSpeed();
         if (this.velocity.length() > most) {
            this.velocity.normalize(most);
         }

         float turning = this.spin.length() * Math.max(0.5F, this.half.length());
         if (turning > most) {
            this.spin.mul(most / turning);
         }

         if (this.upright && PlacedPhysics.this.physics.rock() > 0.0F) {
            Vector3f away = this.awayFromRest();
            float angle = away.length();
            float widest = (float)Math.toRadians(PlacedPhysics.this.physics.rock());
            if (angle > widest) {
               this.rotation.set(new Quaternionf(this.rest).slerp(this.rotation, widest / angle)).normalize();
               Vector3f axis = away.div(angle);
               float outwards = this.spin.dot(axis);
               if (outwards > 0.0F) {
                  this.spin.fma(-outwards, axis);
               }

               this.refresh();
            }
         }
      }

      void settle(float dt) {
         this.moved = true;
         this.freshFor += dt;
         this.armedFor += dt;
         if (this.armedFor > 1.0F) {
            this.armed = false;
         }

         if (!this.overlapping || this.freshFor > 0.3F) {
            this.fresh = false;
         }

         boolean inside = this.overlapping;
         this.overlapping = false;
         this.insideFor = inside ? this.insideFor + dt : 0.0F;
         float fastest = Math.max(this.velocity.length(), this.spin.length() * this.half.length());
         boolean slow = fastest * 0.008333334F < 0.004F;
         this.still = !this.gripped && slow ? this.still + dt : 0.0F;
         if (this.center.distance(this.windowAt) < 0.01F && Math.abs(this.rotation.dot(this.windowTurn)) > PlacedPhysics.WINDOW_TURN) {
            this.windowTime += dt;
         } else {
            this.windowAt.set(this.center);
            this.windowTurn.set(this.rotation);
            this.windowTime = 0.0F;
         }

         boolean resting = !this.gripped && (this.still >= 0.2F || this.windowTime >= 0.3F);
         if (inside && this.insideFor < 1.0F) {
            resting = false;
         }

         if (resting) {
            this.sleep();
            if (PlacedPhysics.this.physics.pileRides() && !this.onFloor && this.restingOn >= 0) {
               this.perched = true;
               this.supportSeen = false;
            }
         }
      }

      boolean overlaps(PlacedPhysics.Body other) {
         float reach = this.half.length() + other.half.length();
         return this.center.distanceSquared(other.center) < reach * reach;
      }

      ItemPose restingPose(int on) {
         boolean lyingBack = this.flat && this.lies(this.rest) && Math.abs(new Quaternionf(this.rotation).dot(this.rest)) > Math.cos(Math.toRadians(5.0) / 2.0);
         if (!this.upright && !lyingBack) {
            return this.pose(on);
         }

         Quaternionf drawn = new Quaternionf(this.rotation);
         this.rotation.set(this.rest);
         this.refresh();
         ItemPose pose = this.pose(on);
         this.rotation.set(drawn);
         this.refresh();
         return pose;
      }

      ItemPose pose(int on) {
         float lowest = Float.MAX_VALUE;

         for (Vector3f point : this.points) {
            lowest = Math.min(lowest, point.y);
         }

         lowest = Math.max(lowest, this.room.height());
         return new ItemPose(
            this.center.x, lowest, this.center.z, Math.max(0.0F, this.center.y - lowest), new Quaternionf(this.rotation), this.scale, on, this.wanted
         );
      }
   }

   private static final class Contact {
      PlacedPhysics.Body a;
      int ai;
      PlacedPhysics.Body b;
      int bi;
      final Vector3f anchorA = new Vector3f();
      final Vector3f anchorB = new Vector3f();
      final Vector3f normal = new Vector3f();
      float normalSpeedBefore;
      float lambda;
      boolean slippery;
      float shareA = 1.0F;
      float shareB = 1.0F;
      float height;
      float outDone;
      PlacedPhysics.Contact lead = this;

      void set(PlacedPhysics.Body a, int ai, PlacedPhysics.Body b, int bi, float nx, float ny, float nz) {
         this.slippery = false;
         this.a = a;
         this.ai = ai;
         this.b = b;
         this.bi = bi;
         this.normal.set(nx, ny, nz);
         this.lambda = 0.0F;
         this.shareA = 1.0F;
         this.shareB = 1.0F;
         this.lead = this;
      }
   }

   private record Echo(ItemPose pose, long until) {
   }

   public record Ground(float top, int index) {
   }

   public interface Host {
      ItemStack stack(int var1);

      PlacedPhysics.Solid solid(int var1);

      ItemPose pose(int var1);

      void setPose(int var1, ItemPose var2);

      SlotRef slot(int var1);

      PlaceSurface surfaceOf(ItemPose var1);

      boolean surfaceMoved(int var1);

      boolean focused();

      void perform(StationAction var1);

      void hideWhileTaken(int var1, long var2);

      default void landed(int index, float speed, float mass, boolean flat) {
      }

      default void settled(int index, int under, float speed, float mass, boolean flat) {
      }

      default void impact(int index, int other, float speed, float mass, Vector3fc point) {
      }

      default float impactMinSpeed() {
         return Float.POSITIVE_INFINITY;
      }

      default void fellOff(int index) {
      }

      default long millis() {
         return System.currentTimeMillis();
      }
   }

   public record Solid(Vector3fc hitHalf, Quaternionfc hitTurn, float unit, boolean flat) {
      public Vector3f half(float size) {
         return new Vector3f(this.hitHalf).mul(size * this.unit);
      }
   }
}
