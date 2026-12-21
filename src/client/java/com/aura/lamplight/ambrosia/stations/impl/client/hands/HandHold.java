package com.aura.lamplight.ambrosia.stations.impl.client.hands;

import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;

interface HandHold {
   NodeInstance node();

   void follow(HandPose var1);

   default boolean retake(HandPose pose) {
      return false;
   }

   default boolean covers(NodeInstance other) {
      return other == this.node();
   }

   void release();

   void cancel();
}
