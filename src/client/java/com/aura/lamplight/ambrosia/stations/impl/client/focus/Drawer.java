package com.aura.lamplight.ambrosia.stations.impl.client.focus;

import com.aura.lamplight.ambrosia.stations.api.scene.InventoryDrawer;
import com.aura.lamplight.ambrosia.stations.impl.client.anim.Easing;

final class Drawer {
   private float amount;
   private float resting;
   private float away;
   private boolean open;
   private boolean pinned;

   void update(InventoryDrawer config, float dt, boolean inside, boolean blocked) {
      if (!this.pinned && !config.alwaysOpen()) {
         if (inside && (this.open || !blocked)) {
            this.away = 0.0F;
            this.resting += dt;
            if (this.resting >= config.openDelay()) {
               this.open = true;
            }
         } else {
            this.resting = 0.0F;
            if (this.open) {
               this.away += dt;
               if (this.away >= config.closeDelay()) {
                  this.open = false;
                  this.away = 0.0F;
               }
            }
         }
      } else {
         this.open = true;
      }

      float target = this.open ? 1.0F : 0.0F;
      float step = config.slideTime() <= 0.0F ? 1.0F : dt / config.slideTime();
      this.amount = this.amount + Math.signum(target - this.amount) * Math.min(Math.abs(target - this.amount), step);
   }

   float shown() {
      return Easing.outCubic(this.amount);
   }

   boolean isOpen() {
      return this.open;
   }

   boolean isPinned() {
      return this.pinned;
   }

   void togglePin() {
      this.setPinned(!this.pinned);
   }

   void setPinned(boolean value) {
      this.pinned = value;
      if (value) {
         this.open = true;
      }

      this.away = 0.0F;
   }

   void reset() {
      this.amount = 0.0F;
      this.resting = 0.0F;
      this.away = 0.0F;
      this.open = false;
      this.pinned = false;
   }
}
