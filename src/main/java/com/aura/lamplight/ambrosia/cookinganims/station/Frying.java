package com.aura.lamplight.ambrosia.cookinganims.station;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

public final class Frying {
   private static final int STEPS = 16;
   private float down;
   private float up;
   private int batch;
   private boolean byHand;
   private boolean ready;
   private UUID cook;
   private long turnedAt = -4611686018427387904L;
   private int sent = -1;

   public float down() {
      return this.down;
   }

   public float up() {
      return this.up;
   }

   public int batch() {
      return this.batch;
   }

   public boolean byHand() {
      return this.byHand;
   }

   public boolean ready() {
      return this.ready;
   }

   public boolean waits() {
      return this.byHand && this.down >= 1.0F && this.up < 1.0F;
   }

   UUID cook() {
      return this.cook;
   }

   long turnedAt() {
      return this.turnedAt;
   }

   void byHand(UUID cook) {
      this.byHand = true;
      if (cook != null) {
         this.cook = cook;
      }
   }

   public void farmersDelightsWay() {
      this.byHand = false;
      this.ready = false;
      this.reset();
   }

   void reset() {
      this.down = 0.0F;
      this.up = 0.0F;
      this.batch = 0;
   }

   void serve() {
      this.reset();
      this.ready = true;
   }

   void fry(float amount) {
      this.down = Math.min(1.0F, this.down + amount);
   }

   void fryThrough(float amount) {
      this.down = Math.min(1.0F, this.down + amount);
      this.up = this.down;
   }

   void turn(long now) {
      float was = this.down;
      this.down = this.up;
      this.up = was;
      this.turnedAt = now;
   }

   void batch(int batch) {
      if (this.batch > 0 && batch > 0 && batch != this.batch) {
         float scale = (float)Math.sqrt((float)this.batch / batch);
         this.down = Math.min(1.0F, this.down * scale);
         this.up = Math.min(1.0F, this.up * scale);
      }

      this.batch = batch;
   }

   boolean dueToSend() {
      int now = this.state();
      if (now == this.sent) {
         return false;
      }

      this.sent = now;
      return true;
   }

   private int state() {
      int steps = Mth.floor(this.down * 16.0F) * 17 + Mth.floor(this.up * 16.0F);
      return ((steps * 31 + this.batch) * 2 + (this.byHand ? 1 : 0)) * 2 + (this.ready ? 1 : 0);
   }

   public void save(CompoundTag tag) {
      if (this.byHand || this.ready || this.down > 0.0F || this.up > 0.0F) {
         tag.putBoolean("by_hand", this.byHand);
         tag.putBoolean("ready", this.ready);
         tag.putFloat("down", this.down);
         tag.putFloat("up", this.up);
         tag.putInt("batch", this.batch);
      }
   }

   public void load(CompoundTag tag) {
      this.byHand = tag.getBooleanOr("by_hand", false);
      this.ready = tag.getBooleanOr("ready", false);
      this.down = tag.getFloatOr("down", 0.0F);
      this.up = tag.getFloatOr("up", 0.0F);
      this.batch = tag.getIntOr("batch", 0);
   }
}
