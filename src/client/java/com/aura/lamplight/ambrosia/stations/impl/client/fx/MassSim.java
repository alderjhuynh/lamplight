package com.aura.lamplight.ambrosia.stations.impl.client.fx;

import java.util.Arrays;

public final class MassSim {
   static final int CELLS = 48;
   static final float SPAN = 1.5F;
   private static final float STEP = 0.016666668F;
   private static final int MAX_STEPS = 4;
   private static final float FLOW_RUNNY = 0.12F;
   private static final float FLOW_FIRM = 0.025F;
   private static final float HOLDS_STEEPEST = 2.2F;
   private static final float DEPTH = 0.3F;
   private static final float RIDGE_REACH = 0.8F;
   private static final float HIGHEST = 1.3F;
   private static final float TO_SIDES = 1.0F;
   private static final float AHEAD = 0.45F;
   private static final float ALL_ROUND = 0.2F;
   private static final float STROKE_GAP = 0.2F;
   private static final float STROKE_JUMP = 4.0F;
   private static final float ASLEEP = 1.0E-4F;
   private static final float WORKED_FOR = 0.3F;
   private static final float SETTLE_RUNNY = 0.8F;
   private static final float SETTLE_FIRM = 2.5F;
   private static final float MASK_TURN = 0.02F;
   private final float[] heights = new float[2304];
   private final float[] moves = new float[2304];
   private final boolean[] inside = new boolean[2304];
   private float maskTurn = Float.NaN;
   private boolean maskRound;
   private boolean round;
   private float width = 10.0F;
   private float cellPixels = this.width * 1.5F / 48.0F;
   private float firmness = 0.5F;
   private boolean flowing;
   private boolean shaped;
   private float stepDebt;
   private float clock;
   private float lastX = Float.NaN;
   private float lastZ;
   private float lastClock;

   public void update(float dt, float turned, float width, boolean round, float firmness) {
      this.clock += dt;
      this.width = Math.max(0.5F, width);
      this.cellPixels = this.width * 1.5F / 48.0F;
      this.round = round;
      if (firmness < this.firmness - 0.01F) {
         this.flowing = this.shaped;
      }

      this.firmness = firmness;
      boolean worked = this.shaped && !Float.isNaN(this.lastX) && this.clock - this.lastClock < 0.3F;
      if (this.flowing || worked) {
         this.mask(turned);
         if (worked) {
            float firm = Math.max(0.0F, Math.min(1.0F, firmness));
            float keep = (float)Math.exp(-dt / (0.8F + 1.7F * firm));

            for (int i = 0; i < this.heights.length; i++) {
               this.heights[i] = this.heights[i] * keep;
            }

            this.flowing = true;
         }

         this.stepDebt = Math.min(this.stepDebt + dt, 0.06666667F);

         while (this.stepDebt >= 0.016666668F && this.flowing) {
            this.stepDebt -= 0.016666668F;
            this.flow();
         }
      }
   }

   public float volume() {
      float sum = 0.0F;

      for (float height : this.heights) {
         sum += height;
      }

      return sum;
   }

   public boolean isShaped() {
      return this.shaped;
   }

   public void clear() {
      Arrays.fill(this.heights, 0.0F);
      this.shaped = false;
      this.flowing = false;
      this.lastX = Float.NaN;
   }

   public void push(float u, float v, float width, float strength, float turned) {
      float cos = (float)Math.cos(turned);
      float sin = (float)Math.sin(turned);
      this.mask(turned);
      float x = u - 0.5F;
      float z = v - 0.5F;
      float cx = cell(x * cos + z * sin);
      float cz = cell(z * cos - x * sin);
      float radius = Math.max(1.0F, width * 0.5F / 1.5F * 48.0F);
      float depth = strength * 0.3F * width * this.width;
      float dirX = 0.0F;
      float dirZ = 0.0F;
      boolean moving = false;
      if (!Float.isNaN(this.lastX) && this.clock - this.lastClock < 0.2F) {
         float dx = cx - this.lastX;
         float dz = cz - this.lastZ;
         float went = (float)Math.sqrt(dx * dx + dz * dz);
         if (went > 0.05F && went < 4.0F * radius) {
            dirX = dx / went;
            dirZ = dz / went;
            moving = true;
         }
      }

      this.lastX = cx;
      this.lastZ = cz;
      this.lastClock = this.clock;
      float reach = radius * 1.8F;
      int row0 = Math.max(0, (int)Math.floor(cz - reach));
      int row1 = Math.min(47, (int)Math.ceil(cz + reach));
      int column0 = Math.max(0, (int)Math.floor(cx - reach));
      int column1 = Math.min(47, (int)Math.ceil(cx + reach));
      float taken = 0.0F;

      for (int row = row0; row <= row1; row++) {
         for (int column = column0; column <= column1; column++) {
            int at = row * 48 + column;
            if (this.inside[at]) {
               float dx = column - cx;
               float dz = row - cz;
               float near = (dx * dx + dz * dz) / (radius * radius);
               if (near < 1.0F) {
                  float floor = -depth * (float)Math.sqrt(1.0F - near);
                  if (this.heights[at] > floor) {
                     taken += this.heights[at] - floor;
                     this.heights[at] = floor;
                  }
               }
            }
         }
      }

      if (!(taken <= 0.0F)) {
         float peak = radius * 1.28F;
         float spread = radius * 0.8F * 0.65F;
         float total = 0.0F;

         for (int pass = 0; pass < 2; pass++) {
            for (int row = row0; row <= row1; row++) {
               for (int column = column0; column <= column1; column++) {
                  int at = row * 48 + column;
                  if (this.inside[at]) {
                     float dx = column - cx;
                     float dz = row - cz;
                     float apart = (float)Math.sqrt(dx * dx + dz * dz);
                     if (!(apart < radius) && !(apart > reach)) {
                        float weight = Math.max(0.0F, 1.0F - Math.abs(apart - peak) / spread);
                        if (moving) {
                           float along = (dx * dirX + dz * dirZ) / apart;
                           weight *= 0.2F + 1.0F * (1.0F - along * along) + 0.45F * Math.max(0.0F, along) - 0.2F * Math.max(0.0F, -along);
                        }

                        if (pass == 0) {
                           total += weight;
                        } else if (weight > 0.0F) {
                           this.heights[at] = Math.min(1.3F, this.heights[at] + taken * weight / total);
                        }
                     }
                  }
               }
            }

            if (total <= 0.0F) {
               break;
            }
         }

         this.shaped = true;
         this.flowing = true;
      }
   }

