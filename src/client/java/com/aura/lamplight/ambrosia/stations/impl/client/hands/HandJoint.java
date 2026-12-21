package com.aura.lamplight.ambrosia.stations.impl.client.hands;

import com.aura.lamplight.ambrosia.stations.api.client.HandFeel;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.scene.JointBinding;
import com.aura.lamplight.ambrosia.stations.api.state.ControlSpec;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.action.StationAction;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import net.minecraft.world.InteractionHand;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class HandJoint implements HandHold {
   private static final long SEND_INTERVAL_MS = 60L;
   private static final float LEAST_ARM = 2.0F;
   private static final float FULL_KNOCK = 2.5F;
   private static final float LEAST_KNOCK = 0.3F;
   private static final float RUMBLE_EVERY = 0.09F;
   private static final float RUMBLE_FROM = 0.15F;
   private static final float RUMBLE_FULL = 2.0F;
   private static final float RUMBLE_SHARE = 0.35F;
   private final ClientStation station;
   private final NodeInstance node;
   private final JointBinding joint;
   private final ControlSpec spec;
   private final Vector3f axis;
   private final Vector3f pivot;
   private final float startFraction;
   private final Vector3f palmBefore;
   private final Vector3f lastArm = new Vector3f();
   private boolean armKnown;
   private float turned;
   private final Matrix4f toStation = new Matrix4f();
   private float fraction;
   private long lastSent;
   private float sent;
   private long lastFrame;
   private float sinceRumble;
   private InteractionHand hand;

   private HandJoint(ClientStation station, NodeInstance node, JointBinding joint, ControlSpec spec, HandPose pose) {
      this.station = station;
      this.node = node;
      this.joint = joint;
      this.spec = spec;
      this.sent = station.state().getControl(joint.control());
      this.startFraction = spec.fraction(this.sent);
      this.fraction = this.startFraction;
      Matrix4f base = node.jointBase(new Matrix4f());
      this.axis = base.transformDirection(new Vector3f(joint.axis()));
      this.pivot = base.transformPosition(new Vector3f(joint.pivot()));
      if (joint.type() == JointBinding.Type.SLIDE) {
         this.axis.mul(joint.range()[1] - joint.range()[0]);
      } else {
         this.axis.normalize();
      }

      this.palmBefore = Hands.palmAt(station, pose, this.toStation);
      this.lastFrame = System.nanoTime();
      if (joint.type() == JointBinding.Type.HINGE) {
         this.armKnown = this.arm(this.palmBefore, this.lastArm);
      }
   }

   static HandJoint grip(ClientStation station, NodeInstance node, JointBinding joint, HandPose pose) {
      ControlSpec spec = station.type().schema().controls().get(joint.control());
      return spec != null && !spec.isLocked() && !spec.isButton() ? new HandJoint(station, node, joint, spec, pose) : null;
   }

   @Override
   public NodeInstance node() {
      return this.node;
   }

   @Override
   public void follow(HandPose pose) {
      long now = System.nanoTime();
      float dt = Math.min(0.1F, (float)(now - this.lastFrame) / 1.0E9F);
      this.lastFrame = now;
      Vector3f palm = Hands.palmAt(this.station, pose, this.toStation);
      float wanted;
      if (this.joint.type() == JointBinding.Type.SLIDE) {
         wanted = this.startFraction + new Vector3f(palm).sub(this.palmBefore).dot(this.axis) / Math.max(this.axis.lengthSquared(), 1.0E-4F);
      } else {
         Vector3f arm = new Vector3f();
         if (this.arm(palm, arm)) {
            if (this.armKnown) {
               float step = (float)Math.atan2(new Vector3f(this.lastArm).cross(arm).dot(this.axis), this.lastArm.dot(arm));
               this.turned = this.turned + (float)Math.toDegrees(step);
            }

            this.lastArm.set(arm);
            this.armKnown = true;
         }

         float travel = this.joint.range()[1] - this.joint.range()[0];
         wanted = Math.abs(travel) < 0.001F ? this.startFraction : this.startFraction + this.turned / travel;
      }

      this.move(Clamp.clamp(wanted, 0.0F, 1.0F), dt, pose.hand());
      this.flush(false);
   }

   private boolean arm(Vector3f palm, Vector3f dest) {
      dest.set(palm).sub(this.pivot);
      dest.sub(new Vector3f(this.axis).mul(dest.dot(this.axis)));
      return dest.length() >= 2.0F;
   }

   private void move(float next, float dt, InteractionHand hand) {
      this.hand = hand;
      float before = this.fraction;
      if (next == before) {
         this.sinceRumble += dt;
      } else {
         this.fraction = next;
         float speed = dt > 0.0F ? Math.abs(next - before) / dt : 0.0F;
         float knock = Math.max(0.3F, Math.min(1.0F, speed / 2.5F));
         if (next <= 0.0F) {
            Hands.feel(hand, HandFeel.KNOCK, knock);
         } else if (next >= 1.0F) {
            Hands.feel(hand, HandFeel.BUMP, knock);
         } else if (before <= 0.0F) {
            Hands.feel(hand, HandFeel.TICK);
         } else if (this.joint.type() == JointBinding.Type.SLIDE) {
            this.sinceRumble += dt;
            if (this.sinceRumble >= 0.09F && speed > 0.15F) {
               this.sinceRumble = 0.0F;
               Hands.feel(hand, HandFeel.GRIND, 0.35F * Math.min(1.0F, (speed - 0.15F) / 1.85F));
            }
         }

         this.set(this.spec.valueAt(next));
      }
   }

   private void set(float value) {
      float sanitized = this.spec.sanitize(value);
      if (sanitized != this.station.state().getControl(this.joint.control())) {
         this.station.state().setControl(this.joint.control(), sanitized);
         this.station.onEvent(new SceneEvent.ControlMoved(this.joint.control(), sanitized));
      }
   }

   @Override
   public void release() {
      if (this.fraction > 0.0F && this.fraction <= this.joint.latch()) {
         this.fraction = 0.0F;
         this.set(this.spec.valueAt(0.0F));
         if (this.hand != null) {
            Hands.feel(this.hand, HandFeel.KNOCK, 0.3F);
         }
      }

      this.flush(true);
   }

   @Override
   public void cancel() {
      this.flush(true);
   }

   private void flush(boolean force) {
      float value = this.station.state().getControl(this.joint.control());
      long now = System.currentTimeMillis();
      if (value != this.sent && (force || now - this.lastSent >= 60L)) {
         this.lastSent = now;
         this.sent = value;
         this.station.perform(new StationAction.SetControl(this.joint.control(), value));
      }
   }
}
