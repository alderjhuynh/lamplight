package com.aura.lamplight.ambrosia.stations.api.scene.fx;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.scene.NodeDefinition;
import com.aura.lamplight.ambrosia.stations.api.state.TankContents;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.ApiStatus.Experimental;

@Experimental
public final class Marks {
   public static final Identifier FIRE = StationsMod.id("fire");
   public static final Identifier HOT = StationsMod.id("hot");
   public static final Identifier WET = StationsMod.id("wet");
   public static final Identifier SHARP = StationsMod.id("sharp");

   private Marks() {
   }

   public static Set<Identifier> of(NodeDefinition node, TankContents contents) {
      List<Identifier> own = node.feedback().marks();
      if (!node.tank().isEmpty() && contents != null && !contents.isEmpty()) {
         Set<Identifier> marks = new LinkedHashSet<>(own);
         marks.add(WET);
         contents.portions().forEach(portion -> marks.add(portion.liquid()));
         return marks;
      } else {
         return own.isEmpty() ? Set.of() : Set.copyOf(own);
      }
   }
}
