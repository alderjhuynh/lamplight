package com.aura.lamplight.ambrosia.stations.impl.client.focus;

import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import com.aura.lamplight.ambrosia.stations.api.scene.Grabbable;
import com.aura.lamplight.ambrosia.stations.api.scene.fx.Reaction;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.fx.Exposure;
import com.aura.lamplight.ambrosia.stations.impl.client.fx.ExposureTracker;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import java.util.HashSet;
import java.util.Set;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class CarryContacts {
   private static final float SHAKE_LENGTH = 2.0F;
   private static final float SHAKE_TIME = 0.6F;
   private final ClientStation station;
   private final NodeInstance node;
   private final Grabbable grabbable;
   private final Vector3f shakeLast = new Vector3f(Float.NaN, 0.0F, 0.0F);
   private final Vector3f swingWay = new Vector3f();
   private final Vector3f shakeStep = new Vector3f();
   private float swingLength;
   private float swingTime;
   private final Set<NodeInstance> touching = new HashSet<>();
   private final Set<NodeInstance> submerged = new HashSet<>();
   private final ExposureTracker exposure;
   private final Vector3f lastAt = new Vector3f(Float.NaN, 0.0F, 0.0F);
   private final float[] ownBox = new float[6];
   private final float[] otherBox = new float[6];
   private final Vector3f corner = new Vector3f();

   public CarryContacts(ClientStation station, NodeInstance node, Grabbable grabbable) {
      this.station = station;
      this.node = node;
      this.grabbable = grabbable;
      this.exposure = new ExposureTracker(node.id());
   }

   private boolean isPartOfHeld(NodeInstance other) {
      for (NodeInstance at = other; at != null; at = at.parent()) {
         if (at == this.node) {
            return true;
         }
      }

      return false;
   }

   public void shake(Vector3fc at, float dt) {
      if (Float.isNaN(this.shakeLast.x)) {
         this.shakeLast.set(at);
      } else {
         this.shakeStep.set(at).sub(this.shakeLast);
         this.shakeLast.set(at);
         this.swingTime += dt;
         float step = this.shakeStep.length();
         if (!(step < 0.05F)) {
            if (this.swingWay.lengthSquared() == 0.0F) {
               this.swingWay.set(this.shakeStep).div(step);
               this.swingLength = step;
               this.swingTime = dt;
            } else {
               float along = this.shakeStep.dot(this.swingWay);
               if (along < -step / 3.0F) {
                  if (this.swingLength >= 2.0F && this.swingTime <= 0.6F) {
                     this.station.onEvent(new SceneEvent.Shake(this.node.id(), this.swingLength, this.swingLength / Math.max(this.swingTime, 0.001F)));
                  }

                  this.swingWay.set(this.shakeStep).div(step);
                  this.swingLength = step;
                  this.swingTime = dt;
               } else {
                  this.swingLength = this.swingLength + Math.max(along, 0.0F);
               }
            }
         }
      }
   }

   public void step(float dt) {
      Box touchingPart = this.grabbable.contact().orElse(this.node.collider());
      if (touchingPart != null) {
         Vector3f at = this.corner.set(this.node.carryPosition());
         float speed = !Float.isNaN(this.lastAt.x) && !(dt <= 0.0F) ? at.distance(this.lastAt) / dt : 0.0F;
         this.lastAt.set(at);
         bounds(this.node, touchingPart.from(), touchingPart.to(), this.ownBox, this.corner);
         float[] own = this.ownBox;

         for (NodeInstance other : this.station.scene().nodes()) {
            if (other.isVisible() && !this.isPartOfHeld(other)) {
               if (other.liquid() != null && other.definition().tank().isPresent()) {
                  this.submerge(other);
               }

               if (other.collider() != null) {
                  float[] box = bounds(other, other.collider().from(), other.collider().to(), this.otherBox, this.corner);
                  boolean overlaps = own[0] < box[3] && own[3] > box[0] && own[1] < box[4] && own[4] > box[1] && own[2] < box[5] && own[5] > box[2];
                  if (overlaps && this.touching.add(other)) {
                     this.station.onEvent(new SceneEvent.Contact(this.node.id(), other.id(), true, speed));
                     if (Exposure.canBeMarked(other.definition())) {
                        this.exposure.touch(this.station, other.id());
                     }
                  } else if (!overlaps && this.touching.remove(other)) {
                     this.station.onEvent(new SceneEvent.Contact(this.node.id(), other.id(), false, speed));
                     this.exposure.leave(this.station, other.id());
                  }
               }
            }
         }
      }
   }

   private void submerge(NodeInstance tank) {
      Box inner = tank.definition().tank().get().inner();
      float fraction = tank.liquid().fraction();
      boolean under = false;
      float depth = 0.0F;
      if (fraction > 0.01F) {
         float surface = inner.from().y() + (inner.to().y() - inner.from().y()) * fraction;
         float[] liquid = bounds(tank, inner.from(), this.corner.set(inner.to().x(), surface, inner.to().z()), this.otherBox, this.corner);
         float[] own = this.ownBox;
         under = own[0] < liquid[3] && own[3] > liquid[0] && own[2] < liquid[5] && own[5] > liquid[2] && own[1] < liquid[4] && own[4] > liquid[1];
         depth = liquid[4] - own[1];
      }

      if (under && this.submerged.add(tank)) {
         this.station
            .onEvent(new SceneEvent.Submerge(this.node.id(), tank.id(), true, depth), Reaction.On.SUBMERGE, this.node.id(), null, tank.id(), null, 0.0F, null);
      } else if (!under && this.submerged.remove(tank)) {
         this.station
            .onEvent(new SceneEvent.Submerge(this.node.id(), tank.id(), false, 0.0F), Reaction.On.EMERGE, this.node.id(), null, tank.id(), null, 0.0F, null);
      }
   }

   public void end() {
      for (NodeInstance tank : this.submerged) {
         this.station
            .onEvent(new SceneEvent.Submerge(this.node.id(), tank.id(), false, 0.0F), Reaction.On.EMERGE, this.node.id(), null, tank.id(), null, 0.0F, null);
      }

      this.submerged.clear();
      this.exposure.clear(this.station);
   }

   static float[] bounds(NodeInstance node, Vector3fc from, Vector3fc to, float[] dest, Vector3f scratch) {
      float x0 = from.x();
      float y0 = from.y();
      float z0 = from.z();
      float x1 = to.x();
      float y1 = to.y();
      float z1 = to.z();
      dest[0] = Float.MAX_VALUE;
      dest[1] = Float.MAX_VALUE;
      dest[2] = Float.MAX_VALUE;
      dest[3] = -Float.MAX_VALUE;
      dest[4] = -Float.MAX_VALUE;
      dest[5] = -Float.MAX_VALUE;

      for (int corner = 0; corner < 8; corner++) {
         Vector3f point = node.matrix().transformPosition(scratch.set((corner & 1) == 0 ? x0 : x1, (corner & 2) == 0 ? y0 : y1, (corner & 4) == 0 ? z0 : z1));
         dest[0] = Math.min(dest[0], point.x);
         dest[1] = Math.min(dest[1], point.y);
         dest[2] = Math.min(dest[2], point.z);
         dest[3] = Math.max(dest[3], point.x);
         dest[4] = Math.max(dest[4], point.y);
         dest[5] = Math.max(dest[5], point.z);
      }

      return dest;
   }

   static float[] bounds(NodeInstance node, Box part) {
      float[] box = new float[]{Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
      Vector3fc from = part.from();
      Vector3fc to = part.to();

      for (int corner = 0; corner < 8; corner++) {
         Vector3f point = node.matrix()
            .transformPosition(
               new Vector3f((corner & 1) == 0 ? from.x() : to.x(), (corner & 2) == 0 ? from.y() : to.y(), (corner & 4) == 0 ? from.z() : to.z())
            );
         box[0] = Math.min(box[0], point.x);
         box[1] = Math.min(box[1], point.y);
         box[2] = Math.min(box[2], point.z);
         box[3] = Math.max(box[3], point.x);
         box[4] = Math.max(box[4], point.y);
         box[5] = Math.max(box[5], point.z);
      }

      return box;
   }
}
