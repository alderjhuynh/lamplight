package com.aura.lamplight.ambrosia.cookinganims.station;

import com.aura.lamplight.ambrosia.stations.api.Stations;
import com.aura.lamplight.ambrosia.stations.api.state.SlotRef;
import com.aura.lamplight.ambrosia.stations.api.state.SlotRules;
import com.aura.lamplight.ambrosia.stations.api.state.StationSchema;
import com.aura.lamplight.ambrosia.stations.api.station.StationType;
import com.aura.lamplight.ambrosia.stations.api.station.StationType.Orientation;
import com.aura.lamplight.ambrosia.cookinganims.FarmersDelightContent;
import com.aura.lamplight.ambrosia.cookinganims.CookingAnims;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

public final class SkilletStation {
   public static final Identifier ID = CookingAnims.id("skillet");
   public static final String PAN = "pan";
   public static final String HAND = "hand";
   public static final SlotRef PAN_SLOT = SlotRef.of("pan", 0);
   public static final String DOWN = "down";
   public static final String UP = "up";
   public static final String BATCH = "batch";
   public static final String BY_HAND = "by_hand";
   public static final String READY = "ready";
   public static final String HEATED = "heated";
   public static final String ACTION_PLACE = "place";
   public static final String ACTION_TOSS = "toss";
   public static final String ACTION_TAKE = "take";
   public static final String ONE = "one";
   public static final String FROM = "from";
   public static final String STRENGTH = "strength";
   public static final Identifier EFFECT_PLACED = CookingAnims.id("skillet_placed");
   public static final Identifier EFFECT_REFUSED = CookingAnims.id("skillet_refused");
   public static final Identifier EFFECT_TOSSED = CookingAnims.id("tossed");
   public static final Identifier EFFECT_UNTOSSED = CookingAnims.id("untossed");
   public static final Identifier EFFECT_TAKEN = CookingAnims.id("skillet_taken");
   public static final Identifier EFFECT_FRIED = CookingAnims.id("fried");
   public static final String STACK = "stack";
   public static final String TO_COOK = "to_cook";
   public static final String IN_PAN = "in_pan";
   public static final StationSchema SCHEMA = StationSchema.builder()
      .slots("pan", 1, SlotRules.DEFAULT.kept().accepts(stack -> false))
      .slots("hand", 1, SlotRules.DEFAULT)
      .build();
   public static final StationType TYPE = Stations.station(ID)
      .block(FarmersDelightContent.SKILLET)
      .schema(SCHEMA)
      .logic(SkilletLogic::new)
      .orientation(Orientation.BLOCK)
      .openWhen(SkilletStation::opens)
      .hidesBlock()
      .idleLogic()
      .build();

   private SkilletStation() {
   }

   public static void register() {
      Stations.register(TYPE);
   }

   private static boolean opens(Player player, BlockPos pos, BlockState state) {
      return !player.isSecondaryUseActive();
   }
}
