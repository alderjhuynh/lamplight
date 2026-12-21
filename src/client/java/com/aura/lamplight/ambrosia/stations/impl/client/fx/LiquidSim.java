package com.aura.lamplight.ambrosia.stations.impl.client.fx;

import com.aura.lamplight.ambrosia.stations.api.client.LiquidLook;
import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import com.aura.lamplight.ambrosia.stations.api.scene.MassLook;
import com.aura.lamplight.ambrosia.stations.api.state.TankContents;
import com.aura.lamplight.ambrosia.stations.impl.client.anim.Easing;
import java.util.Arrays;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class LiquidSim {
   public static final int GRID = 12;
   private static final float STEP = 0.016666668F;
   private static final int MAX_STEPS = 3;
   private static final float WAVE = 0.19F;
   private static final float WAVE_DAMPING = 0.972F;
   private static final float SETTLE = 0.996F;
   private static final float ASLEEP = 0.004F;
   private static final float MAX_WAVE = 4.0F;
   private static final float GRAVITY = 900.0F;
   private static final float PITCH = 231.0F;
   private static final float ROCK_DAMPING = 0.13F;
   private static final float TURN_KICK = 0.55F;
   private static final float JOLT = 160.0F;
   private static final float JOLT_INTERVAL = 0.07F;
   public static final int WAKE_CELLS = 16;
   private static final float QUICK_FILL = 0.09F;
   private static final int SHEET_CELLS = 64;
   private static final float SHEET_SPAN = 1.5F;
   private static final float WAKE_WIDTH = 0.07F;
   private static final float WAKE_MIN_RADIUS = 2.7F;
   private static final float THICKENING = 0.12F;
   private static final float WAKE_FADE = 3.0F;
   private static final float WAKE_GONE = 0.01F;
   private static final float WAKE_BLUR_EVERY = 0.12F;
   private static final float WAKE_BLUR = 0.1F;
   private static final float WAKE_LIGHT_X = -0.6F;
   private static final float WAKE_LIGHT_Z = -0.8F;
   private static final float WAKE_SIDE = 1.1F;
   private static final float WAKE_DEPTH = 0.22F;
   private static final float WAKE_MAX_SHADE = 0.5F;
   private final Vector3f lastPos = new Vector3f();
   private final Vector3f lastVelocity = new Vector3f();
   private final Vector3f lastAxis = new Vector3f(0.0F, 1.0F, 0.0F);
   private final Vector3f slosh = new Vector3f();
   private final Vector3f sloshSpeed = new Vector3f();
   private boolean primed;
   private float[] heights;
   private float[] speeds;
   private boolean rippling;
   private float stepDebt;
   private float joltClock;
   private float boilDebt;
   private float fraction;
   private final float[] shownColor = new float[4];
   private boolean colorSet;
   private int colorOverride;
   private float edgeBoilWanted;
   private float edgeBoil;
   private float clock;
   private float[] sheet;
   private float[] spareSheet;
   private float[] wakeHeights;
   private float[] wakeShades;
   private boolean wakeShown;
   private float wakeLife = 2.5F;
   private float wakeContrast = 0.6F;
   private float wakeBlurClock;
   private float mottleWanted;
   private float mottle;
   private float held;
   private float filling = 0.09F;
   private float foamWanted;
   private float foam;
   private int foamColor = -1;
   private float current;
   private float turned;
   private TankContents contents;
   private LiquidLook look;
   private MassLook massLook;
   private boolean massRound;
   private float thicknessWanted = 1.0F;
   private float thickness = 1.0F;
   private MassSim mass;
   private float width = 10.0F;

   public void update(float dt, Matrix4f matrix, Box inner, TankContents contents, int capacity, float agitation) {
      this.update(dt, matrix, inner, contents, capacity <= 0 ? 0.0F : Math.min(1.0F, (float)contents.amount() / capacity), agitation);
   }

   public void update(float dt, Matrix4f matrix, Box inner, TankContents contents, float wanted, float agitation) {
      if (contents != this.contents) {
         this.contents = contents;
         if (!contents.isEmpty()) {
            this.look = LiquidRenderer.look(contents);
         }
      }

      this.width = Math.max(inner.to().x() - inner.from().x(), inner.to().z() - inner.from().z());
      if (this.primed && !(dt <= 0.0F)) {
         this.mottle = Easing.approach(this.mottle, this.mottleWanted, 0.3F, dt);
         this.foam = Easing.approach(this.foam, this.foamWanted, 0.8F, dt);
         this.edgeBoil = Easing.approach(this.edgeBoil, this.edgeBoilWanted, 0.5F, dt);
         this.clock += dt;
         this.turned = this.turned + this.current * dt;
         if (this.held > 0.0F) {
            this.held -= dt;
            wanted = this.fraction;
         }

         this.fraction = Easing.approach(this.fraction, wanted, this.filling, dt);
         if (Math.abs(this.fraction - wanted) < 5.0E-4F) {
            this.fraction = wanted;
            if (this.held <= 0.0F) {
               this.filling = 0.09F;
            }
         }

         if (this.look != null) {
            this.easeColor(this.shownTarget(), dt);
         }

         this.thickness = Easing.approach(this.thickness, this.thicknessWanted, 0.12F, dt);
         if (this.mass != null) {
            if (this.fraction < 0.002F) {
               this.mass.clear();
            }

            this.mass.update(dt, this.turned, this.width, this.massRound, this.massLook == null ? 0.0F : this.massLook.firmness() * this.thickness());
         }

         this.rock(dt, matrix, inner);
         this.boil(dt, agitation);
         this.updateWake(dt);
         if (this.rippling) {
            this.stepDebt = Math.min(this.stepDebt + dt, 0.050000004F);

            while (this.stepDebt >= 0.016666668F) {
               this.stepDebt -= 0.016666668F;
               this.step();
            }
         }
      } else {
         matrix.getTranslation(this.lastPos);
         matrix.transformDirection(this.lastAxis.set(0.0F, 1.0F, 0.0F)).normalize();
         this.lastVelocity.zero();
         this.fraction = wanted;
         this.thickness = this.thicknessWanted;
         if (this.look != null) {
            this.setColor(this.shownTarget());
         }

         this.primed = true;
      }
   }

   private void rock(float dt, Matrix4f matrix, Box inner) {
      Vector3f pos = matrix.getTranslation(new Vector3f());
      Vector3f velocity = new Vector3f(pos).sub(this.lastPos).div(dt);
      Vector3f acceleration = new Vector3f(velocity).sub(this.lastVelocity).div(dt);
      Vector3f axis = matrix.transformDirection(new Vector3f(0.0F, 1.0F, 0.0F)).normalize();
      float turnX = (axis.x - this.lastAxis.x) / dt;
      float turnZ = (axis.z - this.lastAxis.z) / dt;
      this.lastPos.set(pos);
      this.lastVelocity.set(velocity);
      this.lastAxis.set(axis);
      float scale = matrix.getScale(new Vector3f()).y;
      float width = Math.max(0.5F, Math.max(inner.to().x() - inner.from().x(), inner.to().z() - inner.from().z()) * scale);
      float depth = (inner.to().y() - inner.from().y()) * this.fraction * scale;
      float omega = (float)Math.sqrt(725.7079029792422 / width * Math.tanh(Math.PI * depth / width));
      omega = Math.max(6.0F, Math.min(24.0F, omega));
      float targetX = Math.max(-0.7F, Math.min(0.7F, acceleration.x / 900.0F));
      float targetZ = Math.max(-0.7F, Math.min(0.7F, acceleration.z / 900.0F));
      float rockDamping = 0.13F + 0.6F * this.viscosity();
      this.sloshSpeed.x = this.sloshSpeed.x
         + (omega * omega * (targetX - this.slosh.x) - 2.0F * rockDamping * omega * this.sloshSpeed.x + turnX * 0.55F * omega) * dt;
      this.sloshSpeed.z = this.sloshSpeed.z
         + (omega * omega * (targetZ - this.slosh.z) - 2.0F * rockDamping * omega * this.sloshSpeed.z + turnZ * 0.55F * omega) * dt;
      this.slosh.x = Math.max(-0.6F, Math.min(0.6F, this.slosh.x + this.sloshSpeed.x * dt));
      this.slosh.z = Math.max(-0.6F, Math.min(0.6F, this.slosh.z + this.sloshSpeed.z * dt));
      if (Math.abs(this.slosh.x) + Math.abs(this.slosh.z) + Math.abs(this.sloshSpeed.x) + Math.abs(this.sloshSpeed.z) < 0.001F) {
         this.slosh.zero();
         this.sloshSpeed.zero();
      }

      this.joltClock -= dt;
      float push = (float)Math.hypot(acceleration.x, acceleration.z);
      if (push > 160.0F && this.joltClock <= 0.0F && this.fraction > 0.0F) {
         this.joltClock = 0.07F;
         this.impulse(0.5F - 0.45F * acceleration.x / push, 0.5F + 0.45F * acceleration.z / push, Math.min(0.5F, push / 2400.0F));
      }
   }

   public void leaveWake(float u, float v) {
      this.leaveWake(u, v, 0.07F, 1.0F);
   }

   public void leaveWake(float u, float v, float width, float strength) {
      if (this.sheet == null) {
         this.sheet = new float[4096];
         this.spareSheet = new float[4096];
         this.wakeHeights = new float[324];
         this.wakeShades = new float[256];
      }

      float cos = (float)Math.cos(this.turned);
      float sin = (float)Math.sin(this.turned);
      float x = u - 0.5F;
      float z = v - 0.5F;
      float cx = sheetCell(x * cos + z * sin);
      float cz = sheetCell(z * cos - x * sin);
      float radius = Math.max(2.7F, width / 1.5F * 64.0F);
      int reach = (int)radius + 1;

      for (int row = Math.max(0, (int)cz - reach); row <= Math.min(63, (int)cz + reach); row++) {
         for (int column = Math.max(0, (int)cx - reach); column <= Math.min(63, (int)cx + reach); column++) {
            float dx = column + 0.5F - cx;
            float dz = row + 0.5F - cz;
            float near = 1.0F - (dx * dx + dz * dz) / (radius * radius);
            if (near > 0.0F) {
               int cell = row * 64 + column;
               this.sheet[cell] = Math.max(this.sheet[cell], strength * near);
            }
         }
      }

      this.wakeShown = true;
      if (this.mass != null && this.massLook != null && this.massLook.relief() > 0.0F) {
         this.mass.push(u, v, width, strength * this.massLook.relief(), this.turned);
      }
   }

   public void setMass(MassLook look, boolean round) {
      this.massLook = look;
      this.massRound = round;
      if (look != null && this.mass == null) {
         this.mass = new MassSim();
      }
   }

   public void setThickness(float amount) {
      this.thicknessWanted = Math.max(0.0F, Math.min(1.0F, amount));
   }

   public MassLook massLook() {
      return this.massLook;
   }

   public float thickness() {
      return this.massLook == null ? 0.0F : this.thickness;
   }

   public void mound(float u, float v, float radius, float height) {
      if (this.mass != null && this.massLook != null) {
         this.mass.mound(u, v, radius, height, this.turned);
      }
   }

   public float relief(float x, float z) {
      float thick = this.thickness();
      return !(thick <= 0.0F) && this.mass != null && this.mass.isShaped()
         ? this.mass.height(x, z, (float)Math.cos(this.turned), (float)Math.sin(this.turned)) * thick
         : 0.0F;
   }

   MassSim relief() {
      return this.thickness() > 0.0F && this.mass != null && this.mass.isShaped() ? this.mass : null;
   }

   public void setWakeLook(float seconds, float contrast) {
      this.wakeLife = seconds;
      this.wakeContrast = contrast;
   }

   private static float sheetCell(float fromMiddle) {
      return (fromMiddle / 1.5F + 0.5F) * 64.0F;
   }

   private void updateWake(float dt) {
      if (this.wakeShown) {
         float keep = (float)Math.exp(-dt * 3.0F / Math.max(this.wakeLife, 0.05F));
         float highest = 0.0F;

         for (int i = 0; i < this.sheet.length; i++) {
            this.sheet[i] = this.sheet[i] * keep;
            highest = Math.max(highest, this.sheet[i]);
         }

         this.wakeShown = highest > 0.01F;
         if (!this.wakeShown) {
            Arrays.fill(this.sheet, 0.0F);
            Arrays.fill(this.wakeShades, 0.0F);
         } else {
            this.wakeBlurClock -= dt;
            if (this.wakeBlurClock <= 0.0F) {
               this.wakeBlurClock = 0.12F;
               this.blurWake();
            }

            this.shadeWake();
         }
      }
   }

   private void blurWake() {
      int n = 64;

      for (int row = 1; row < n - 1; row++) {
         for (int column = 1; column < n - 1; column++) {
            int cell = row * n + column;
            float around = (this.sheet[cell - 1] + this.sheet[cell + 1] + this.sheet[cell - n] + this.sheet[cell + n]) / 4.0F;
            this.spareSheet[cell] = this.sheet[cell] + (around - this.sheet[cell]) * 0.1F;
         }
      }

      float[] blurred = this.spareSheet;
      this.spareSheet = this.sheet;
      this.sheet = blurred;
   }

   private void shadeWake() {
      float cos = (float)Math.cos(this.turned);
      float sin = (float)Math.sin(this.turned);
      int side = 18;

      for (int row = 0; row < side; row++) {
         float z = (row - 0.5F) / 16.0F - 0.5F;

         for (int column = 0; column < side; column++) {
            float x = (column - 0.5F) / 16.0F - 0.5F;
            this.wakeHeights[row * side + column] = this.sheetAt(sheetCell(x * cos + z * sin), sheetCell(z * cos - x * sin));
         }
      }

      for (int row = 0; row < 16; row++) {
         for (int column = 0; column < 16; column++) {
            int at = (row + 1) * side + column + 1;
            float slopeX = this.wakeHeights[at + 1] - this.wakeHeights[at - 1];
            float slopeZ = this.wakeHeights[at + side] - this.wakeHeights[at - side];
            float shade = (slopeX * -0.6F + slopeZ * -0.8F) * 1.1F - this.wakeHeights[at] * 0.22F;
            this.wakeShades[row * 16 + column] = Math.max(-0.5F, Math.min(0.5F, shade * this.wakeContrast));
         }
      }
   }

   private float sheetAt(float x, float z) {
      float cx = x - 0.5F;
      float cz = z - 0.5F;
      int column = (int)Math.floor(cx);
      int row = (int)Math.floor(cz);
      if (column >= 0 && row >= 0 && column < 63 && row < 63) {
         float fx = cx - column;
         float fz = cz - row;
         int cell = row * 64 + column;
         float near = this.sheet[cell] + (this.sheet[cell + 1] - this.sheet[cell]) * fx;
         float far = this.sheet[cell + 64] + (this.sheet[cell + 64 + 1] - this.sheet[cell + 64]) * fx;
         return near + (far - near) * fz;
      } else {
         return 0.0F;
      }
   }

   public float trail(float u, float v) {
      if (this.sheet != null && this.wakeShown) {
         float cos = (float)Math.cos(this.turned);
         float sin = (float)Math.sin(this.turned);
         float x = u - 0.5F;
         float z = v - 0.5F;
         return this.sheetAt(sheetCell(x * cos + z * sin), sheetCell(z * cos - x * sin));
      } else {
         return 0.0F;
      }
   }

   public float wakeContrast() {
      return this.wakeContrast;
   }

   public boolean hasWake() {
      return this.wakeShown;
   }

   public float wakeShade(int column, int row) {
      return this.wakeShades == null ? 0.0F : this.wakeShades[row * 16 + column];
   }

   public void restart() {
      this.primed = false;
      this.foam = 0.0F;
      this.held = 0.0F;
      this.filling = 0.09F;
   }

   public void holdLevel(float seconds, float over) {
      this.held = Math.max(this.held, seconds);
      this.filling = over > 0.0F ? over / 4.0F : 0.09F;
   }

   public void setEdgeBoil(float amount) {
      this.edgeBoilWanted = amount;
   }

   public float edgeBoil() {
      return this.edgeBoil;
   }

   public float clock() {
      return this.clock;
   }

   public void setMottle(float amount) {
      this.mottleWanted = amount;
   }

   public float mottle() {
      return this.mottle;
   }

   public void setFoam(float coverage, int argb) {
      this.foamWanted = Math.max(0.0F, Math.min(1.0F, coverage));
      this.foamColor = argb;
   }

   public float foam() {
      return this.foam;
   }

   public int foamColor() {
      return this.foamColor;
   }

   public void setCurrent(float radiansPerSecond) {
      this.current = radiansPerSecond;
   }

   public float turned() {
      return this.turned;
   }

   private float viscosity() {
      return Math.max(this.look == null ? 0.0F : this.look.viscosity(), this.thickness());
   }

   private void boil(float dt, float agitation) {
      if (!(agitation <= 0.0F) && !(this.fraction <= 0.0F)) {
         this.boilDebt += dt * agitation * 26.0F;

         while (this.boilDebt >= 1.0F) {
            this.boilDebt--;
            this.impulse((float)Math.random() * 0.9F + 0.05F, (float)Math.random() * 0.9F + 0.05F, 0.1F + 0.28F * agitation);
         }
      }
   }

   public void impulse(float u, float v, float strength) {
      if (this.heights == null) {
         this.heights = new float[144];
         this.speeds = new float[144];
      }

      float push = strength * 0.5F * (1.0F - 0.6F * this.viscosity());
      float cx = u * 11.0F;
      float cy = v * 11.0F;
      int x0 = Math.max(0, (int)cx - 2);
      int x1 = Math.min(11, (int)cx + 3);
      int y0 = Math.max(0, (int)cy - 2);
      int y1 = Math.min(11, (int)cy + 3);

      for (int y = y0; y <= y1; y++) {
         for (int x = x0; x <= x1; x++) {
            float dx = x - cx;
            float dy = y - cy;
            this.speeds[y * 12 + x] = this.speeds[y * 12 + x] - push * (float)Math.exp(-(dx * dx + dy * dy) / 2.2F);
         }
      }

      this.rippling = true;
   }

   private void step() {
      float highest = 0.0F;
      float thick = this.viscosity();
      float wave = 0.19F * (1.0F - 0.55F * thick);
      float damping = 0.972F - 0.07F * thick;

      for (int y = 0; y < 12; y++) {
         int up = (y == 0 ? y : y - 1) * 12;
         int down = (y == 11 ? y : y + 1) * 12;
         int row = y * 12;

         for (int x = 0; x < 12; x++) {
            int left = x == 0 ? x : x - 1;
            int right = x == 11 ? x : x + 1;
            float here = this.heights[row + x];
            float pull = this.heights[row + left] + this.heights[row + right] + this.heights[up + x] + this.heights[down + x] - 4.0F * here;
            this.speeds[row + x] = (this.speeds[row + x] + pull * wave) * damping;
         }
      }

      float mean = 0.0F;

      for (int i = 0; i < this.heights.length; i++) {
         this.heights[i] = (this.heights[i] + this.speeds[i]) * 0.996F;
         mean += this.heights[i];
      }

      mean /= this.heights.length;

      for (int i = 0; i < this.heights.length; i++) {
         this.heights[i] = Math.max(-4.0F, Math.min(4.0F, this.heights[i] - mean));
         highest = Math.max(highest, Math.abs(this.heights[i]) + Math.abs(this.speeds[i]));
      }

      if (highest < 0.004F) {
         this.rippling = false;
         Arrays.fill(this.heights, 0.0F);
         Arrays.fill(this.speeds, 0.0F);
      }
   }

   public boolean isRippling() {
      return this.rippling;
   }

   public float height(float u, float v) {
      if (!this.rippling) {
         return 0.0F;
      }

      float fx = Math.max(0.0F, Math.min(1.0F, u)) * 11.0F;
      float fy = Math.max(0.0F, Math.min(1.0F, v)) * 11.0F;
      int x = Math.min((int)fx, 10);
      int y = Math.min((int)fy, 10);
      float tx = fx - x;
      float ty = fy - y;
      int at = y * 12 + x;
      float top = this.heights[at] + (this.heights[at + 1] - this.heights[at]) * tx;
      float bottom = this.heights[at + 12] + (this.heights[at + 12 + 1] - this.heights[at + 12]) * tx;
      return top + (bottom - top) * ty;
   }

   public Vector3fc slosh() {
      return this.slosh;
   }

   public float fraction() {
      return this.fraction;
   }

   public void setColorOverride(int argb) {
      this.colorOverride = argb;
   }

   private int shownTarget() {
      return this.colorOverride != 0 ? this.colorOverride : this.look.color();
   }

   public LiquidLook look() {
      return this.look;
   }

   public int color() {
      return Math.round(this.shownColor[0]) << 24 | Math.round(this.shownColor[1]) << 16 | Math.round(this.shownColor[2]) << 8 | Math.round(this.shownColor[3]);
   }

   private void setColor(int argb) {
      this.shownColor[0] = argb >>> 24;
      this.shownColor[1] = argb >> 16 & 0xFF;
      this.shownColor[2] = argb >> 8 & 0xFF;
      this.shownColor[3] = argb & 0xFF;
      this.colorSet = true;
   }

   private void easeColor(int argb, float dt) {
      if (this.colorSet && !(this.fraction < 0.002F)) {
         this.shownColor[0] = Easing.approach(this.shownColor[0], argb >>> 24, 0.18F, dt);
         this.shownColor[1] = Easing.approach(this.shownColor[1], argb >> 16 & 0xFF, 0.18F, dt);
         this.shownColor[2] = Easing.approach(this.shownColor[2], argb >> 8 & 0xFF, 0.18F, dt);
         this.shownColor[3] = Easing.approach(this.shownColor[3], argb & 0xFF, 0.18F, dt);
      } else {
         this.setColor(argb);
      }
   }
}
