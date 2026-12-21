package com.aura.lamplight.ambrosia.stations.api.state;

import com.aura.lamplight.ambrosia.stations.impl.Clamp;

public record ControlSpec(boolean isButton, float min, float max, int steps, float initial, boolean isLocked) {
   public ControlSpec(boolean isButton, float min, float max, int steps, float initial, boolean isLocked) {
      if (max >= min && steps >= 0) {
         this.isButton = isButton;
         this.min = min;
         this.max = max;
         this.steps = steps;
         this.initial = initial;
         this.isLocked = isLocked;
      } else {
         throw new IllegalArgumentException("Bad control range " + min + ".." + max + " / " + steps);
      }
   }

   public static ControlSpec range(float min, float max, float initial) {
      return new ControlSpec(false, min, max, 0, initial, false);
   }

   public static ControlSpec stepped(float min, float max, int steps, float initial) {
      return new ControlSpec(false, min, max, steps, initial, false);
   }

   public static ControlSpec toggle(boolean initiallyOn) {
      return new ControlSpec(false, 0.0F, 1.0F, 1, initiallyOn ? 1.0F : 0.0F, false);
   }

   public static ControlSpec button() {
      return new ControlSpec(true, 0.0F, 0.0F, 0, 0.0F, false);
   }

   public ControlSpec locked() {
      return new ControlSpec(this.isButton, this.min, this.max, this.steps, this.initial, true);
   }

   public float sanitize(float value) {
      if (!Float.isFinite(value)) {
         return this.initial;
      }

      float clamped = Clamp.clamp(value, this.min, this.max);
      if (this.steps > 0 && this.max > this.min) {
         float step = (this.max - this.min) / this.steps;
         clamped = this.min + Math.round((clamped - this.min) / step) * step;
      }

      return clamped;
   }

   public float fraction(float value) {
      return this.max > this.min ? Clamp.clamp((value - this.min) / (this.max - this.min), 0.0F, 1.0F) : 0.0F;
   }

   public float valueAt(float fraction) {
      return this.sanitize(this.min + (this.max - this.min) * fraction);
   }
}
