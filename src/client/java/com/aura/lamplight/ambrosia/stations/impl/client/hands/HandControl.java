package com.aura.lamplight.ambrosia.stations.impl.client.hands;

import com.aura.lamplight.ambrosia.stations.api.client.HandFeel;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.scene.ControlBinding;
import com.aura.lamplight.ambrosia.stations.api.state.ControlSpec;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.action.StationAction;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.UiSounds;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class HandControl implements HandHold {
   private static final long SEND_INTERVAL_MS = 60L;
   private static final float KNOB_GAIN = 1.5F;
   private final ClientStation station;
   private final NodeInstance node;
   private final ControlBinding control;
   private final ControlSpec spec;
   private final float startFraction;
   private final Vector3f axis;
   private final Vector3f palmBefore;
   private final Quaternionf turnBefore;
   private final Matrix4f toStation = new Matrix4f();
   private long lastSent;
   private float sent;

   private HandControl(ClientStation station, NodeInstance node, ControlBinding control, ControlSpec spec, HandPose pose) {
      this.station = station;
      this.node = node;
      this.control = control;
      this.spec = spec;
      this.sent = station.state().getControl(control.control());
      this.startFraction = spec.fraction(this.sent);
      this.axis = node.restMatrix().transformDirection(new Vector3f(control.axis()));
      if (control.type() == ControlBinding.Type.SLIDER) {
         this.axis.mul(control.range()[1] - control.range()[0]);
      } else {
         this.axis.normalize();
      }

      this.palmBefore = Hands.palmAt(station, pose, this.toStation);
      this.turnBefore = Hands.turnAt(station, pose).invert();
   }

   static HandControl press(ClientStation station, NodeInstance node, ControlBinding control, HandPose pose) {
      ControlSpec spec = station.type().schema().controls().get(control.control());
      if (spec != null && !spec.isLocked()) {
         switch (control.type()) {
            case BUTTON:
               node.pulse();
               UiSounds.button(node.id(), node.worldPosition());
               if (spec.isButton()) {
                  station.perform(new StationAction.Press(control.control()));
               }

               station.onEvent(new SceneEvent.ButtonPressed(control.control()));
               break;
            case TOGGLE:
               if (!spec.isButton()) {
                  float current = station.state().getControl(control.control());
                  float next = spec.fraction(current) < 0.5F ? spec.max() : spec.min();
                  set(station, node, control, spec, next, true, null);
                  UiSounds.toggle(node.id(), node.worldPosition(), next > current);
               }
               break;
            case KNOB:
            case SLIDER:
               if (!spec.isButton()) {
                  return new HandControl(station, node, control, spec, pose);
               }
         }

         return null;
      } else {
         return null;
      }
   }

   @Override
   public NodeInstance node() {
      return this.node;
   }

   @Override
   public void follow(HandPose pose) {
      float fraction;
      if (this.control.type() == ControlBinding.Type.SLIDER) {
         Vector3f moved = Hands.palmAt(this.station, pose, this.toStation).sub(this.palmBefore);
         fraction = this.startFraction + moved.dot(this.axis) / Math.max(this.axis.lengthSquared(), 1.0E-4F);
      } else {
         Quaternionf turn = Hands.turnAt(this.station, pose).mul(this.turnBefore);
         float twist = (float)Math.toDegrees(2.0 * Math.atan2(turn.x * this.axis.x + turn.y * this.axis.y + turn.z * this.axis.z, turn.w));
         float travel = this.control.range()[1] - this.control.range()[0];
         fraction = Math.abs(travel) < 0.001F ? this.startFraction : this.startFraction + Mth.wrapDegrees(twist) * 1.5F / travel;
      }

      float before = this.station.state().getControl(this.control.control());
      set(this.station, this.node, this.control, this.spec, this.spec.valueAt(Clamp.clamp(fraction, 0.0F, 1.0F)), false, pose.hand());
      if (this.spec.steps() <= 0 && this.spec.fraction(this.station.state().getControl(this.control.control())) != this.spec.fraction(before)) {
         float now = this.spec.fraction(this.station.state().getControl(this.control.control()));
         if (now <= 0.0F || now >= 1.0F) {
            Hands.feel(pose.hand(), HandFeel.TICK);
         }
      }

      this.flush(false);
   }

   @Override
   public void release() {
      this.flush(true);
   }

   @Override
   public void cancel() {
      this.flush(true);
   }

   private void flush(boolean force) {
      float value = this.station.state().getControl(this.control.control());
      long now = System.currentTimeMillis();
      if (value != this.sent && (force || now - this.lastSent >= 60L)) {
         this.lastSent = now;
         this.sent = value;
         this.station.perform(new StationAction.SetControl(this.control.control(), value));
      }
   }

   private static void set(ClientStation station, NodeInstance node, ControlBinding control, ControlSpec spec, float value, boolean send, InteractionHand hand) {
      float before = station.state().getControl(control.control());
      float sanitized = spec.sanitize(value);
      if (sanitized != before) {
         if (send) {
            station.perform(new StationAction.SetControl(control.control(), sanitized));
         } else {
            station.state().setControl(control.control(), sanitized);
         }

         if (spec.steps() > 0 && control.type() == ControlBinding.Type.KNOB) {
            UiSounds.detent(node.id(), node.worldPosition(), spec.fraction(sanitized));
            if (hand != null) {
               Hands.feel(hand, HandFeel.TICK);
            }
         }

         station.onEvent(new SceneEvent.ControlMoved(control.control(), sanitized));
      }
   }
}
