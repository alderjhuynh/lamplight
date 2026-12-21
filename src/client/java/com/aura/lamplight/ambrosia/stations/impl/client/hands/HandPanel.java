package com.aura.lamplight.ambrosia.stations.impl.client.hands;

import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class HandPanel implements HandHold {
   private static final long TAP_NANOS = 300000000L;
   private static final float TAP_MOVE = 0.8F;
   private static final float TAP_TURN = (float)Math.toRadians(12.0);
   private final ClientStation station;
   private final NodeInstance node;
   private final Vector3f offset;
   private final Quaternionf turnBefore;
   private final Quaternionf lies;
   private final Vector3f placeBefore;
   private final Quaternionf standBefore;
   private final Vector3f palmBefore;
   private final long since = System.nanoTime();
   private final Matrix4f toStation = new Matrix4f();
   private final Quaternionf turn = new Quaternionf();
   private final Vector3f place = new Vector3f();
   private final Vector3f palm = new Vector3f();
   private final Quaternionf handTurn = new Quaternionf();

   HandPanel(ClientStation station, NodeInstance node, HandPose pose) {
      this.station = station;
      this.node = node;
      this.palm.set(Hands.palmAt(station, pose, this.toStation));
      this.palmBefore = new Vector3f(this.palm);
      Vector3f origin = new Vector3f(node.carryPosition());
      this.placeBefore = new Vector3f(origin);
      this.standBefore = node.standTurn();
      this.offset = origin.sub(this.palm, new Vector3f());
      this.handTurn.set(Hands.turnAt(station, pose));
      this.turnBefore = new Quaternionf(this.handTurn).invert();
      this.lies = node.handTurn();
      node.grabByHand(this.placeBefore);
   }

   @Override
   public NodeInstance node() {
      return this.node;
   }

   @Override
   public void follow(HandPose pose) {
      this.palm.set(Hands.palmAt(this.station, pose, this.toStation));
      this.handTurn.set(Hands.turnAt(this.station, pose));
      this.handTurn.mul(this.turnBefore, this.turn);
      this.node.carryTo(this.turn.transform(this.offset, this.place).add(this.palm));
      this.node.setHandTurn(this.turn.mul(this.lies));
   }

   @Override
   public void release() {
      if (this.isTap()) {
         this.node.standAt(this.placeBefore, this.standBefore, this.node.standSize());
         if (Hands.pressOn(this.node, this.palm) != null) {
            this.station.onEvent(new SceneEvent.Click(this.node.id(), 0));
         }
      } else {
         this.node.leaveAsIs();
         HandsSession.keep(this.station, this.node);
      }
   }

   @Override
   public void cancel() {
      this.node.leaveAsIs();
   }

   private boolean isTap() {
      if (System.nanoTime() - this.since <= 300000000L && !(this.palm.distance(this.palmBefore) > 0.8F)) {
         Quaternionf moved = new Quaternionf(this.handTurn).mul(this.turnBefore);
         return 2.0F * (float)Math.acos(Math.min(1.0F, Math.abs(moved.w))) <= TAP_TURN;
      } else {
         return false;
      }
   }
}
