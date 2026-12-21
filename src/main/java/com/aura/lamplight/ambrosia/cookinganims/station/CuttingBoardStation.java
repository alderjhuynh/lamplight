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
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class CuttingBoardStation {
   public static final Identifier ID = CookingAnims.id("cutting_board");
   public static final String BOARD = "board";
   public static final String LAYERS = "layers";
   public static final int MOST_LAYERS = 9;
   public static final String HAND = "hand";
   public static final SlotRef BOARD_SLOT = SlotRef.of("board", 0);
   public static final String DISH = "dish";
   public static final String CUT = "cut";
   public static final String BOOK = "book";
   public static final int BATCH = 16;
   public static final String ACTION_PLACE = "place";
   public static final String BY_USE = "by_use";
   public static final String ACTION_CARVE = "carve";
   public static final String ACTION_CHOP = "chop";
   public static final String ACTION_TAKE = "take";
   public static final String ACTION_ASSEMBLE = "assemble";
   public static final String ACTION_PICK = "pick";
   public static final String ALL = "all";
   public static final String ONE = "one";
   public static final String FROM = "from";
   public static final String AT = "at";
   public static final String AT_X = "at_x";
   public static final String MARK = "mark";
   public static final String MARKS = "marks";
   public static final String SPOTS = "spots";
   public static final String ANGLES = "angles";
   public static final String SPOT = "spot";
   public static final String ANGLE = "angle";
   public static final Identifier EFFECT_CHOPPED = CookingAnims.id("chopped");
   public static final Identifier EFFECT_PLACED = CookingAnims.id("placed");
   public static final Identifier EFFECT_REFUSED = CookingAnims.id("refused");
   public static final Identifier EFFECT_ASSEMBLED = CookingAnims.id("assembled");
   public static final String FINISH = "finish";
   public static final String BLOCK = "block";
   public static final Identifier EFFECT_BOOK = CookingAnims.id("board_book");
   public static final Identifier EFFECT_TAKEN = CookingAnims.id("taken");
   public static final String CARVED = "carved";
   public static final Identifier EFFECT_CARVED = CookingAnims.id("carved");
   public static final String STACK = "stack";
   public static final String DONE = "done";
   public static final String TOOL = "tool";
   public static final String COUNT = "count";
   public static final StationSchema SCHEMA = StationSchema.builder()
      .slots("board", 1, SlotRules.DEFAULT.kept().accepts(stack -> false))
      .slots("layers", 9, SlotRules.DEFAULT.maxStack(16).kept().accepts(stack -> false))
      .slots("hand", 1, SlotRules.DEFAULT)
      .build();
   public static final TagKey<Block> BOARDS = TagKey.create(Registries.BLOCK, CookingAnims.id("cutting_boards"));
   public static final StationType TYPE = Stations.station(ID)
      .block(FarmersDelightContent.CUTTING_BOARD)
      .tag(BOARDS)
      .schema(SCHEMA)
      .logic(BoardLogic::new)
      .orientation(Orientation.PLAYER)
      .openWhen(CuttingBoardStation::opens)
      .idleLogic()
      .build();

   private CuttingBoardStation() {
   }

   public static void register() {
      Stations.register(TYPE);
   }

   public static boolean opens(Player player, BlockPos pos, BlockState state) {
      return !player.isSecondaryUseActive() && KitchenBoard.of(player.level().getBlockEntity(pos)) != null;
   }
}
