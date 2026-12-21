package com.aura.lamplight.ambrosia.cookinganims.client;

import com.aura.lamplight.ambrosia.stations.api.client.StationsParticles;
import com.aura.lamplight.ambrosia.stations.api.client.NodeView;
import com.aura.lamplight.ambrosia.stations.api.client.StationView;
import com.aura.lamplight.ambrosia.stations.api.scene.Visual;
import com.aura.lamplight.ambrosia.cookinganims.Clamp;
import com.aura.lamplight.ambrosia.cookinganims.RecipeParts;
import java.util.List;
import java.util.Optional;
import java.util.function.DoubleSupplier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Vector3f;

final class KitchenMotions {
   private static final Vector3f ITEM_MIDDLE = new Vector3f(8.0F, 8.0F, 8.0F);
   private static final float LEAN = 16.0F;
   private static final float ITEM_DRAWN = 8.0F;
   private static final float LIP_X = -0.3F;
   private static final float LIP_Y = 0.36F;

   private KitchenMotions() {
   }

   static Vector3f tipped(float x, float y, float size, float tilt, float yaw) {
      Vector3f point = new Vector3f(x * size, y * size, 0.0F);
      point.rotateZ(tilt * (float) (Math.PI / 180.0));
      point.rotateX(0.27925268F);
      point.rotateY(yaw * (float) (Math.PI / 180.0));
      return point;
   }

   static void showItem(NodeView node, Item item, float size, int tint) {
      node.setShape(null, null);
      node.setVisual(Visual.ofItem(item).withAnchor(ITEM_MIDDLE));
      node.setTint(tint);
      node.scaleTo(size / 8.0F, 0.0F);
      node.setVisible(true);
   }

