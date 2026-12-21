package com.aura.lamplight.ambrosia.stations.impl.client.scene;

import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import com.aura.lamplight.ambrosia.stations.api.scene.PlaceSurface;
import com.aura.lamplight.ambrosia.stations.api.scene.PlacingOptions;
import com.aura.lamplight.ambrosia.stations.api.state.ItemPose;
import com.aura.lamplight.ambrosia.stations.api.state.SlotRef;
import com.aura.lamplight.ambrosia.stations.api.state.StationState;
import com.aura.lamplight.ambrosia.stations.impl.client.anim.Easing;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class PlacedItem {
   private static final float EASE = 0.035F;
   private static final float DROP = 1.2F;
   private static final float DROP_TIME = 0.13F;
   private static final float FLAME_DEPTH = 0.5F;
   private final SlotRef slot;
   private final PlacingOptions options;
   private final Matrix4f[] surfaceMoves;
   private final boolean[] surfaceHidden;
   private ItemPose guessed;
   private final PlacedItem.Spots spots;
   private ItemStack stack = ItemStack.EMPTY;
   private PlacedShape shape;
   private ItemPose pose;
   private Box collider;
   private final Vector3f position = new Vector3f();
   private final Quaternionf rotation = new Quaternionf();
   private float size;
   private float dropLeft;
   private float burning;
   private long hiddenUntil;
   private boolean hidden;
   private boolean simulated;
   private Quaternionf arrivingTurn;
   private long arrivingAt;
   private float settleLeft;
   private static final float SETTLE_TIME = 0.25F;
   private static final float SETTLE_EASE = 0.04F;
   private static final float NOD_TIME = 0.15F;
   private static final float NOD_ANGLE = 2.0F;
   private float nodLeft;

   PlacedItem(SlotRef slot, PlacingOptions options, Matrix4f[] surfaceMoves, boolean[] surfaceHidden, PlacedItem.Spots spots) {
      this.slot = slot;
      this.options = options;
      this.surfaceMoves = surfaceMoves;
      this.surfaceHidden = surfaceHidden;
      this.spots = spots;
   }

   public SlotRef slot() {
      return this.slot;
   }

   public ItemStack stack() {
      return this.stack;
   }

   public PlacedShape shape() {
      return this.shape;
   }

   public ItemPose pose() {
      return this.stack.isEmpty() ? null : this.pose;
   }

   public PlacingOptions options() {
      return this.options;
   }

   public void nod() {
      this.nodLeft = 0.15F;
   }

   public void arriveTurned(Quaternionfc from) {
      if (this.stack.isEmpty()) {
         this.arrivingTurn = new Quaternionf(from);
         this.arrivingAt = Util.getMillis();
      } else {
         this.rotation.set(from);
         this.settleLeft = 0.25F;
      }
   }

   public void hideWhileTaken(long millis) {
      this.hiddenUntil = Util.getMillis() + millis;
   }

   Box collider() {
      return this.collider;
   }

   Placing.Pickable pickable(float least) {
      ItemPose at = this.pose();
      if (at != null && this.shape != null && !this.hidden && Util.getMillis() >= this.hiddenUntil) {
         Vector3f half = new Vector3f(this.shape.hitHalf()).mul(this.shape.modelScale(at.scale() * this.options.itemSize()));
         Vector3f padded = new Vector3f(half).max(new Vector3f(least * 0.5F));
         Matrix4f frame = new Matrix4f().translation(at.x(), at.y() + at.lift(), at.z()).rotate(at.rotation()).rotate(this.shape.hitTurn());
         Matrix4f move = this.moveOf(at);
         Matrix4f toSurface = null;
         if (move != null) {
            new Matrix4f(move).mul(frame, frame);
            toSurface = new Matrix4f(move).invert();
         }

         return new Placing.Pickable(frame.invert(), half, padded, toSurface, at.y());
      } else {
         return null;
      }
   }

   boolean sync(StationState state) {
      ItemStack now = state.getItem(this.slot);
      ItemPose wanted = state.getPose(this.slot);
      boolean arrived = this.stack.isEmpty() && !now.isEmpty();
      if (now.isEmpty()) {
         this.stack = ItemStack.EMPTY;
         this.guessed = null;
         this.hiddenUntil = 0L;
         this.hidden = false;
         return false;
      }

      if (!ItemStack.matches(this.stack, now) || this.shape == null) {
         if (!ItemStack.isSameItemSameComponents(this.stack, now)) {
            this.guessed = null;
         }

         this.stack = now;
         this.shape = PlacedShape.of(now, Minecraft.getInstance().level, this.options.blockModels(), this.options.framePose());
         Vector3fc half = this.shape.half();
         this.collider = new Box(new Vector3f(half).negate(), new Vector3f(half));
      }

      if (wanted != null) {
         this.guessed = wanted;
         this.pose = wanted;
      } else {
         if (this.guessed == null) {
            this.guessed = this.spots.find(this, this.shape);
         }

         this.pose = this.guessed;
      }

      if (arrived) {
         this.position.set(this.pose.x(), this.pose.y() + this.pose.lift(), this.pose.z());
         boolean fromHand = this.arrivingTurn != null && Util.getMillis() - this.arrivingAt < 500L;
         this.rotation.set((Quaternionfc)(fromHand ? this.arrivingTurn : this.pose.rotation()));
         this.settleLeft = fromHand ? 0.25F : 0.0F;
         this.arrivingTurn = null;
         this.size = this.pose.scale();
         this.dropLeft = this.options.physics().isPresent() ? 0.0F : 0.13F;
      }

      return true;
   }

   void simulate(boolean moving, ItemPose now) {
      this.simulated = moving && now != null;
      if (this.simulated) {
         this.pose = now;
      }
   }

   void update(float dt, float hover, Matrix4f matrix, Matrix4f pickMatrix) {
      if (!this.stack.isEmpty()) {
         if (Util.getMillis() < this.hiddenUntil) {
            this.hidden = true;
            matrix.translation(this.position).scale(0.0F);
            pickMatrix.set(matrix);
         } else {
            if (this.hidden) {
               this.hidden = false;
               this.position.set(this.pose.x(), this.pose.y() + this.pose.lift(), this.pose.z());
               this.rotation.set(this.pose.rotation());
               this.size = this.pose.scale();
            }

            float ease = this.simulated ? this.options.physics().map(physics -> physics.fallEase()).orElse(0.035F) : 0.035F;
            float turnEase = this.settleLeft > 0.0F ? Math.max(ease, 0.04F) : ease;
            this.settleLeft = Math.max(0.0F, this.settleLeft - dt);
            if (turnEase <= 0.0F) {
               this.rotation.set(this.pose.rotation());
            } else {
               this.rotation.slerp(this.pose.rotation(), 1.0F - (float)Math.pow(0.5, dt / turnEase)).normalize();
            }

            if (ease <= 0.0F) {
               this.position.set(this.pose.x(), this.pose.y() + this.pose.lift(), this.pose.z());
               this.size = this.pose.scale();
            } else {
               this.position.x = Easing.approach(this.position.x, this.pose.x(), ease, dt);
               this.position.y = Easing.approach(this.position.y, this.pose.y() + this.pose.lift(), this.simulated ? ease : 0.07F, dt);
               this.position.z = Easing.approach(this.position.z, this.pose.z(), ease, dt);
               this.size = Easing.approach(this.size, this.pose.scale(), ease, dt);
            }

            this.dropLeft = Math.max(0.0F, this.dropLeft - dt);
            float fall = this.dropLeft / 0.13F;
            float scale = this.shape.modelScale(this.size * this.options.itemSize());
            this.nodLeft = Math.max(0.0F, this.nodLeft - dt);
            float nod = (float)Math.toRadians(2.0) * Mth.sin((float) Math.PI * (1.0F - this.nodLeft / 0.15F)) * (this.nodLeft > 0.0F ? 1.0F : 0.0F);
            matrix.translation(this.position.x, this.position.y + 1.2F * fall * fall + this.options.hoverLift() * hover, this.position.z)
               .rotateX(nod)
               .rotate(this.rotation)
               .scale(scale);
            pickMatrix.translation(this.pose.x(), this.pose.y() + this.pose.lift(), this.pose.z())
               .rotate(this.pose.rotation())
               .scale(this.shape.modelScale(this.pose.scale() * this.options.itemSize()));
            Matrix4f move = this.moveOf(this.pose);
            if (move != null) {
               move.mul(matrix, matrix);
               move.mul(pickMatrix, pickMatrix);
            }
         }
      }
   }

   private Matrix4f moveOf(ItemPose at) {
      if (this.surfaceMoves.length == 0) {
         return null;
      } else {
         PlaceSurface surface = this.spots.surfaceOf(this.options, at);
         int index = surface == null ? -1 : this.options.surfaces().indexOf(surface);
         if (index >= 0 && index < this.surfaceMoves.length) {
            Matrix4f move = this.surfaceMoves[index];
            return (move.properties() & 4) != 0 ? null : move;
         } else {
            return null;
         }
      }
   }

   boolean isAtRest() {
      if (this.stack.isEmpty()) {
         return true;
      } else if (!this.hidden
         && !this.simulated
         && !(this.dropLeft > 0.0F)
         && !(this.nodLeft > 0.0F)
         && (!this.shape.hasFlame() || !this.options.itemLight())
         && Util.getMillis() >= this.hiddenUntil) {
         Quaternionfc wanted = this.pose.rotation();
         return Math.abs(this.position.x - this.pose.x()) <= 0.001F
            && Math.abs(this.position.y - this.pose.y() - this.pose.lift()) <= 0.001F
            && Math.abs(this.position.z - this.pose.z()) <= 0.001F
            && Math.abs(this.size - this.pose.scale()) <= 0.001F
            && Math.abs(
                  Math.abs(this.rotation.x * wanted.x() + this.rotation.y * wanted.y() + this.rotation.z * wanted.z() + this.rotation.w * wanted.w()) - 1.0F
               )
               <= 1.0000001E-6F;
      } else {
         return false;
      }
   }

   public boolean burns(float dt) {
      if (!this.stack.isEmpty() && this.shape.hasFlame() && this.options.itemLight()) {
         this.burning += dt;
         if (this.burning < 0.12F) {
            return false;
         }

         this.burning = 0.0F;
         return true;
      } else {
         return false;
      }
   }

   public Vector3f flamePosition() {
      Vector3f top = new Vector3f(0.0F, this.shape.half().y() * this.shape.modelScale(this.size * this.options.itemSize()) - 0.5F, 0.0F);
      return this.rotation.transform(top).add(this.position);
   }

   interface Spots {
      ItemPose find(PlacedItem var1, PlacedShape var2);

      PlaceSurface surfaceOf(PlacingOptions var1, ItemPose var2);
   }
}
