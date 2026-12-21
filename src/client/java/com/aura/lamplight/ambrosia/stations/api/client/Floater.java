package com.aura.lamplight.ambrosia.stations.api.client;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import net.minecraft.resources.Identifier;

public record Floater(Identifier sprite, int color, float size, boolean solid) {
   public static final Identifier COIN = StationsMod.id("block/bits/coin");
   public static final Identifier CHUNK = StationsMod.id("block/bits/chunk");
   public static final Identifier NUGGET = StationsMod.id("block/bits/nugget");
   public static final Identifier SHRED = StationsMod.id("block/bits/shred");
   public static final Identifier LEAF = StationsMod.id("block/bits/leaf");
   public static final Identifier DROP = StationsMod.id("block/bits/drop");

   public Floater(Identifier sprite, int color, float size) {
      this(sprite, color, size, true);
   }
}