   public void mound(float u, float v, float radius, float height, float turned) {
      float cos = (float)Math.cos(turned);
      float sin = (float)Math.sin(turned);
      this.mask(turned);
      float x = u - 0.5F;
      float z = v - 0.5F;
      float cx = cell(x * cos + z * sin);
      float cz = cell(z * cos - x * sin);
      float cells = Math.max(0.8F, radius / 1.5F * 48.0F);
      int row0 = Math.max(0, (int)Math.floor(cz - cells));
      int row1 = Math.min(47, (int)Math.ceil(cz + cells));
      int column0 = Math.max(0, (int)Math.floor(cx - cells));
      int column1 = Math.min(47, (int)Math.ceil(cx + cells));

      for (int row = row0; row <= row1; row++) {
         for (int column = column0; column <= column1; column++) {
            int at = row * 48 + column;
            float dx = column - cx;
            float dz = row - cz;
            float near = 1.0F - (dx * dx + dz * dz) / (cells * cells);
            if (this.inside[at] && near > 0.0F) {
               this.heights[at] = Math.min(2.6F, this.heights[at] + height * near * near);
            }
         }
      }

      this.shaped = true;
      this.flowing = true;
   }

   public float height(float x, float z, float cos, float sin) {
      float fx = cell(x * cos + z * sin);
      float fz = cell(z * cos - x * sin);
      int column = (int)Math.floor(fx);
      int row = (int)Math.floor(fz);
      if (column >= 0 && row >= 0 && column < 47 && row < 47) {
         float tx = fx - column;
         float tz = fz - row;
         int at = row * 48 + column;
         float near = this.heights[at] + (this.heights[at + 1] - this.heights[at]) * tx;
         float far = this.heights[at + 48] + (this.heights[at + 48 + 1] - this.heights[at + 48]) * tx;
         return near + (far - near) * tz;
      } else {
         return 0.0F;
      }
   }

   private static float cell(float fromMiddle) {
      return (fromMiddle / 1.5F + 0.5F) * 48.0F - 0.5F;
   }

   private void mask(float turned) {
      if (!(Math.abs(turned - this.maskTurn) < 0.02F) || this.maskRound != this.round) {
         this.maskTurn = turned;
         this.maskRound = this.round;
         float cos = (float)Math.cos(turned);
         float sin = (float)Math.sin(turned);

         for (int row = 0; row < 48; row++) {
            float fz = ((row + 0.5F) / 48.0F - 0.5F) * 1.5F;

            for (int column = 0; column < 48; column++) {
               float fx = ((column + 0.5F) / 48.0F - 0.5F) * 1.5F;
               float x = fx * cos - fz * sin;
               float z = fz * cos + fx * sin;
               this.inside[row * 48 + column] = this.round ? x * x + z * z <= 0.25F : Math.abs(x) <= 0.5F && Math.abs(z) <= 0.5F;
            }
         }
      }
   }

   private void flow() {
      float firm = Math.max(0.0F, Math.min(1.0F, this.firmness));
      float holds = 2.2F * firm * (float)Math.sqrt(firm) * this.cellPixels;
      float share = 0.12F + -0.095F * firm;
      Arrays.fill(this.moves, 0.0F);
      float most = 0.0F;

      for (int row = 0; row < 48; row++) {
         for (int column = 0; column < 48; column++) {
            int at = row * 48 + column;
            if (this.inside[at]) {
               if (column + 1 < 48 && this.inside[at + 1]) {
                  most = Math.max(most, this.exchange(at, at + 1, holds, share));
               }

               if (row + 1 < 48 && this.inside[at + 48]) {
                  most = Math.max(most, this.exchange(at, at + 48, holds, share));
               }
            }
         }
      }

      for (int i = 0; i < this.heights.length; i++) {
         this.heights[i] = this.heights[i] + this.moves[i];
      }

      this.flowing = most > 1.0E-4F;
   }

   private float exchange(int one, int other, float holds, float share) {
      float difference = this.heights[one] - this.heights[other];
      float over = Math.abs(difference) - holds;
      if (over <= 0.0F) {
         return 0.0F;
      }

      float move = Math.copySign(over * share, difference);
      this.moves[one] = this.moves[one] - move;
      this.moves[other] = this.moves[other] + move;
      return Math.abs(move);
   }
}
