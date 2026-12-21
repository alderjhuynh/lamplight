package com.aura.lamplight.ambrosia.stations.impl.client.fx;

import com.aura.lamplight.ambrosia.stations.api.scene.NodeDefinition;
import com.aura.lamplight.ambrosia.stations.api.scene.TankBinding;
import com.aura.lamplight.ambrosia.stations.api.scene.fx.Marks;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import java.util.Set;
import net.minecraft.resources.Identifier;

public final class Exposure {
   private Exposure() {
   }

   public static Set<Identifier> marks(ClientStation station, String node) {
      NodeInstance instance = node != null && station.scene() != null ? station.scene().node(node) : null;
      if (instance == null) {
         return Set.of();
      }

      NodeDefinition definition = instance.definition();
      TankBinding tank = definition.tank().orElse(null);
      return Marks.of(definition, tank == null ? null : station.state().getTank(tank.tank()));
   }

   public static boolean canBeMarked(NodeDefinition node) {
      return !node.feedback().marks().isEmpty() || node.tank().isPresent();
   }
}
