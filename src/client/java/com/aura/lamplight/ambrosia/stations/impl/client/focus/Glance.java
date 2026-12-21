package com.aura.lamplight.ambrosia.stations.impl.client.focus;

import com.aura.lamplight.ambrosia.stations.api.scene.CameraGlance;
import com.aura.lamplight.ambrosia.stations.api.scene.InventoryDrawer;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.item.ItemStack;

final class Glance {
   private static final float SMOOTH_PART = 0.3F;
   private static final float SETTLED = 0.002F;
   private CameraGlance shot;
   private CameraGlance next;
   private boolean out;
   private float amount;
   private float speed;
   private float resting;
   private final Set<String> spent = new HashSet<>();
   private boolean fresh = true;
   private ItemStack held = ItemStack.EMPTY;

   void advance(float dt) {
      if (!this.out && this.next != null && this.amount <= 0.0F) {
         this.shot = this.next;
         this.next = null;
         this.out = true;
      }

      if (this.shot != null) {
         float goal = this.out ? 1.0F : 0.0F;
         float smooth = this.shot.time() * 0.3F;
         if (smooth <= 0.0F) {
            this.amount = goal;
            this.speed = 0.0F;
         } else {
            float omega = 2.0F / smooth;
            float x = omega * dt;
            float decay = 1.0F / (1.0F + x + 0.48F * x * x + 0.235F * x * x * x);
            float change = this.amount - goal;
            float temp = (this.speed + omega * change) * dt;
            this.speed = (this.speed - omega * temp) * decay;
            this.amount = goal + (change + temp) * decay;
         }

         if (!(this.amount <= 0.0F) && !(this.amount >= 1.0F)) {
            if (Math.abs(goal - this.amount) < 0.002F && Math.abs(this.speed) < 0.020000001F) {
               this.amount = goal;
               this.speed = 0.0F;
            }
         } else {
            this.amount = this.amount <= 0.0F ? 0.0F : 1.0F;
            this.speed = 0.0F;
         }

         if (!this.out && this.amount <= 0.0F && this.next == null) {
            this.shot = null;
         }
      }
   }

   void watch(List<CameraGlance> glances, float u, float v, float dt, boolean free, ItemStack stack) {
      boolean took = this.took(stack);
      if (this.fresh) {
         this.fresh = false;
         this.spendStrips(glances, u, v);
      }

      CameraGlance current = this.current();
      if (current != null) {
         if (took && current.backOnTake()) {
            this.back(glances, u, v);
         } else if (free && inBackStrip(current, u, v)) {
            this.rest(dt, current.delay(), () -> this.back(glances, u, v));
         } else {
            this.resting = 0.0F;
         }
      } else {
         this.spent.removeIf(id -> glances.stream().noneMatch(glancex -> glancex.id().equals(id) && inStrip(glancex, u, v)));
         CameraGlance reached = null;

         for (CameraGlance glance : glances) {
            if (inStrip(glance, u, v) && !this.spent.contains(glance.id())) {
               reached = glance;
               break;
            }
         }

         if (reached != null && free) {
            CameraGlance glance = reached;
            this.rest(dt, glance.delay(), () -> this.lookAt(glance));
         } else {
            this.resting = 0.0F;
         }
      }
   }

   private void rest(float dt, float delay, Runnable then) {
      this.resting += dt;
      if (this.resting >= delay) {
         this.resting = 0.0F;
         then.run();
      }
   }

   private boolean took(ItemStack stack) {
      boolean took = !stack.isEmpty()
         && (this.held.isEmpty() || !ItemStack.isSameItemSameComponents(this.held, stack) || stack.getCount() > this.held.getCount());
      this.held = stack.copy();
      return took;
   }

   private void back(List<CameraGlance> glances, float u, float v) {
      this.lookBack();
      this.spendStrips(glances, u, v);
   }

   private void spendStrips(List<CameraGlance> glances, float u, float v) {
      for (CameraGlance glance : glances) {
         if (inStrip(glance, u, v)) {
            this.spent.add(glance.id());
         }
      }
   }

   private static boolean inStrip(CameraGlance glance, float u, float v) {
      return glance.edge().isPresent() && atEdge(glance.edge().get(), glance.zone(), u, v);
   }

   private static boolean inBackStrip(CameraGlance glance, float u, float v) {
      return glance.edge().isPresent() && glance.backZone() > 0.0F && atEdge(opposite(glance.edge().get()), glance.backZone(), u, v);
   }

   private static boolean atEdge(InventoryDrawer.Side edge, float zone, float u, float v) {
      return distance(edge, u, v) <= zone;
   }

   static float distance(InventoryDrawer.Side edge, float u, float v) {
      return switch (edge) {
         case LEFT -> u;
         case RIGHT -> 1.0F - u;
         case TOP -> v;
         case BOTTOM -> 1.0F - v;
      };
   }

   static InventoryDrawer.Side opposite(InventoryDrawer.Side edge) {
      return switch (edge) {
         case LEFT -> InventoryDrawer.Side.RIGHT;
         case RIGHT -> InventoryDrawer.Side.LEFT;
         case TOP -> InventoryDrawer.Side.BOTTOM;
         case BOTTOM -> InventoryDrawer.Side.TOP;
      };
   }

   void lookAt(CameraGlance glance) {
      this.resting = 0.0F;
      if (this.shot != null && !this.shot.id().equals(glance.id())) {
         this.next = glance;
         this.out = false;
      } else {
         this.shot = glance;
         this.next = null;
         this.out = true;
      }
   }

   void lookBack() {
      this.resting = 0.0F;
      this.next = null;
      this.out = false;
   }

   CameraGlance current() {
      return this.next != null ? this.next : (this.out ? this.shot : null);
   }

   CameraGlance shot() {
      return this.shot;
   }

   float amount() {
      return this.shot == null ? 0.0F : this.amount;
   }

   void reset() {
      this.shot = null;
      this.next = null;
      this.out = false;
      this.amount = 0.0F;
      this.speed = 0.0F;
      this.resting = 0.0F;
      this.spent.clear();
      this.fresh = true;
      this.held = ItemStack.EMPTY;
   }
}
