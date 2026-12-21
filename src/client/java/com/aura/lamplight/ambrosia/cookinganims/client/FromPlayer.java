package com.aura.lamplight.ambrosia.cookinganims.client;

import com.aura.lamplight.ambrosia.stations.api.client.StationView;
import java.util.Optional;
import org.joml.Vector3f;
import org.joml.Vector3fc;

final class FromPlayer {
   private static final float BOTTOM = 0.97F;
   private static final float SPREAD = 0.05F;

   private FromPlayer() {
   }

   static Vector3f offset(StationView view, float height, int index, int count) {
      Optional<Vector3f> start = point(view, height, index, count);
      Optional<Vector3f> middle = view.screenOn(0.5F, 0.5F, height);
      return !start.isEmpty() && !middle.isEmpty() ? start.get().sub((Vector3fc)middle.get()).mul(1.0F, 0.0F, 1.0F) : new Vector3f();
   }

   static boolean byHand(StationView view) {
      return view.trackedHand().isPresent();
   }

   static Optional<Vector3f> point(StationView view, float height, int index, int count) {
      return view.screenOn(0.5F + (index - (count - 1) / 2.0F) * 0.05F, 0.97F, height);
   }
}