   static float smooth(float t) {
      t = Clamp.clamp(t, 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   static float out(float t) {
      t = Clamp.clamp(t, 0.0F, 1.0F);
      return 1.0F - (1.0F - t) * (1.0F - t);
   }

   static Optional<Item> containerOf(ItemStack stack) {
      Item container = RecipeParts.remainder(stack.getItem());
      return container != null && container != Items.AIR ? Optional.of(container) : Optional.empty();
   }

   static final class Crack extends KitchenMotions.Motion {
      private static final float ARRIVE = 0.3F;
      private static final float KNOCK_DOWN = 0.06F;
      private static final float KNOCK_UP = 0.1F;
      private static final float OVER_TIME = 0.14F;
      private static final float OPEN = 0.1F;
      private static final float FALL = 0.2F;
      private static final float SINK = 0.5F;
      private static final float KNOCK_DEPTH = 0.7F;
      private final NodeView egg;
      private final NodeView inside;
      private final Vector3f from;
      private final Vector3f rim;
      private final Vector3f over;
      private final DoubleSupplier landY;
      private final NodeView liquid;
      private final float size;
      private final float insideSize;
      private final boolean sinks;
      private Runnable onLanded = () -> {};
      private boolean knocked;
      private boolean opened;
      private boolean landed;
      private float insideTurn;

      Crack(
         NodeView egg,
         NodeView inside,
         ItemStack stack,
         Vector3f from,
         Vector3f rim,
         Vector3f onto,
         DoubleSupplier landY,
         NodeView liquid,
         float size,
         float insideSize,
         boolean sinks,
         float yaw
      ) {
         this.yaw = yaw;
         this.egg = egg;
         this.inside = inside;
         this.from = new Vector3f(from);
         this.size = size;
         this.insideSize = insideSize;
         this.rim = new Vector3f(rim).add(0.0F, size * 0.42F, 0.0F);
         this.over = new Vector3f(onto.x, (float)landY.getAsDouble() + 2.5F, onto.z);
         this.landY = landY;
         this.liquid = liquid;
         this.sinks = sinks;
         KitchenMotions.showItem(egg, stack.getItem(), size, -1);
         egg.scaleTo(size / 8.0F * 0.5F, 0.0F);
         this.placeEgg(this.from, 0.0F);
         inside.setVisible(false);
         ItemStack opened = KitchenLooks.opened(stack);
         ItemVoxels.icon(opened).ifPresent(icon -> {
            inside.setVisual(null);
            inside.setShape(ItemVoxels.build(icon, insideSize, List.of(), 0.0F), icon.sprite());
         });
         inside.setTint(-924392744);
      }

      KitchenMotions.Crack onLanded(Runnable run) {
         this.onLanded = run;
         return this;
      }

      static float landsBy() {
         return 0.90000004F;
      }

      KitchenMotions.Crack insideTurn(float degrees) {
         this.insideTurn = degrees;
         return this;
      }

      @Override
      boolean frame(StationView view, float dt) {
         this.age += dt;
         float t = this.age;
         Vector3f above = new Vector3f(this.rim).add(0.0F, 0.6F, 0.0F);
         if (t < 0.3F) {
            float k = KitchenMotions.smooth(t / 0.3F);
            this.placeEgg(new Vector3f(this.from).lerp(above, k).add(0.0F, 1.5F * Mth.sin(k * (float) Math.PI), 0.0F), -20.0F * k);
            this.egg.scaleTo(this.size / 8.0F * Mth.lerp(k, 0.5F, 1.0F), 0.0F);
            return true;
         }

         t -= 0.3F;
         if (t < 0.06F) {
            float k = t / 0.06F;
            this.placeEgg(new Vector3f(above).sub(0.0F, 0.81000006F * k * k, 0.0F), -20.0F);
            return true;
         }

         t -= 0.06F;
         if (!this.knocked) {
            this.knocked = true;
            KitchenLooks.crack(view, null, new Vector3f(this.rim).sub(0.0F, this.size * 0.42F, 0.0F));
            this.egg.shake(0.15F, 0.12F);
         }

         if (t < 0.1F) {
            this.placeEgg(new Vector3f(this.rim).add(0.0F, KitchenMotions.out(t / 0.1F) * 1.2F - 0.21000001F, 0.0F), -20.0F);
            return true;
         }

         t -= 0.1F;
         if (t < 0.14F) {
            Vector3f start = new Vector3f(this.rim).add(0.0F, 0.99F, 0.0F);
            this.placeEgg(start.lerp(this.over, KitchenMotions.smooth(t / 0.14F)), Mth.lerp(KitchenMotions.smooth(t / 0.14F), -20.0F, 0.0F));
            return true;
         }

         t -= 0.14F;
         if (!this.opened) {
            this.opened = true;
            view.spawnParticles(StationsParticles.DUST, this.over, new Vector3f(0.0F, 1.0F, 0.0F), 0.8F, 4, -1386056);
            this.inside.moveTo(this.over.x, this.over.y, this.over.z, 0.0F);
            this.inside.rotateTo(0.0F, this.insideTurn, 0.0F, 0.0F);
            this.inside.scaleTo(0.5F, 0.0F);
            this.inside.setVisible(true);
         }

         if (t < 0.1F) {
            this.egg.scaleTo(this.size / 8.0F * (1.0F - t / 0.1F), 0.0F);
            float k = t / 0.1F;
            this.inside.moveTo(this.over.x, this.over.y - 0.3F * k, this.over.z, 0.0F);
            this.inside.scaleTo(0.5F + 0.2F * k, 0.0F);
            return true;
         }

         this.egg.setVisible(false);
         t -= 0.1F;
         float surface = (float)this.landY.getAsDouble();
         if (t < 0.2F) {
            float k = t / 0.2F;
            this.inside.moveTo(this.over.x, Mth.lerp(k * k, this.over.y - 0.3F, surface), this.over.z, 0.0F);
            this.inside.scaleTo(0.7F + 0.3F * k, 0.0F);
            return true;
         }

         t -= 0.2F;
         if (!this.landed) {
            this.landed = true;
            this.inside.moveTo(this.over.x, surface, this.over.z, 0.0F);
            this.inside.scaleTo(1.0F, 0.0F);
            this.inside.shake(0.12F, 0.15F);
            if (this.liquid != null) {
               this.liquid.ripple(this.over.x, this.over.z, 0.35F);
               view.spawnParticles(StationsParticles.SPLASH, new Vector3f(this.over.x, surface, this.over.z), new Vector3f(0.0F, 6.0F, 0.0F), 0.5F, 3, -724764);
            }

            this.onLanded.run();
         }

         if (!this.sinks) {
            this.stop();
            return false;
         } else if (t < 0.5F) {
            float k = KitchenMotions.smooth(t / 0.5F);
            this.inside.moveTo(this.over.x, surface - 1.2F * k, this.over.z, 0.0F);
            this.inside.scaleTo(1.0F - k, 0.0F);
            return true;
         } else {
            this.stop();
            return false;
         }
      }

      private void placeEgg(Vector3f at, float angle) {
         this.egg.moveTo(at.x, at.y, at.z, 0.0F);
         this.egg.rotateTo(16.0F, this.yaw, angle, 0.0F);
      }

      @Override
      void stop() {
         this.egg.setVisible(false);
         this.inside.setVisible(false);
      }
   }

   static final class Dip extends KitchenMotions.Motion {
      private static final float DOWN = 0.14F;
      private static final float UP = 0.26F;
      private static final float HOLD = 0.08F;
      private static final float AWAY = 0.3F;
      private static final float DRIPS = 14.0F;
      private final NodeView node;
      private final Item filled;
      private final Vector3f at;
      private final Vector3f origin;
      private final Vector3f away;
      private final DoubleSupplier surface;
      private final NodeView liquid;
      private final float scale;
      private final float half;
      private final int drops;
      private final Runnable onDipped;
      private boolean dipped;
      private float drip;

      Dip(
         NodeView node,
         Item filled,
         Vector3f at,
         Vector3f origin,
         Vector3f away,
         DoubleSupplier surface,
         NodeView liquid,
         float scale,
         float size,
         int drops,
         Runnable onDipped
      ) {
         this.node = node;
         this.filled = filled;
         this.at = new Vector3f(at);
         this.origin = new Vector3f(origin);
         this.away = new Vector3f(away);
         this.surface = surface;
         this.liquid = liquid;
         this.scale = scale;
         this.half = size * 0.3F;
         this.drops = drops;
         this.onDipped = onDipped;
      }

      @Override
      boolean frame(StationView view, float dt) {
         this.age += dt;
         float t = this.age;
         float level = (float)this.surface.getAsDouble();
         float under = level - 0.4F;
         if (t < 0.14F) {
            float k = t / 0.14F;
            this.move(this.at.x, Mth.lerp(k * k, this.at.y, under), this.at.z);
            this.node.rotateTo(25.0F * k, 0.0F, 0.0F, 0.0F);
            return true;
         }

         t -= 0.14F;
         if (!this.dipped) {
            this.dipped = true;
            if (this.liquid != null) {
               this.liquid.ripple(this.at.x, this.at.z, 0.45F);
            }

            view.spawnParticles(StationsParticles.SPLASH, new Vector3f(this.at.x, level, this.at.z), new Vector3f(0.0F, 6.0F, 0.0F), 0.6F, 4, this.drops);
            this.node.setVisual(Visual.ofItem(this.filled).withAnchor(KitchenMotions.ITEM_MIDDLE));
            this.node.setTint(-1);
            this.onDipped.run();
         }

         float top = level + 3.0F;
         if (t < 0.33999997F) {
            float k = KitchenMotions.out(Math.min(1.0F, t / 0.26F));
            this.move(this.at.x, Mth.lerp(k, under, top), this.at.z);
            this.node.rotateTo(25.0F * (1.0F - k), 0.0F, 0.0F, 0.0F);
            this.dripping(view, dt, new Vector3f(this.at.x, Mth.lerp(k, under, top) - this.half, this.at.z));
            return true;
         }

         t -= 0.33999997F;
         if (t < 0.3F) {
            float k = KitchenMotions.smooth(t / 0.3F);
            Vector3f where = new Vector3f(this.at.x, top, this.at.z).lerp(this.away, k);
            this.move(where.x, where.y, where.z);
            this.node.scaleTo(this.scale * (1.0F - k), 0.0F);
            if (k < 0.4F) {
               this.dripping(view, dt, new Vector3f(where).sub(0.0F, this.half, 0.0F));
            }

            return true;
         } else {
            this.stop();
            return false;
         }
      }

      private void move(float x, float y, float z) {
         this.node.moveTo(x - this.origin.x, y - this.origin.y, z - this.origin.z, 0.0F);
      }

      private void dripping(StationView view, float dt, Vector3f from) {
         this.drip += dt * 14.0F;
         if (this.drip >= 1.0F) {
            view.spawnParticles(StationsParticles.DROPLET, from, new Vector3f(0.0F, -2.0F, 0.0F), 0.6F, (int)this.drip, this.drops);
            this.drip = this.drip - (int)this.drip;
         }
      }

      @Override
      void stop() {
         this.node.setVisible(false);
         this.node.rotateTo(0.0F, 0.0F, 0.0F, 0.0F);
         this.node.scaleTo(this.scale, 0.0F);
      }
   }

   abstract static class Motion {
      protected float age;
      protected float yaw;

      abstract boolean frame(StationView var1, float var2);

      abstract void stop();
   }

   static final class Pour extends KitchenMotions.Motion {
      private static final float ARRIVE = 0.3F;
      private static final float TIP = 0.2F;
      private static final float BUCKET_FLOW = 0.8F;
      private static final float BOTTLE_FLOW = 0.55F;
      private static final float BACK = 0.2F;
      private static final float AWAY = 0.3F;
      private static final float ARC = 2.0F;
      private static final float COCK = -12.0F;
      private static final float EMPTYING = 14.0F;
      private static final float OVER = 3.2F;
      private static final float THROW = 1.3F;
      private static final float FROM_SCALE = 0.5F;
      private final NodeView node;
      private final String key;
      private final ItemStack full;
      private final Vector3f from;
      private final Vector3f middle;
      private final DoubleSupplier landY;
      private final String liquidNode;
      private final float size;
      private final float tilt;
      private final float side;
      private final float lipX;
      private final float flow;
      private final float thick;
      private final int color;
      private Runnable onFlow = () -> {};
      private boolean flowing;
      private boolean emptied;

      Pour(NodeView node, String key, ItemStack full, Vector3f from, Vector3f onto, DoubleSupplier landY, String liquid, float size, float side, float yaw) {
         this.yaw = yaw;
         this.node = node;
         this.key = key;
         this.full = full.copy();
         this.from = new Vector3f(from);
         this.landY = landY;
         this.liquidNode = liquid;
         this.size = size;
         this.side = side;
         this.lipX = side * -0.3F;
         boolean bucket = isBucket(full);
         this.tilt = side * (bucket ? 105.0F : 125.0F);
         this.flow = bucket ? 0.8F : 0.55F;
         this.thick = bucket ? 1.0F : 0.45F;
         this.color = KitchenLooks.liquidColor(full);
         Vector3f lip = KitchenMotions.tipped(this.lipX, 0.36F, size, this.tilt, yaw);
         Vector3f out = this.outward(1.3F);
         this.middle = new Vector3f(onto.x - out.x - lip.x, (float)landY.getAsDouble() + 3.2F - lip.y, onto.z - out.z - lip.z);
         KitchenMotions.showItem(node, full.getItem(), size, -1);
         node.scaleTo(size / 8.0F * 0.5F, 0.0F);
         this.place(this.from, 0.0F);
      }

      KitchenMotions.Pour lipAtLeast(float y) {
         Vector3f lip = KitchenMotions.tipped(this.lipX, 0.36F, this.size, this.tilt, this.yaw);
         this.middle.y = Math.max(this.middle.y, y - lip.y);
         return this;
      }

      KitchenMotions.Pour onFlow(Runnable run) {
         this.onFlow = run;
         return this;
      }

      boolean hasFlowed() {
         return this.flowing;
      }

      float pouredBy() {
         return 0.5F + this.flow;
      }

      float flowTime() {
         return this.flow;
      }

      static float pouredBy(ItemStack full) {
         return 0.5F + (isBucket(full) ? 0.8F : 0.55F);
      }

      private static boolean isBucket(ItemStack full) {
         return KitchenMotions.containerOf(full).map(item -> item == Items.BUCKET).orElse(false);
      }

      @Override
      boolean frame(StationView view, float dt) {
         this.age += dt;
         float t = this.age;
         if (t < 0.3F) {
            float k = KitchenMotions.smooth(t / 0.3F);
            Vector3f at = new Vector3f(this.from).lerp(this.middle, k).add(0.0F, 2.0F * Mth.sin(k * (float) Math.PI), 0.0F);
            this.place(at, this.side * -12.0F * k);
            this.node.scaleTo(this.size / 8.0F * Mth.lerp(k, 0.5F, 1.0F), 0.0F);
            return true;
         }

         t -= 0.3F;
         if (t < 0.2F) {
            this.place(this.middle, Mth.lerp(KitchenMotions.smooth(t / 0.2F), this.side * -12.0F, this.tilt));
            return true;
         }

         t -= 0.2F;
         if (t < this.flow) {
            if (!this.flowing) {
               this.flowing = true;
               view.playSound(
                  KitchenMotions.containerOf(this.full).map(item -> item == Items.BUCKET).orElse(false) ? SoundEvents.BUCKET_EMPTY : SoundEvents.BOTTLE_EMPTY,
                  null,
                  0.45F,
                  1.0F
               );
               this.onFlow.run();
            }

            float k = t / this.flow;
            float angle = this.tilt + this.side * 14.0F * k + 2.0F * Mth.sin(this.age * 11.0F);
            this.place(this.middle, angle);
            float strength = this.thick * KitchenMotions.smooth(t / 0.08F) * (1.0F - 0.75F * KitchenMotions.smooth((k - 0.55F) / 0.45F));
            Vector3f lip = KitchenMotions.tipped(this.lipX, 0.36F, this.size, angle, this.yaw).add(this.middle);
            Vector3f out = this.outward(1.3F * (0.4F + 0.6F * strength / this.thick));
            view.pourStream(this.key, lip, new Vector3f(lip.x + out.x, (float)this.landY.getAsDouble(), lip.z + out.z), this.color, strength, this.liquidNode);
            return true;
         } else {
            t -= this.flow;
            if (!this.emptied) {
               this.emptied = true;
               Vector3f lip = KitchenMotions.tipped(this.lipX, 0.36F, this.size, this.tilt + this.side * 14.0F, this.yaw).add(this.middle);
               view.spawnParticles(StationsParticles.DROPLET, lip, new Vector3f(0.0F, -6.0F, 0.0F), 0.05F, 2, this.color);
               KitchenMotions.containerOf(this.full).ifPresent(container -> KitchenMotions.showItem(this.node, container, this.size, -1));
            }

            if (t < 0.2F) {
               this.place(
                  new Vector3f(this.middle).add(0.0F, KitchenMotions.smooth(t / 0.2F), 0.0F),
                  Mth.lerp(KitchenMotions.smooth(t / 0.2F), this.tilt + this.side * 14.0F, 0.0F)
               );
               return true;
            } else {
               t -= 0.2F;
               if (t < 0.3F) {
                  float k = KitchenMotions.smooth(t / 0.3F);
                  Vector3f lifted = new Vector3f(this.middle).add(0.0F, 1.0F, 0.0F);
                  Vector3f gone = new Vector3f(this.from).add(0.0F, 3.0F, 0.0F);
                  this.place(lifted.lerp(gone, k), 0.0F);
                  this.node.scaleTo(this.size / 8.0F * (1.0F - k), 0.0F);
                  return true;
               } else {
                  this.stop();
                  return false;
               }
            }
         }
      }

      private Vector3f outward(float amount) {
         return new Vector3f(-this.side * amount, 0.0F, 0.0F).rotateY(this.yaw * (float) (Math.PI / 180.0));
      }

      private void place(Vector3f at, float angle) {
         this.node.moveTo(at.x, at.y, at.z, 0.0F);
         this.node.rotateTo(16.0F, this.yaw, angle, 0.0F);
      }

      @Override
      void stop() {
         this.node.setVisible(false);
      }
   }

   static final class Shake extends KitchenMotions.Motion {
      private static final float ARRIVE = 0.3F;
      private static final float TURN = 0.18F;
      private static final float SHAKE = 0.6F;
      private static final float GONE = 0.15F;
      private static final float TILT = 140.0F;
      private static final float OVER = 3.5F;
      private static final float GRAINS = 70.0F;
      private static final float RINGS = 0.1F;
      private final NodeView node;
      private final ItemStack stack;
      private final Vector3f from;
      private final Vector3f middle;
      private final DoubleSupplier landY;
      private final NodeView liquid;
      private final float size;
      private final float tilt;
      private final int color;
      private float grains;
      private float rings;
      private boolean started;

      Shake(NodeView node, ItemStack stack, Vector3f from, Vector3f onto, DoubleSupplier landY, NodeView liquid, float size, float side, float yaw) {
         this.yaw = yaw;
         this.node = node;
         this.stack = stack.copy();
         this.from = new Vector3f(from);
         this.landY = landY;
         this.liquid = liquid;
         this.size = size;
         this.tilt = side * 140.0F;
         this.color = 0xFF000000 | FoodColors.main(stack);
         Vector3f mouth = KitchenMotions.tipped(0.0F, 0.36F, size, this.tilt, yaw);
         this.middle = new Vector3f(onto.x - mouth.x, (float)landY.getAsDouble() + 3.5F - mouth.y, onto.z - mouth.z);
         KitchenMotions.showItem(node, stack.getItem(), size, -1);
         this.place(this.from, 0.0F, 0.5F);
      }

      float doneBy() {
         return 1.23F;
      }

      @Override
      boolean frame(StationView view, float dt) {
         this.age += dt;
         float t = this.age;
         if (t < 0.3F) {
            float k = KitchenMotions.smooth(t / 0.3F);
            this.place(
               new Vector3f(this.from).lerp(this.middle, k).add(0.0F, 2.0F * Mth.sin(k * (float) Math.PI), 0.0F),
               -10.0F * Math.signum(this.tilt) * k,
               Mth.lerp(k, 0.5F, 1.0F)
            );
            return true;
         }

         t -= 0.3F;
         if (t < 0.18F) {
            this.place(this.middle, Mth.lerp(KitchenMotions.smooth(t / 0.18F), -10.0F * Math.signum(this.tilt), this.tilt), 1.0F);
            return true;
         }

         t -= 0.18F;
         if (t < 0.6F) {
            if (!this.started) {
               this.started = true;
               view.playSound(SoundEvents.BRUSH_SAND, null, 0.25F, 1.4F);
            }

            float k = t / 0.6F;
            float jerk = Mth.sin(t * 50.0F);
            this.place(new Vector3f(this.middle).add(0.15F * jerk, 0.25F * Math.abs(jerk), 0.0F), this.tilt + 9.0F * jerk, 1.0F - 0.45F * k);
            Vector3f mouth = KitchenMotions.tipped(0.0F, 0.36F, this.size * (1.0F - 0.45F * k), this.tilt, this.yaw).add(this.middle);
            this.grains += dt * 70.0F * (1.0F - 0.6F * k);
            if (this.grains >= 1.0F) {
               view.spawnParticles(CookingAnimsClient.GRAIN, mouth, new Vector3f(0.0F, -3.0F, 0.0F), 0.35F, (int)this.grains, this.color);
               this.grains = this.grains - (int)this.grains;
            }

            this.rings -= dt;
            if (this.rings <= 0.0F && this.liquid != null) {
               this.rings = 0.1F;
               this.liquid.ripple(mouth.x + (float)(Math.random() - 0.5), mouth.z + (float)(Math.random() - 0.5), 0.05F);
            }

            return true;
         } else {
            t -= 0.6F;
            if (t < 0.15F) {
               float k = KitchenMotions.smooth(t / 0.15F);
               this.place(new Vector3f(this.middle).add(0.0F, k, 0.0F), Mth.lerp(k, this.tilt, this.tilt * 0.7F), 0.55F * (1.0F - k));
               return true;
            } else {
               this.stop();
               return false;
            }
         }
      }

      private void place(Vector3f at, float angle, float scale) {
         this.node.moveTo(at.x, at.y, at.z, 0.0F);
         this.node.rotateTo(16.0F, this.yaw, angle, 0.0F);
         this.node.scaleTo(this.size / 8.0F * scale, 0.0F);
      }

      @Override
      void stop() {
         this.node.setVisible(false);
      }
   }
}
