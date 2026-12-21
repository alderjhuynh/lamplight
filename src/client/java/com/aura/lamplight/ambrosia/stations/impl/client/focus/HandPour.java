package com.aura.lamplight.ambrosia.stations.impl.client.focus;

import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import com.aura.lamplight.ambrosia.stations.api.scene.TankBinding;
import com.aura.lamplight.ambrosia.stations.api.state.TankContents;
import com.aura.lamplight.ambrosia.stations.api.state.TankSpec;
import com.aura.lamplight.ambrosia.stations.impl.action.StationAction;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import com.aura.lamplight.ambrosia.stations.impl.liquid.LiquidVolume;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class HandPour {
   private static final float POUR_STEP = 0.1F;
   private static final float ABOVE = 12.0F;
   private final ClientStation station;
   private final NodeInstance held;
   private final NodeInstance source;
   private NodeInstance target;
   private boolean running;
   private float clock;
   private float debt;
   private float soundClock;

   private HandPour(ClientStation station, NodeInstance held, NodeInstance source) {
      this.station = station;
      this.held = held;
      this.source = source;
   }

   public static HandPour of(ClientStation station, NodeInstance held) {
      NodeInstance source = held.pourer();
      return source == null ? null : new HandPour(station, held, source);
   }

   public float step(float dt) {
      TankBinding from = this.source.definition().tank().get();
      float head = this.liquidOverSpout(from);
      Vector3f spout = this.source.matrix().transformPosition(new Vector3f(from.spout().get()));
      NodeInstance under = head > 0.0F ? this.findUnder(from, spout) : null;
      if (under != this.target) {
         this.stop();
         this.target = under;
      }

      float flow = under == null ? 0.0F : Math.min(1.0F, head / headScale(from));
      boolean now = flow > 0.0F;
      if (now != this.running) {
         this.running = now;
         this.station.onEvent(new SceneEvent.Pour(this.source.id(), this.target.id(), now));
      }

      if (!now) {
         return 0.0F;
      }

      this.station.pourStreams().feed(this.source, this.target, flow);
      TankBinding to = this.target.definition().tank().get();
      TankSpec fromSpec = this.station.type().schema().tanks().get(from.tank());
      TankSpec toSpec = this.station.type().schema().tanks().get(to.tank());
      if (fromSpec != null && toSpec != null) {
         this.debt = this.debt + Math.min(fromSpec.pourRate(), toSpec.pourRate()) * flow * dt;
         this.clock += dt;
         if (this.clock >= 0.1F) {
            this.clock -= 0.1F;
            int amount = (int)this.debt;
            if (amount > 0) {
               this.debt -= amount;
               this.station.perform(new StationAction.Pour(from.tank(), to.tank(), amount));
            }
         }
      }

      this.soundClock -= dt;
      if (this.soundClock <= 0.0F) {
         this.soundClock = 0.45F;
         UiSounds.pour(this.source.id(), this.target.worldPosition(), flow, this.target.liquid() == null ? 0.0F : this.target.liquid().fraction());
      }

      return flow;
   }

   public void stop() {
      if (this.running && this.target != null) {
         this.station.onEvent(new SceneEvent.Pour(this.source.id(), this.target.id(), false));
      }

      this.running = false;
      this.debt = 0.0F;
      this.clock = 0.0F;
   }

   private NodeInstance findUnder(TankBinding from, Vector3fc spout) {
      TankContents contents = this.station.state().getTank(from.tank());
      NodeInstance best = null;
      float bestDistance = Float.MAX_VALUE;

      for (NodeInstance other : this.station.scene().nodes()) {
         if (!other.definition().tank().isEmpty() && other.isVisible() && !this.isPartOfHeld(other)) {
            TankBinding to = other.definition().tank().get();
            TankSpec spec = this.station.type().schema().tanks().get(to.tank());
            if (spec != null
               && !to.tank().equals(from.tank())
               && !contents.isEmpty()
               && this.station.state().getTank(to.tank()).amount() < spec.capacity()
               && contents.portions().stream().allMatch(portion -> spec.accepts().test(portion.liquid()))) {
               float[] box = CarryContacts.bounds(other, to.inner());
               float x = (box[0] + box[3]) / 2.0F;
               float z = (box[2] + box[5]) / 2.0F;
               float radius = Math.max(box[3] - box[0], box[5] - box[2]) / 2.0F + from.pourRange();
               float aside = (float)Math.hypot(spout.x() - x, spout.z() - z);
               if (!(aside > radius) && !(spout.y() < box[1]) && !(spout.y() > box[4] + 12.0F) && aside < bestDistance) {
                  bestDistance = aside;
                  best = other;
               }
            }
         }
      }

      return best;
   }

   private boolean isPartOfHeld(NodeInstance other) {
      for (NodeInstance at = other; at != null; at = at.parent()) {
         if (at == this.held) {
            return true;
         }
      }

      return false;
   }

   private float liquidOverSpout(TankBinding from) {
      Box inner = from.inner();
      TankSpec spec = this.station.type().schema().tanks().get(from.tank());
      if (spec != null && spec.capacity() > 0) {
         float cx = (inner.from().x() + inner.to().x()) / 2.0F;
         float cy = (inner.from().y() + inner.to().y()) / 2.0F;
         float cz = (inner.from().z() + inner.to().z()) / 2.0F;
         Vector3f up = this.source.matrix().invert(new Matrix4f()).transformDirection(new Vector3f(0.0F, 1.0F, 0.0F)).normalize();
         float fill = Math.min(1.0F, (float)this.station.state().getTank(from.tank()).amount() / spec.capacity());
         if (fill <= 0.0F) {
            return -1.0F;
         }

         float level = LiquidVolume.level(
            (inner.to().x() - inner.from().x()) / 2.0F,
            (inner.to().y() - inner.from().y()) / 2.0F,
            (inner.to().z() - inner.from().z()) / 2.0F,
            up.x,
            up.y,
            up.z,
            fill
         );
         Vector3fc spout = from.spout().get();
         return level - up.dot(spout.x() - cx, spout.y() - cy, spout.z() - cz);
      } else {
         return -1.0F;
      }
   }

   private static float headScale(TankBinding from) {
      return Math.max(0.8F, (from.inner().to().y() - from.inner().from().y()) * 0.12F);
   }
}
