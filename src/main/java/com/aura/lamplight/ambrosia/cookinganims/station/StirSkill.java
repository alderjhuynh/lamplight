package com.aura.lamplight.ambrosia.cookinganims.station;

import com.aura.lamplight.ambrosia.cookinganims.Clamp;
import net.minecraft.util.Mth;

public final class StirSkill {
   public static final float MOST = 3.0F;
   private static final float RISE = 0.75F;
   private static final float FALL = 0.5F;
   private static final float DRAIN = 0.75F;
   private static final int GRACE = 10;
   private static final int WINDOW = 5;
   private static final int BREAK = 12;
   private static final float SLACK = 10.0F;
   private static final float NARROW = 0.3F;
   private static final float WIDE = 0.7F;
   private static final float SLOWEST = 1.2F;
   private static final float SLOW = 3.0F;
   private static final float FAST = 13.0F;
   private static final float FASTEST = 22.0F;
   private static final float ENOUGH = 0.8F;
   private float stars;
   private int open = 1;
   private long settled;
   private long lastMove = -4611686018427387904L;
   private float lastX;
   private float lastZ;
   private double windowStart;
   private double lastAt = Double.NaN;
   private double lastAtRaw;
   private long lastAtServer;
   private double allowance;
   private float turned;
   private float wideness;
   private int steps;
   private boolean shook;
   private float way;
   private float pace = Float.NaN;

   public float stars(long now) {
      long idle = now - Math.max(this.lastMove + 10L, this.settled);
      return idle > 0L ? Math.max(0.0F, this.stars - 0.75F * (float)idle / 20.0F) : this.stars;
   }

   public int grade(long now) {
      return Mth.floor(this.stars(now) + 1.0E-4F);
   }

   public void move(long now, float x, float z, boolean cooking, int open) {
      this.move(now, Float.NaN, x, z, cooking, open);
   }

   public void move(long now, float at, float x, float z, boolean cooking, int open) {
      double clock;
      if (!Float.isNaN(at) && !Double.isNaN(this.lastAt) && now - this.lastMove <= 12L) {
         if (now != this.lastAtServer) {
            this.allowance = (float)(now - this.lastAtServer) + 10.0F;
         }

         double step = Clamp.clamp(at - this.lastAtRaw, 0.0, this.allowance);
         this.allowance -= step;
         clock = this.lastAt + step;
      } else {
         clock = Double.isNaN(this.lastAt) ? now : this.lastAt + (now - this.lastAtServer);
         this.allowance = 10.0;
      }

      this.lastAtRaw = Float.isNaN(at) ? clock : at;
      this.lastAt = clock;
      this.lastAtServer = now;
      this.open = open;
      this.stars = Math.min(open, this.stars(now));
      this.settled = now;
      if (now - this.lastMove > 12L) {
         this.startStroke(clock);
         this.pace = Float.NaN;
      } else {
         float radius = Math.min((float)Math.hypot(x, z), (float)Math.hypot(this.lastX, this.lastZ));
         if (radius > 0.15F) {
            float step = Mth.wrapDegrees((float)(Math.atan2(z, x) - Math.atan2(this.lastZ, this.lastX)) * (180.0F / (float)Math.PI))
               * (float) (Math.PI / 180.0);
            if (Math.abs(step) > 0.05F && Math.abs(this.turned) > 0.05F && Math.signum(step) != Math.signum(this.turned)) {
               this.shook = true;
            }

            this.turned += step;
         }

         this.wideness = this.wideness + Clamp.clamp((radius - 0.3F) / 0.39999998F, 0.0F, 1.0F);
         this.steps++;
         if (clock - this.windowStart >= 5.0) {
            this.judge(clock, cooking);
         }
      }

      this.lastMove = now;
      this.lastX = x;
      this.lastZ = z;
   }

   private void judge(double now, boolean cooking) {
      float seconds = (float)(now - this.windowStart) / 20.0F;
      float speed = Math.abs(this.turned) / seconds;
      float pacing = speed < 3.0F ? (speed - 1.2F) / 1.8F : (22.0F - speed) / 9.0F;
      float change = !Float.isNaN(this.pace) && !(speed <= 0.0F) ? Math.abs((float)Math.log(speed / this.pace)) : 0.0F;
      float steady = 1.0F - Math.max(0.0F, change - 0.2F) / 0.9F;
      boolean oneWay = !this.shook && (this.way == 0.0F || Math.signum(this.turned) == this.way);
      float quality = oneWay ? Clamp.clamp(pacing, 0.0F, 1.0F) * Clamp.clamp(steady, 0.0F, 1.0F) * this.wideness / this.steps : 0.0F;
      if (cooking) {
         float worth = Math.min(this.open, 3.0F * Math.min(1.0F, quality / 0.8F));
         this.stars = worth > this.stars ? Math.min(worth, this.stars + 0.75F * seconds) : Math.max(worth, this.stars - 0.5F * seconds);
      }

      if (Math.abs(this.turned) > 0.1F) {
         this.way = Math.signum(this.turned);
      }

      this.pace = Float.isNaN(this.pace) ? speed : Mth.lerp(0.4F, this.pace, speed);
      this.startStroke(now);
   }

   private void startStroke(double now) {
      this.windowStart = now;
      this.turned = 0.0F;
      this.wideness = 0.0F;
      this.steps = 0;
      this.shook = false;
   }
}
