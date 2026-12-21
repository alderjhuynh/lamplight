package com.aura.lamplight.ambrosia.stations.impl.client.hands;

import com.aura.lamplight.ambrosia.stations.api.client.HandFeel;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.scene.Grabbable;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.CarryContacts;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.HandPour;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.UiSounds;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.SceneInstance;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class HandGrab implements HandHold {
   private static final float UNDER = 10.0F;
   private static final float MIN_STEP = 0.004F;
   private final ClientStation station;
   private final NodeInstance node;
   private final Grabbable grabbable;
   private final Vector3f offset;
   private final Quaternionf turnBefore;
   private final Matrix4f toStation = new Matrix4f();
   private final Quaternionf turn = new Quaternionf();
   private final Vector3f place = new Vector3f();
   private final CarryContacts contacts;
   private final HandPour pour;
   private long followedAt;

   HandGrab(ClientStation station, NodeInstance node, Grabbable grabbable, HandPose pose) {
      this.station = station;
      this.node = node;
      this.grabbable = grabbable;
      Vector3f palm = Hands.palmAt(station, pose, this.toStation);
      Vector3f origin = new Vector3f(node.carryPosition());
      this.offset = origin.sub(palm, new Vector3f());
      this.turnBefore = this.stationTurn(pose).invert();
      this.contacts = new CarryContacts(station, node, grabbable);
      this.pour = HandPour.of(station, node);
      node.grabByHand(origin);
      UiSounds.grab(node.id(), node.worldPosition());
      station.onEvent(new SceneEvent.Grab(node.id()));
   }

   @Override
   public NodeInstance node() {
      return this.node;
   }

   ClientStation station() {
      return this.station;
   }

   @Override
   public void follow(HandPose pose) {
      Vector3f palm = Hands.palmAt(this.station, pose, this.toStation);
      this.stationTurn(pose).mul(this.turnBefore, this.turn);
      this.node.carryTo(this.turn.transform(this.offset, this.place).add(palm));
      this.node.setHandTurn(this.turn);
      long now = System.nanoTime();
      float dt = this.followedAt == 0L ? 0.0F : Math.min((float)(now - this.followedAt) / 1.0E9F, 0.1F);
      if (this.followedAt == 0L || !(dt < 0.004F)) {
         this.followedAt = now;
         this.contacts.step(dt);
         this.contacts.shake(this.place, dt);
         float flow = this.pour == null ? 0.0F : this.pour.step(dt);
         if (flow > 0.0F) {
            Hands.feel(pose.hand(), HandFeel.THICK, 0.3F + 0.5F * flow);
         }
      }
   }

   @Override
   public boolean retake(HandPose pose) {
      Vector3f palm = Hands.palmAt(this.station, pose, this.toStation);
      Quaternionf now = new Quaternionf(this.turn);
      now.transformInverse(new Vector3f(this.node.carryPosition()).sub(palm), this.offset);
      this.stationTurn(pose).invert(this.turnBefore).mul(now);
      return true;
   }

   @Override
   public boolean covers(NodeInstance other) {
      return this.isPartOfHeld(other);
   }

   @Override
   public void release() {
      SceneInstance scene = this.station.scene();
      SceneInstance.Hit under = scene == null
         ? null
         : scene.pick(new Vector3f(this.node.carryPosition()), new Vector3f(0.0F, -1.0F, 0.0F), other -> !this.isPartOfHeld(other));
      String target = under != null && under.distance() <= 10.0F ? under.node().id() : null;
      this.contacts.end();
      if (this.pour != null) {
         this.pour.stop();
      }

      this.node.release(this.grabbable.stay());
      UiSounds.setDown(this.node.id(), this.node.worldPosition());
      this.station.onEvent(new SceneEvent.Release(this.node.id(), target));
   }

   @Override
   public void cancel() {
      this.contacts.end();
      if (this.pour != null) {
         this.pour.stop();
      }

      this.node.release(false);
   }

   private boolean isPartOfHeld(NodeInstance other) {
      for (NodeInstance at = other; at != null; at = at.parent()) {
         if (at == this.node) {
            return true;
         }
      }

      return false;
   }

   private Quaternionf stationTurn(HandPose pose) {
      return Hands.turnAt(this.station, pose);
   }
}
