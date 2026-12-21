package com.aura.lamplight.ambrosia.cookinganims.client;

import com.aura.lamplight.ambrosia.stations.api.client.StationsParticles;
import com.aura.lamplight.ambrosia.stations.api.client.HandFeel;
import com.aura.lamplight.ambrosia.stations.api.client.MeshShape;
import com.aura.lamplight.ambrosia.stations.api.client.NodeView;
import com.aura.lamplight.ambrosia.stations.api.client.StationBehavior;
import com.aura.lamplight.ambrosia.stations.api.client.StationView;
import com.aura.lamplight.ambrosia.stations.api.client.TrackedHand;
import com.aura.lamplight.ambrosia.stations.api.client.MeshShape.Builder;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent.Click;
import com.aura.lamplight.ambrosia.stations.api.scene.Visual;
import com.aura.lamplight.ambrosia.stations.api.state.StationState;
import com.aura.lamplight.ambrosia.stations.api.state.StationState.Changes;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneDraw;
import com.aura.lamplight.client.mixin.ambrosia.stations.ItemStackRenderStateAccessor;
import com.aura.lamplight.ambrosia.cookinganims.Clamp;
import com.aura.lamplight.ambrosia.cookinganims.FarmersDelightContent;
import com.aura.lamplight.ambrosia.cookinganims.ItemNbt;
import com.aura.lamplight.ambrosia.cookinganims.RecipeParts;
import com.aura.lamplight.ambrosia.cookinganims.assembly.AssemblyRecipes;
import com.aura.lamplight.ambrosia.cookinganims.assembly.BoardDishes;
import com.aura.lamplight.ambrosia.cookinganims.station.BoardLogic;
import com.aura.lamplight.ambrosia.cookinganims.station.ChoppingBlockStation;
import com.aura.lamplight.ambrosia.cookinganims.station.Cutting;
import com.aura.lamplight.ambrosia.cookinganims.station.CuttingBoardStation;
import com.aura.lamplight.ambrosia.cookinganims.station.KitchenBoard;
import com.aura.lamplight.ambrosia.cookinganims.station.KitchenStump;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class BoardBehavior implements StationBehavior {
   private static final float BOARD_TOP = 1.0F;
   private static final float BASE_X = 6.5F;
   private static final float BASE_Z = 8.0F;
   private static final float STUMP_TOP = 8.0F;
   private static final float STUMP_X = 8.0F;
   private static final float SPLIT_TIP = 58.0F;
   private static final float SPLIT_SLIDE = 0.5F;
   private static final float SPLIT_FALL = 0.26F;
   private static final float SPLIT_REST = 0.3F;
   private static final float SPLIT_GAP = 0.25F;
   private static final float ITEM_SIZE = 10.0F;
   private static final float LAYER_SIZE = 9.0F;
   private static final float GAP = 0.8F;
   private static final float GAP_TIME = 0.12F;
   private static final float REACH = 4.0F;
   private static final float HOVER = 2.4F;
   private static final float REST_HEIGHT = 4.0F;
   private static final float REST_Z = -6.0F;
   private static final float CHOP_DOWN = 0.05F;
   private static final float CHOP_UP = 0.14F;
   private static final float EDGE = 1.0F;
   private static final float MARK_WIDTH = 0.16F;
   private static final float DASH = 0.6F;
   private static final float DASH_GAP = 0.45F;
   private static final float SNAP = 1.4F;
   private static final int MARK_COLOR = -1593835521;
   private static final float BLOCK_SCALE = 0.65F;
   private static final float BLOCK_SIZE = 5.2F;
   private static final Identifier WHITE = Identifier.fromNamespaceAndPath("minecraft", "block/white_concrete");
   private static final float MELT_TIME = 0.28F;
   private static final float POP_TIME = 0.35F;
   private static final float POP_HEIGHT = 1.6F;
   private static final float TOSS_HEIGHT = 4.0F;
   private static final float TOSS_TIME = 0.42F;
   private static final float TOSS_REST = 0.12F;
   private static final float TOSS_JERK = 0.9F;
   private static final float TOSS_JERK_TIME = 0.16F;
   private static final float TOSS_TILT = 12.0F;
   private static final float TOSS_TUMBLE = 40.0F;
   private static final float ROLL_GATHER = 0.12F;
   private static final int ROLLS = 3;
   private static final float ROLL_STROKE = 0.14F;
   private static final float ROLL_TRAVEL = 1.6F;
   private static final float ROLL_TURN = 25.0F;
   private static final float SKEWER_SLIDE = 0.18F;
   private static final float SKEWER_STAGGER = 0.1F;
   private static final float SKEWER_PUSH = 0.16F;
   private static final float SKEWER_FIRST = 0.12F;
   private static final float SKEWER_LAST = 0.62F;
   private static final float SKEWER_STAND = -60.0F;
   private static final float SKEWER_SCALE = 0.7F;
   private static final float ARRANGE_SLIDE = 0.18F;
   private static final float ARRANGE_STAGGER = 0.08F;
   private static final float ARRANGE_RING = 2.4F;
   private static final float ARRANGE_SCALE = 0.8F;
   private static final float LID_LIFT = 0.16F;
   private static final float LID_CLOSE = 0.16F;
   private static final float LID_PRESS = 0.1F;
   private static final float LID_HEIGHT = 3.0F;
   private static final float SHAPE_GATHER = 0.14F;
   private static final float SHAPE_LAY = 0.12F;
   private static final float SHAPE_PRESS = 0.1F;
   private static final float FREEZE_GATHER = 0.2F;
   private static final float FREEZE_SET = 0.3F;
   private static final float FREEZE_AT = 0.28F;
   private static final int FROST = -1510145;
   private static final float POUR_SIZE = 5.0F;
   private static final float POUR_HEIGHT = 4.0F;
   private static final float EGG_SIZE = 3.6F;
   private static final float KNOCK_ASIDE = 5.5F;
   private static final float FILM_SHARE = 0.85F;
   private static final float FILM_THICK = 0.12F;
   private static final float KNEAD_PRESS = 0.12F;
   private static final int KNEAD_PUSHES = 3;
   private static final float KNEAD_PUSH = 0.09F;
   private static final float KNEAD_TURN = 22.0F;
   private static final float KNEAD_SPREAD = 1.2F;
   private static final float LAYER_STEP = 0.65F;
   private static final float LAND_TIME = 0.2F;
   private static final float UNDER_LIFT_TIME = 0.16F;
   private static final float LAND_HOP = 0.8F;
   private static final float SETTLE_TIME = 0.12F;
   private static final float SETTLE_HOP = 0.25F;
   private static final int FLOUR = -1186868;
   private static final int OFFERED = -1929379841;
   private static final float LAYER_STAGGER = 0.16F;
   private static final float PLAYER_LAND_TIME = 0.32F;
   private static final float DROP_HEIGHT = 3.0F;
   private static final float FROM_CURSOR = 10.0F;
   private static final float LIFT_TIME = 0.1F;
   private static final float LIFT_HEIGHT = 2.5F;
   private static final float AWAY_TIME = 0.2F;
   private static final float CARVED_X = 8.0F;
   private static final float CARVED_Y = 2.67F;
   private static final float CARVED_SCALE = 0.6F;
   private static final float PULL_HEIGHT = 5.0F;
   private static final float PULL_TIME = 0.18F;
   private static final float BOUNCE_DOWN = 0.09F;
   private static final float BOUNCE_UP = 0.22F;
   private static final int GHOSTS = 3;
   private static final float PENDING_WAIT = 1.0F;
   private static final float MARK_FADE = 0.18F;
   private static final float DUG = 0.14F;
   private static final float WEAR_TIME = 0.12F;
   private static final float BLOCK_MARGIN = 1.2F;
   private ItemStack shownItem = ItemStack.EMPTY;
   private List<ItemVoxels.Cut> shownCuts = List.of();
   private float gap = 0.8F;
   private boolean opening;
   private final ItemStack[] shownLayers = new ItemStack[9];
   private boolean whole;
   private final List<ItemStack> lastLayers = new ArrayList<>();
   private final float[] restX = new float[9];
   private final float[] restY = new float[9];
   private final float[] restZ = new float[9];
   private float melting = Float.NaN;
   private final boolean stump;
   private final float top;
   private final float baseX;
   private final BoardBook pages;
   private final RecipeBook book;
   private final UsableCache usable = new UsableCache();
   private int usableFor = -1;
   private Item knife;
   private final float[] logCuts = new float[ChoppingBlockStation.SPLIT_PLAN.marks()];
   private int drawnLogCuts;
   private float knifeX;
   private float knifeZ = -6.0F;
   private float knifeAngle;
   private float knifeY = 4.0F;
   private float chopAge = Float.NaN;
   private int overMark = -1;
   private int pendingChops;
   private int answeredMarks;
   private float pendingSince;
   private int drawnMarks = -1;
   private float markFade = 1.0F;
   private ItemStack lastCut = ItemStack.EMPTY;
   private float pourUntil;
   private ItemStack planned;
   private Identifier plannedCut;
   private Cutting.Plan plan;
   private final List<ItemVoxels.Cut> lastCuts = new ArrayList<>();
   private boolean quiet = true;
   private int ghost;
   private float bouncing;
   private ToolStroke stroke = ToolStroke.CUT;
   private float strokeAge = Float.NaN;
   private int strokeMark = -1;
   private boolean strokeSent;
   private int snipsHeard;
   private Item strokeTool;
   private Item shownTool;
   private float strokeHeight;
   private float toolX;
   private float toolZ = -6.0F;
   private float toolYaw;
   private float snipFrom;
   private float snipTo;
   private final float[] markEnds = new float[2];
   private ItemStack lastShown = ItemStack.EMPTY;
   private int crackStage;
   private float wornScale = 1.0F;
   private float clock;
   private float itemRestY;
   private final List<BoardBehavior.Step> steps = new ArrayList<>();
   private float middleX = 6.5F;
   private float middleZ = 8.0F;
   private int workTurn = -1;
   private KitchenMotions.Motion handMotion;
   private static final float HOLD_BESIDE = 1.5F;
   private static final float HOLD_ABOVE = 3.0F;
   private static final float HOLDING_FEEL = 0.5F;
   private static final float SLIDE = 0.9F;
   private static final float SLIDE_TIME = 0.07F;
   private static final float SLIDE_REST = 0.25F;
   private static final float SLIDE_BACK = 0.3F;
   private boolean steadying;
   private float slidBackAt = Float.NaN;
   private static final float BLADE_HEEL = 0.5F;
   private static final float BLADE_REACH = 5.0F;
   private static final float BLADE_ARM = 1.0F;
   private static final float BLADE_TOUCH = 0.3F;
   private static final float BLADE_SPEED = 4.0F;
   private static final float SLICE_SPEED = 10.0F;
   private static final float SPEED_EASE = 30.0F;
   private static final float BLADE_LOST = 0.25F;
   private static final float BOARD_TOUCH = 0.75F;
   private static final float FEEL_EVERY = 0.05F;
   private static final float THROUGH_FEEL = 0.3F;
   private static final float THROUGH_FULL = 120.0F;
   private boolean bladeInside;
   private int insideMark;
   private float insideX;
   private float insideZ;
   private float feltAt;
   private static final float BLADE_SNAP = 3.0F;
   private boolean bladeArmed;
   private Vector3f lastHeel;
   private Vector3f lastPoint;
   private float bladeSeenAt;
   private float downSpeed;
   private float alongSpeed;
   private static final float LONG_LEAN = (float) (Math.PI / 9);
   private static final float LONG = 1.4F;

   public BoardBehavior(StationView view) {
      this(view, false);
   }

   public BoardBehavior(StationView view, boolean stump) {
      this.stump = stump;
      this.top = stump ? 8.0F : 1.0F;
      this.baseX = stump ? 8.0F : 6.5F;
      this.middleX = this.baseX;
      this.pages = new BoardBook(stump);
      this.book = new RecipeBook(this.pages);
      Arrays.fill(this.shownLayers, ItemStack.EMPTY);
   }

   private void placeWork(StationView view) {
      BlockState state = view.level().getBlockState(view.pos());
      int turn = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
         ? yaw(view.facing()) - yaw((Direction)state.getValue(BlockStateProperties.HORIZONTAL_FACING))
         : 0;
      turn = Math.floorMod(turn, 360);
      if (turn != this.workTurn) {
         this.workTurn = turn;
         float angle = turn * (float) (Math.PI / 180.0);
         this.middleX = 8.0F + (this.baseX - 8.0F) * Mth.cos(angle);
         this.middleZ = 8.0F - (this.baseX - 8.0F) * Mth.sin(angle);
         float x = this.middleX - this.baseX;
         float z = this.middleZ - 8.0F;
         view.node("work").ifPresent(node -> node.moveTo(x, 0.0F, z, 0.0F));
      }
   }

   private static int yaw(Direction facing) {
      return switch (facing) {
         case EAST -> 90;
         case SOUTH -> 180;
         case WEST -> 270;
         default -> 0;
      };
   }

   public void onSceneReady(StationView view) {
      this.workTurn = -1;
      this.placeWork(view);
      this.shownItem = ItemStack.EMPTY;
      Arrays.fill(this.shownLayers, ItemStack.EMPTY);
      this.knife = null;
      this.shownTool = null;
      this.strokeAge = Float.NaN;
      this.crackStage = 0;
      this.wornScale = 1.0F;
      this.steps.clear();
      this.quiet = true;
      view.node("book_open").ifPresent(node -> node.setPainter(this.book));
      this.refresh(view);
   }

   public void onOpen(StationView view) {
      this.book.opened(view);
      this.usable.clear();
      view.setInventoryFilter(stack -> this.usable.test(stack, it -> this.usable(view, it)));
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null && view.openedByUse()) {
         this.useHeld(view, player);
      }
   }

   private void useHeld(StationView view, LocalPlayer player) {
      ItemStack held = player.getMainHandItem();
      if (!held.isEmpty() && player.inventoryMenu.getCarried().isEmpty() && !isTool(view, held)) {
         CompoundTag how = new CompoundTag();
         how.putInt("from", player.getInventory().getSelectedSlot());
         how.putBoolean("by_use", true);
         view.sendAction("place", how);
      }
   }

   public void onClose(StationView view) {
      this.book.shut(view);
      this.pendingChops = 0;
      this.strokeAge = Float.NaN;
      this.refresh(view);
   }

   public void onStateChanged(StationView view, Changes changes) {
      int marks = view.state().data().getIntOr("marks", 0);
      if (changes.slots().contains(CuttingBoardStation.BOARD_SLOT) || marks < this.answeredMarks) {
         this.pendingChops = 0;
      } else if (marks > this.answeredMarks) {
         this.pendingChops = Math.max(0, this.pendingChops - (marks - this.answeredMarks));
      }

      this.answeredMarks = marks;
      this.refresh(view);
   }

   private void refresh(StationView view) {
      StationState state = view.state();
      ItemStack onBoard = carved(view) ? ItemStack.EMPTY : state.getItem(CuttingBoardStation.BOARD_SLOT);
      List<ItemVoxels.Cut> cuts = this.cutsMade(view, onBoard);
      if (!ItemStack.matches(onBoard, this.shownItem) || !cuts.equals(this.shownCuts)) {
         if (cuts.size() > this.shownCuts.size() && ItemStack.isSameItemSameComponents(onBoard, this.shownItem)) {
            this.gap = 0.0F;
            this.opening = true;
         }

         boolean landed = !this.quiet
            && !onBoard.isEmpty()
            && Arrays.stream(this.shownLayers).allMatch(ItemStack::isEmpty)
            && (this.shownItem.isEmpty() || ItemStack.isSameItemSameComponents(onBoard, this.shownItem) && onBoard.getCount() > this.shownItem.getCount());
         this.shownItem = onBoard.copy();
         this.shownCuts = cuts;
         if (!cuts.isEmpty()) {
            this.lastCut = onBoard.copyWithCount(1);
            this.lastCuts.clear();
            this.lastCuts.addAll(cuts);
         }

         if (!onBoard.isEmpty()) {
            this.lastShown = onBoard.copyWithCount(1);
         }

         this.drawItem(view);
         if (landed) {
            boolean flat = ItemVoxels.icon(onBoard).isPresent();
            view.node(flat ? "item" : this.blockNode(view)).ifPresent(node -> this.land(view, node, 0.0F, flat ? this.pileLift() : 0.0F, 0.0F));
         }

         view.node("pile").ifPresent(pile -> {
            pile.setVisible(onBoard.getCount() > 1 && Float.isNaN(this.melting));
            if (onBoard.getCount() > 1) {
               pile.setShape(shape(onBoard, 10.0F, List.of(), 0.0F), sprite(onBoard));
               pile.setTint(dyed(onBoard));
            }
         });
      }

      List<ItemStack> layers = BoardLogic.layers(state);
      this.liftForABase(view, layers);
      int arriving = 0;

      for (int i = 0; i < 9 && Float.isNaN(this.melting) && !this.quiet; i++) {
         ItemStack layer = i < layers.size() ? layers.get(i) : ItemStack.EMPTY;
         arriving += this.shownLayers[i].isEmpty() && !layer.isEmpty() ? 1 : 0;
      }

      boolean together = arriving > 1;
      int landing = 0;

      for (int i = 0; i < 9 && Float.isNaN(this.melting); i++) {
         ItemStack layer = i < layers.size() ? layers.get(i) : ItemStack.EMPTY;
         if (!ItemStack.isSameItemSameComponents(layer, this.shownLayers[i])) {
            boolean arrives = together && this.shownLayers[i].isEmpty() && !layer.isEmpty();
            this.shownLayers[i] = layer.copy();
            int index = i;
            int order = arrives ? landing++ : 0;
            float delay = order * 0.16F;
            view.node("layer_" + i).ifPresent(node -> {
               node.setVisible(!layer.isEmpty() && !arrives);
               if (!layer.isEmpty()) {
                  this.dress(node, index, layer, layers);
                  node.rotateTo(0.0F, turn(index), 0.0F, 0.0F);
                  node.moveTo(jitterX(index), 0.0F, jitterZ(index), 0.0F);
                  if (arrives) {
                     this.after(delay, () -> {
                        if (ItemStack.isSameItemSameComponents(this.shownLayers[index], layer)) {
                           node.setVisible(true);
                           this.arrives(view, node, index, layer, true);
                        }
                     });
                  } else if (!this.quiet) {
                     this.arrives(view, node, index, layer, false);
                  }
               }
            });
         }
      }

      float lastLanded = landing > 0 ? (landing - 1) * 0.16F + 0.32F : 0.0F;
      if (!layers.isEmpty() && Float.isNaN(this.melting)) {
         this.lastLayers.clear();
         layers.forEach(layer -> this.lastLayers.add(layer.copy()));
      }

      boolean nowWhole = !state.data().getString("dish").isEmpty();
      if (nowWhole && !this.whole) {
         int count = layers.size();
         Runnable settle = () -> {
            for (int i = 0; i < count; i++) {
               int index = i;
               view.node("layer_" + i).ifPresent(node -> node.hopTo(jitterX(index), 0.0F, jitterZ(index), 0.25F, 0.12F));
            }

            view.playSound(FarmersDelightContent.BOARD_PLACE, "surface", 0.5F, 0.8F);
         };
         if (lastLanded > 0.0F) {
            this.after(lastLanded, settle);
         } else {
            settle.run();
         }
      }

      this.whole = nowWhole;
      this.quiet = false;
      this.drawWear(view);
   }

   private void liftForABase(StationView view, List<ItemStack> layers) {
      int shown = 0;

      while (shown < 9 && !this.shownLayers[shown].isEmpty()) {
         shown++;
      }

      if (!this.quiet && Float.isNaN(this.melting) && shown != 0 && layers.size() > shown && !ItemStack.matches(layers.get(0), this.shownLayers[0])) {
         for (int i = 0; i < shown; i++) {
            if (!ItemStack.matches(layers.get(i + 1), this.shownLayers[i])) {
               return;
            }
         }

         for (int i = shown; i >= 1; i--) {
            ItemStack layer = layers.get(i);
            this.shownLayers[i] = layer.copy();
            int index = i;
            view.node("layer_" + i).ifPresent(node -> {
               node.setVisible(true);
               this.dress(node, index, layer, layers);
               node.rotateTo(0.0F, turn(index - 1), 0.0F, 0.0F);
               node.moveTo(jitterX(index - 1), -0.65F, jitterZ(index - 1), 0.0F);
               node.rotateTo(0.0F, turn(index), 0.0F, 0.16F);
               node.moveTo(jitterX(index), 0.0F, jitterZ(index), 0.16F);
            });
         }

         this.shownLayers[0] = ItemStack.EMPTY;
      }
   }

   private void drawWear(StationView view) {
      boolean block = !this.shownItem.isEmpty() && ItemVoxels.icon(this.shownItem).isEmpty();
      ToolStroke how = block ? this.stroke(view, this.shownItem, ItemStack.EMPTY) : ToolStroke.CUT;
      int marks = this.plan(view, this.shownItem).marks();
      int done = block ? Math.min(marks, view.state().data().getIntOr("marks", 0) + this.pendingChops) : 0;
      int stage = (how == ToolStroke.SMASH || how == ToolStroke.CHOP) && done > 0 ? Clamp.clamp(Math.round(9.0F * done / marks), 1, 9) : 0;
      if (stage != this.crackStage) {
         this.crackStage = stage;
         view.node("item_crack").ifPresent(node -> {
            node.setVisible(stage > 0);
            if (stage > 0) {
               Identifier crack = Identifier.withDefaultNamespace("block/destroy_stage_" + stage);
               node.setShape(cube(4.1F), crack);
            }
         });
      }

      float scale = how == ToolStroke.DIG ? 1.0F - 0.14F * done : 1.0F;
      if (scale != this.wornScale) {
         this.wornScale = scale;
         view.node("item_block").ifPresent(node -> {
            node.scaleTo(scale, 0.12F);
            if (scale < 1.0F) {
               node.moveTo(0.0F, -2.6F * (1.0F - scale), 0.0F, 0.12F);
            }
         });
      }
   }

   private static MeshShape cube(float h) {
      Builder shape = MeshShape.builder();
      shape.corner(-h, h, -h, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F)
         .corner(-h, h, h, 0.0F, 1.0F, 0.0F, 1.0F, 0.0F)
         .corner(h, h, h, 1.0F, 1.0F, 0.0F, 1.0F, 0.0F)
         .corner(h, h, -h, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F);
      shape.corner(-h, -h, -h, 0.0F, 0.0F, 0.0F, -1.0F, 0.0F)
         .corner(h, -h, -h, 1.0F, 0.0F, 0.0F, -1.0F, 0.0F)
         .corner(h, -h, h, 1.0F, 1.0F, 0.0F, -1.0F, 0.0F)
         .corner(-h, -h, h, 0.0F, 1.0F, 0.0F, -1.0F, 0.0F);
      shape.corner(-h, h, h, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F)
         .corner(-h, -h, h, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F)
         .corner(h, -h, h, 1.0F, 1.0F, 0.0F, 0.0F, 1.0F)
         .corner(h, h, h, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F);
      shape.corner(h, h, -h, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F)
         .corner(h, -h, -h, 0.0F, 1.0F, 0.0F, 0.0F, -1.0F)
         .corner(-h, -h, -h, 1.0F, 1.0F, 0.0F, 0.0F, -1.0F)
         .corner(-h, h, -h, 1.0F, 0.0F, 0.0F, 0.0F, -1.0F);
      shape.corner(h, h, h, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F)
         .corner(h, -h, h, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F)
         .corner(h, -h, -h, 1.0F, 1.0F, 1.0F, 0.0F, 0.0F)
         .corner(h, h, -h, 1.0F, 0.0F, 1.0F, 0.0F, 0.0F);
      shape.corner(-h, h, -h, 0.0F, 0.0F, -1.0F, 0.0F, 0.0F)
         .corner(-h, -h, -h, 0.0F, 1.0F, -1.0F, 0.0F, 0.0F)
         .corner(-h, -h, h, 1.0F, 1.0F, -1.0F, 0.0F, 0.0F)
         .corner(-h, h, h, 1.0F, 0.0F, -1.0F, 0.0F, 0.0F);
      return shape.build();
   }

   private static float turn(int layer) {
      return layer == 0 ? 0.0F : (layer * 7919 % 31 - 15) * 1.1F;
   }

   private static float jitterX(int layer) {
      return (layer * 4513 % 7 - 3) * 0.12F;
   }

   private static float jitterZ(int layer) {
      return (layer * 2971 % 7 - 3) * 0.12F;
   }

   private void keepOnPile(StationView view) {
      view.node("item").ifPresent(item -> {
         float want = this.pileLift();
         if (!item.isMoving() && Math.abs(want - this.itemRestY) > 0.001F) {
            item.moveTo(0.0F, want, 0.0F, 0.08F);
            this.itemRestY = want;
         }
      });
   }

   private float pileLift() {
      return this.shownItem.getCount() > 1 ? 0.65F : 0.0F;
   }

   private void land(StationView view, NodeView node, float x, float y, float z) {
      Vector3f from = fromHand(view, node, y + 3.0F);
      node.moveTo(from.x, from.y, from.z, 0.0F);
      node.hopTo(x, y, z, 0.8F, 0.2F);
      this.after(0.2F, () -> node.hopTo(x, y, z, 0.25F, 0.12F));
   }

   private void landFromPlayer(StationView view, NodeView node, float x, float y, float z) {
      Vector3f from = FromPlayer.offset(view, this.top + 3.0F, 0, 1);
      node.moveTo(x + from.x, y + 3.0F, z + from.z, 0.0F);
      node.hopTo(x, y, z, 2.0F, 0.32F);
      this.after(0.32F, () -> node.hopTo(x, y, z, 0.25F, 0.12F));
   }

   private static Vector3f fromHand(StationView view, NodeView node, float height) {
      Vector3f home = new Vector3f(node.definition().transform().pos());
      Optional<Vector3f> cursor = view.isFocused() ? view.cursorOn(home.y + height) : Optional.empty();
      if (cursor.isEmpty()) {
         return new Vector3f(0.0F, height, 0.0F);
      }

      Vector3f away = new Vector3f(cursor.get().x - home.x, 0.0F, cursor.get().z - home.z);
      if (away.length() > 10.0F) {
         away.normalize(10.0F);
      }

      return away.add(0.0F, height, 0.0F);
   }

   private void after(float seconds, Runnable run) {
      this.steps.add(new BoardBehavior.Step(this.clock + seconds, run));
   }

   private Optional<NodeView> ghost(StationView view, ItemStack stack, float size) {
      this.ghost = (this.ghost + 1) % 3;
      Optional<NodeView> node = view.node("lift_" + this.ghost);
      node.ifPresent(it -> {
         Optional<ItemVoxels.Icon> icon = ItemVoxels.icon(stack);
         if (icon.isPresent()) {
            it.setVisual(null);
            it.setShape(ItemVoxels.build(icon.get(), size, List.of(), 0.0F), icon.get().sprite());
         } else {
            it.setShape(null, null);
            it.setVisual(Visual.ofItem(stack.getItem()).withAnchor(new Vector3f(8.0F, 8.0F, 8.0F)));
         }

         it.rotateTo(0.0F, 0.0F, 0.0F, 0.0F);
         it.scaleTo(icon.isPresent() ? 1.0F : 0.65F, 0.0F);
         it.setVisible(true);
      });
      return node;
   }

   private static float rise(ItemStack stack) {
      return ItemVoxels.icon(stack).isPresent() ? 0.0F : 2.6F;
   }

   private void taken(StationView view, ItemStack stack, int layer) {
      float x = layer >= 0 ? jitterX(layer) : 0.0F;
      float z = layer >= 0 ? jitterZ(layer) : 0.0F;
      float y = (layer >= 0 ? layer * 0.65F : (stack.getCount() > 1 ? 0.65F : 0.0F)) + rise(stack);
      if (layer >= 0) {
         view.node("layer_" + layer).ifPresent(node -> node.setVisible(false));
      } else {
         view.node("item").ifPresent(node -> node.setVisible(false));
         view.node("item_block").ifPresent(node -> node.setVisible(false));
         view.node("log_cut").ifPresent(node -> node.setVisible(false));
         view.node("pile").ifPresent(node -> node.setVisible(false));
      }

      this.ghost(view, stack, layer > 0 ? 9.0F : 10.0F).ifPresent(node -> {
         node.rotateTo(0.0F, layer >= 0 ? turn(layer) : 0.0F, 0.0F, 0.0F);
         node.moveTo(x, y, z, 0.0F);
         node.moveTo(x, y + 2.5F, z, 0.1F);
         this.after(0.1F, () -> {
            node.moveTo(x, y + 2.5F + 1.0F, z, 0.2F);
            node.scaleTo(0.0F, 0.2F);
         });
         this.after(0.3F, () -> node.setVisible(false));
      });
      view.playSound(SoundEvents.ITEM_PICKUP, "surface", 0.3F, 1.5F);
   }

   private void pulledOut(StationView view, ItemStack tool) {
      this.ghost = (this.ghost + 1) % 3;
      view.node("lift_" + this.ghost).ifPresent(node -> {
         node.setShape(null, null);
         node.setVisual(Visual.ofItem(tool.getItem()).withAnchor(new Vector3f(8.0F, 8.0F, 8.0F)));
         node.rotateTo(0.0F, 180.0F + this.workTurn, carvedTurn(tool), 0.0F);
         node.scaleTo(0.6F, 0.0F);
         float x = 8.0F - this.middleX;
         float z = 8.0F - this.middleZ;
         node.moveTo(x, 2.67F, z, 0.0F);
         node.setVisible(true);
         node.moveTo(x, 7.67F, z, 0.18F);
         this.after(0.18F, () -> {
            node.moveTo(x, 8.67F, z, 0.2F);
            node.scaleTo(0.0F, 0.2F);
         });
         this.after(0.38F, () -> node.setVisible(false));
      });
      view.playSound(FarmersDelightContent.BOARD_REMOVE, "surface", 0.6F, 0.9F);
      view.playSound(SoundEvents.ITEM_PICKUP, "surface", 0.3F, 1.5F);
   }

   private static float carvedTurn(ItemStack tool) {
      return !tool.is(ItemTags.PICKAXES) && !tool.is(ItemTags.HOES) ? (tool.getItem() instanceof TridentItem ? 135.0F : 180.0F) : 225.0F;
   }

   private void bounced(StationView view, ItemStack stack) {
      List<ItemStack> layers = BoardLogic.layers(view.state());
      float top = !layers.isEmpty() ? layers.size() * 0.65F : (this.shownItem.isEmpty() ? 0.0F : this.itemHeight() + 0.3F);
      float y = top + rise(stack);
      this.ghost(view, stack, 9.0F).ifPresent(node -> {
         Vector3f hand = fromHand(view, node, y + 3.0F);
         node.moveTo(hand.x, hand.y, hand.z, 0.0F);
         node.moveTo(hand.x * 0.3F, y, hand.z * 0.3F, 0.09F);
         this.after(0.09F, () -> node.hopTo(hand.x, hand.y, hand.z, 1.2F, 0.22F));
         this.after(0.31F, () -> node.setVisible(false));
      });
      this.bouncing = 0.31F;
   }

   private List<ItemVoxels.Cut> cutsMade(StationView view, ItemStack stack) {
      List<ItemVoxels.Cut> cuts = new ArrayList<>();
      int made = Math.min(this.plan(view, stack).marks(), view.state().data().getIntOr("marks", 0) + this.pendingChops);

      for (int mark = 0; mark < made && !stack.isEmpty(); mark++) {
         cuts.add(this.mark(view, stack, mark));
      }

      return cuts;
   }

   private static boolean carved(StationView view) {
      return view.level().getBlockEntity(view.pos()) instanceof KitchenBoard board && board.cookinganims$isCarving();
   }

   private void drawItem(StationView view) {
      NodeView item = (NodeView)view.node("item").orElse(null);
      NodeView block = (NodeView)view.node("item_block").orElse(null);
      if (item != null && block != null) {
         boolean flat = !this.shownItem.isEmpty() && ItemVoxels.icon(this.shownItem).isPresent();
         boolean log = this.splitsHere(view, this.shownItem);
         item.setVisible(flat);
         block.setVisible(!this.shownItem.isEmpty() && !flat && !log);
         view.node("log_cut").ifPresent(wedges -> {
            wedges.setVisible(log);
            if (!log) {
               this.drawnLogCuts = 0;
            }

            int told = view.state().data().getListOrEmpty("angles").size();
            if (log && (told != 0 || this.drawnLogCuts <= 0)) {
               this.drawnLogCuts = this.shownCuts.size();

               for (int mark = 0; mark < Math.min(told, this.logCuts.length); mark++) {
                  this.logCuts[mark] = this.mark(view, this.shownItem, mark).angle();
               }

               LogPieces.Faces faces = LogPieces.faces(view.level(), this.shownItem);
               List<LogPieces.Piece> pieces = LogPieces.pieces(2.6F, Arrays.copyOf(this.logCuts, this.shownCuts.size()));
               wedges.setPainter((pose, buffers, light) -> {
                  for (LogPieces.Piece piece : pieces) {
                     float apart = pieces.size() > 1 ? 0.25F : 0.0F;
                     LogPieces.draw(pose, buffers, light, faces, piece, 5.2F, Mth.cos(piece.middle()) * apart, Mth.sin(piece.middle()) * apart, 0.0F, 0.0F);
                  }
               });
            }
         });
         if (flat) {
            item.setShape(ItemVoxels.build(ItemVoxels.icon(this.shownItem).get(), 10.0F, this.shownCuts, this.gap), sprite(this.shownItem));
            item.setTint(dyed(this.shownItem));
            if (!item.isMoving()) {
               item.moveTo(0.0F, this.pileLift(), 0.0F, 0.0F);
               this.itemRestY = this.pileLift();
            }
         } else if (!this.shownItem.isEmpty()) {
            block.setVisual(Visual.ofItem(this.shownItem.getItem()).withAnchor(new Vector3f(8.0F, 8.0F, 8.0F)));
         }
      }
   }

   private boolean splitsHere(StationView view, ItemStack stack) {
      return this.stump && ChoppingBlockStation.splits(view.level(), stack);
   }

   private String blockNode(StationView view) {
      return this.splitsHere(view, this.shownItem) ? "log_cut" : "item_block";
   }

   private static MeshShape shape(ItemStack stack, float size, List<ItemVoxels.Cut> cuts, float gap) {
      return ItemVoxels.icon(stack).map(icon -> ItemVoxels.build(icon, size, cuts, gap)).orElse(null);
   }

   private static int dyed(ItemStack stack) {
      ItemStackRenderStateAccessor look = (ItemStackRenderStateAccessor)SceneDraw.itemState(stack, ItemDisplayContext.GUI, Minecraft.getInstance().level, 0);
      IntList tints = look.stations$layerCount() == 0 ? IntList.of() : look.stations$layers()[0].tintLayers();
      int color = tints.isEmpty() ? -1 : tints.getInt(0);
      return color == -1 ? -1 : 0xFF000000 | color;
   }

   private static Identifier sprite(ItemStack stack) {
      return ItemVoxels.icon(stack).map(ItemVoxels.Icon::sprite).orElse(null);
   }

   public void frame(StationView view, float dt) {
      this.placeWork(view);
      this.clock += dt;
      this.bouncing = Math.max(0.0F, this.bouncing - dt);
      if (!this.steps.isEmpty()) {
         List<BoardBehavior.Step> due = this.steps.stream().filter(step -> step.at() <= this.clock).toList();
         this.steps.removeAll(due);
         due.forEach(step -> step.run().run());
      }

      if (this.opening) {
         this.gap = Math.min(0.8F, this.gap + 0.8F * dt / 0.12F);
         this.opening = this.gap < 0.8F;
         this.drawItem(view);
      }

      if (this.pendingChops > 0 && this.clock - this.pendingSince > 1.0F) {
         this.pendingChops = 0;
         this.refresh(view);
      }

      if (this.handMotion != null && !this.handMotion.frame(view, dt)) {
         this.handMotion = null;
      }

      this.keepOnPile(view);
      this.moveKnife(view, dt);
      this.book.frame(view, dt);
   }

   private Optional<ItemStack> tool(StationView view) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null && view.isFocused() && !this.shownItem.isEmpty() && BoardLogic.layers(view.state()).isEmpty()) {
         ItemStack carried = player.inventoryMenu.getCarried();
         if (this.stump) {
            KitchenStump block = KitchenStump.of(view.level().getBlockEntity(view.pos()));
            if (block != null && block.cookinganims$refuses(this.shownItem)) {
               return Optional.empty();
            }

            if (ChoppingBlockStation.splits(view.level(), this.shownItem)) {
               int slot = carried.isEmpty() ? ChoppingBlockStation.axeSlot(player.getInventory()) : -1;
               ItemStack axe = slot >= 0 ? player.getInventory().getItem(slot) : carried;
               return ChoppingBlockStation.isAxe(axe) ? Optional.of(axe) : Optional.empty();
            }
         }

         if (carried.isEmpty()) {
            int slot = Cutting.toolSlot(view.level(), this.shownItem, player.getInventory(), BoardBook.chosenCut(view));
            return slot < 0 ? Optional.empty() : Optional.of(player.getInventory().getItem(slot));
         } else {
            return Cutting.findWith(view.level(), this.shownItem, carried).map(recipe -> carried);
         }
      } else {
         return Optional.empty();
      }
   }

   private ToolStroke stroke(StationView view, ItemStack worked, ItemStack tool) {
      return this.stump && ChoppingBlockStation.splits(view.level(), worked)
         ? ToolStroke.SPLIT
         : ToolStroke.of(view.level(), worked, tool, BoardBook.chosenCut(view));
   }

   private static boolean offered() {
      LocalPlayer player = Minecraft.getInstance().player;
      return player != null && player.inventoryMenu.getCarried().isEmpty();
   }

   private void moveKnife(StationView view, float dt) {
      NodeView node = (NodeView)view.node("knife").orElse(null);
      NodeView turn = (NodeView)view.node("knife_turn").orElse(null);
      if (node != null && turn != null) {
         this.slideBack(view);
         Optional<TrackedHand> hand = view.trackedHand();
         if (hand.isPresent()) {
            this.handKnife(view, node, hand.get(), dt);
         } else {
            Optional<ItemStack> tool = this.tool(view);
            if (view.isFocused()) {
               view.setHandItem(tool.orElse(ItemStack.EMPTY));
               if (tool.isPresent()) {
                  view.holdNode(this.stroke == ToolStroke.CUT ? "knife" : "tool");
               } else {
                  view.releaseNode();
               }
            }

            if (Float.isNaN(this.strokeAge)) {
               this.stroke = tool.<ToolStroke>map(stack -> this.stroke(view, this.shownItem, stack)).orElse(ToolStroke.CUT);
            }

            boolean wholeBlock = this.stroke != ToolStroke.CUT && this.stroke != ToolStroke.SPLIT && ItemVoxels.icon(this.shownItem).isEmpty();
            this.drawMarks(view, tool.isPresent() && !wholeBlock, dt);
            this.overMark = -1;
            if (this.stroke != ToolStroke.CUT) {
               node.setVisible(false);
               this.chopAge = Float.NaN;
               this.moveTool(view, dt, tool);
            } else {
               view.node("tool").ifPresent(other -> other.setVisible(false));
               Optional<Vector3f> over = tool.isPresent() ? this.overItem(view) : Optional.empty();
               boolean drawn = over.isPresent() || !Float.isNaN(this.chopAge) && tool.isPresent();
               node.setVisible(drawn);
               view.setCarriedHidden(drawn || this.bouncing > 0.0F);
               if (!drawn) {
                  this.knifeY = this.itemHeight() + 2.4F + 4.0F;
               } else {
                  if (tool.get().getItem() != this.knife) {
                     this.knife = tool.get().getItem();
                     node.setVisual(Visual.ofItem(this.knife).withAnchor(new Vector3f(8.0F, 8.0F, 8.0F)));
                  }

                  node.setTint(offered() && Float.isNaN(this.chopAge) ? -1929379841 : -1);
                  float wantX = this.knifeX;
                  float wantZ = this.knifeZ;
                  float wantY = this.itemHeight() + 2.4F;
                  int next = this.nextMark(view);
                  if (next >= 0) {
                     this.knifeAngle = this.mark(view, this.shownItem, next).angle();
                  }

                  if (over.isPresent()) {
                     wantX = over.get().x;
                     wantZ = over.get().z;
                     if (next >= 0) {
                        ItemVoxels.Cut mark = this.mark(view, this.shownItem, next);
                        float off = mark.distance(wantX, wantZ);
                        if (Math.abs(off) < 1.4F) {
                           this.overMark = next;
                           wantX -= mark.normalX() * off;
                           wantZ -= mark.normalZ() * off;
                        }
                     }
                  }

                  float follow = 1.0F - (float)Math.exp(-dt * 22.0F);
                  this.knifeX = this.knifeX + (wantX - this.knifeX) * follow;
                  this.knifeZ = this.knifeZ + (wantZ - this.knifeZ) * follow;
                  this.knifeY = this.knifeY + (wantY - this.knifeY) * follow;
                  float y = this.knifeY;
                  if (!Float.isNaN(this.chopAge)) {
                     this.chopAge += dt;
                     float surface = this.itemHeight() - this.knifeY;
                     float down = this.chopAge < 0.05F ? this.chopAge / 0.05F : Math.max(0.0F, 1.0F - (this.chopAge - 0.05F) / 0.14F);
                     y += surface * down;
                     if (this.chopAge > 0.19F) {
                        this.chopAge = Float.NaN;
                     }
                  }

                  turn.moveTo(this.knifeX, y + 1.0F, this.knifeZ, 0.0F);
                  turn.rotateTo(0.0F, -this.knifeAngle * (180.0F / (float)Math.PI), 0.0F, 0.0F);
               }
            }
         }
      }
   }

   private void handKnife(StationView view, NodeView node, TrackedHand hand, float dt) {
      node.setVisible(false);
      view.node("tool").ifPresent(other -> other.setVisible(false));
      view.setCarriedHidden(false);
      boolean cuts = !this.shownItem.isEmpty()
         && BoardLogic.layers(view.state()).isEmpty()
         && Cutting.findWith(view.level(), this.shownItem, hand.stack()).isPresent();
      this.stroke = cuts ? ToolStroke.of(view.level(), this.shownItem, hand.stack(), BoardBook.chosenCut(view)) : ToolStroke.CUT;
      boolean wholeBlock = this.stroke != ToolStroke.CUT && ItemVoxels.icon(this.shownItem).isEmpty();
      this.drawMarks(view, cuts && !wholeBlock, dt);
      this.overMark = -1;
      this.chopAge = Float.NaN;
      Vector3f heel = new Vector3f(hand.direction()).mul(0.5F).add(hand.position()).sub(this.middleX, 0.0F, this.middleZ);
      Vector3f point = new Vector3f(hand.direction()).mul(5.0F).add(hand.position()).sub(this.middleX, 0.0F, this.middleZ);
      this.bladeMotion(heel, point, hand.direction(), dt);
      float top = this.top + this.itemHeight();
      float[] part = overFood(heel, point);
      float low = part == null ? Math.min(heel.y, point.y) : Math.min(at(heel, point, part[0]).y, at(heel, point, part[1]).y);
      if (low > top + 1.0F) {
         this.bladeArmed = true;
      }

      boolean steady = this.steadied(view, hand, cuts);
      if (steady && !this.steadying) {
         view.feelHand(InteractionHand.OFF_HAND, HandFeel.TICK, 0.6F);
      }

      this.steadying = steady;
      if (cuts && part != null) {
         if (!this.bladeInside) {
            if (!this.bladeArmed || low > top + 0.3F || this.downSpeed < 4.0F && this.alongSpeed < 10.0F) {
               return;
            }

            this.bladeArmed = false;
            int next = this.nextMark(view);
            if (next < 0) {
               view.playSound(BlockSounds.WOOD_HIT, "item", 0.25F, 1.6F);
               view.feelHand(HandFeel.KNOCK, 0.5F);
               return;
            }

            Vector3f on = at(heel, point, part[0]);
            if (!wholeBlock) {
               ItemVoxels.Cut mark = this.mark(view, this.shownItem, next);
               Vector3f a = at(heel, point, part[0]);
               Vector3f b = at(heel, point, part[1]);
               float offA = mark.distance(a.x, a.z);
               float offB = mark.distance(b.x, b.z);
               float share = offA * offB <= 0.0F ? (offA == offB ? 0.5F : offA / (offA - offB)) : (Math.abs(offA) <= Math.abs(offB) ? 0.0F : 1.0F);
               on = new Vector3f(a).lerp(b, share);
               float off = mark.distance(on.x, on.z);
               if (Math.abs(off) > 3.0F) {
                  view.playSound(BlockSounds.WOOD_HIT, "item", 0.25F, 1.6F);
                  view.feelHand(HandFeel.KNOCK, 0.5F);
                  return;
               }

               on.x = on.x - mark.normalX() * off;
               on.z = on.z - mark.normalZ() * off;
            }

            this.bladeInside = true;
            this.insideMark = next;
            this.insideX = on.x;
            this.insideZ = on.z;
            this.feltAt = this.clock;
            view.feelHand(HandFeel.TICK, 1.0F);
         }

         if (low > top + 1.0F) {
            this.bladeInside = false;
            this.bladeArmed = true;
         } else if (low > this.top + 0.75F) {
            if (this.downSpeed > 0.0F && this.clock - this.feltAt >= 0.05F) {
               this.feltAt = this.clock;
               float through = Clamp.clamp(0.3F + this.downSpeed / 120.0F, 0.3F, 1.0F);
               view.feelHand(HandFeel.GRIND, through);
               if (steady) {
                  view.feelHand(InteractionHand.OFF_HAND, HandFeel.GRIND, through * 0.5F);
               }
            }
         } else {
            this.bladeInside = false;
            view.feelHand(HandFeel.KNOCK, 0.9F);
            if (steady) {
               view.feelHand(InteractionHand.OFF_HAND, HandFeel.KNOCK, 0.45F);
            } else {
               this.slide(view, hand, this.insideMark, wholeBlock);
            }

            this.chopAt(view, this.insideMark, this.insideX, this.insideZ, wholeBlock);
         }
      } else {
         this.bladeInside = false;
      }
   }

   private void bladeMotion(Vector3f heel, Vector3f point, Vector3fc direction, float dt) {
      if (this.lastHeel != null && !(dt <= 0.0F) && !(this.clock - this.bladeSeenAt > 0.25F)) {
         float down = Math.max(this.lastHeel.y - heel.y, this.lastPoint.y - point.y) / dt;
         float along = Math.abs(
               (heel.x + point.x - this.lastHeel.x - this.lastPoint.x) * direction.x()
                  + (heel.y + point.y - this.lastHeel.y - this.lastPoint.y) * direction.y()
                  + (heel.z + point.z - this.lastHeel.z - this.lastPoint.z) * direction.z()
            )
            / 2.0F
            / dt;
         float ease = 1.0F - (float)Math.exp(-dt * 30.0F);
         this.downSpeed = this.downSpeed + (down - this.downSpeed) * ease;
         this.alongSpeed = this.alongSpeed + (along - this.alongSpeed) * ease;
      } else {
         this.downSpeed = 0.0F;
         this.alongSpeed = 0.0F;
      }

      this.lastHeel = new Vector3f(heel);
      this.lastPoint = new Vector3f(point);
      this.bladeSeenAt = this.clock;
   }

   private static float[] overFood(Vector3f heel, Vector3f point) {
      float half = 6.0F;
      float from = 0.0F;
      float to = 1.0F;
      float[] start = new float[]{heel.x, heel.z};
      float[] way = new float[]{point.x - heel.x, point.z - heel.z};

      for (int axis = 0; axis < 2; axis++) {
         if (Math.abs(way[axis]) < 1.0E-5F) {
            if (Math.abs(start[axis]) > half) {
               return null;
            }
         } else {
            float one = (-half - start[axis]) / way[axis];
            float two = (half - start[axis]) / way[axis];
            from = Math.max(from, Math.min(one, two));
            to = Math.min(to, Math.max(one, two));
         }
      }

      return from <= to ? new float[]{from, to} : null;
   }

   private static Vector3f at(Vector3f heel, Vector3f point, float share) {
      return new Vector3f(heel).lerp(point, share);
   }

   private void chopAt(StationView view, int next, float x, float z, boolean wholeBlock) {
      view.playGesture("cut");
      view.node(wholeBlock ? this.blockNode(view) : "item").ifPresent(work -> work.shake(0.25F, 0.12F));
      this.pendingChops++;
      this.pendingSince = this.clock;
      CompoundTag at = new CompoundTag();
      at.putInt("mark", next);
      at.putFloat("at", this.middleZ + z);
      at.putFloat("at_x", this.middleX + x);
      view.sendAction("chop", at);
      this.refresh(view);
   }

   private boolean steadied(StationView view, TrackedHand knife, boolean cuts) {
      if (!cuts) {
         return false;
      } else {
         TrackedHand other = (TrackedHand)view.trackedHand(InteractionHand.OFF_HAND).orElse(null);
         if (other != null && !(other.position().distanceSquared(knife.position()) < 0.01F)) {
            float x = other.position().x() - this.middleX;
            float z = other.position().z() - this.middleZ;
            float y = other.position().y();
            float half = 6.5F;
            return Math.abs(x) < half && Math.abs(z) < half && y > this.top - 0.5F && y < this.top + this.itemHeight() + 3.0F;
         } else {
            return false;
         }
      }
   }

   private void slide(StationView view, TrackedHand hand, int mark, boolean wholeBlock) {
      float normalX = 1.0F;
      float normalZ = 0.0F;
      if (mark >= 0 && !wholeBlock) {
         ItemVoxels.Cut cut = this.mark(view, this.shownItem, mark);
         normalX = cut.normalX();
         normalZ = cut.normalZ();
      }

      float lean = hand.direction().x() * normalX + hand.direction().z() * normalZ;
      float way = lean < 0.0F ? -0.9F : 0.9F;
      float x = this.middleX - 6.5F + normalX * way;
      float z = this.middleZ - 8.0F + normalZ * way;
      view.node("work").ifPresent(node -> node.moveTo(x, 0.0F, z, 0.07F));
      view.playSound(BlockSounds.WOOD_HIT, "block", 0.15F, 1.9F);
      this.slidBackAt = this.clock + 0.07F + 0.25F;
   }

   private void slideBack(StationView view) {
      if (!Float.isNaN(this.slidBackAt) && !(this.clock < this.slidBackAt)) {
         this.slidBackAt = Float.NaN;
         float x = this.middleX - 6.5F;
         float z = this.middleZ - 8.0F;
         view.node("work").ifPresent(node -> node.moveTo(x, 0.0F, z, 0.3F));
      }
   }

   private void moveTool(StationView view, float dt, Optional<ItemStack> tool) {
      NodeView turn = (NodeView)view.node("tool_turn").orElse(null);
      NodeView node = (NodeView)view.node("tool").orElse(null);
      if (turn != null && node != null) {
         boolean striking = !Float.isNaN(this.strokeAge);
         Optional<Vector3f> over = tool.isPresent() ? this.overItem(view) : Optional.empty();
         boolean drawn = over.isPresent() || striking;
         node.setVisible(drawn);
         view.setCarriedHidden(drawn || this.bouncing > 0.0F);
         if (drawn) {
            Item item = !striking && !tool.isEmpty() ? tool.get().getItem() : this.strokeTool;
            if (item != this.shownTool) {
               this.shownTool = item;
               node.setVisual(Visual.ofItem(item).withAnchor(new Vector3f(8.0F, 8.0F, 8.0F)));
            }

            node.setTint(offered() && !striking ? -1929379841 : -1);
            if (!striking) {
               this.aim(view, over.get(), dt);
               this.strokeTool = item;
               this.strokeHeight = this.workHeight();
            } else {
               this.strokeAge += dt;
               if (this.stroke == ToolStroke.SNIP) {
                  int bites = (int)((this.strokeAge - 0.06F) / 0.1F) + 1;

                  while (this.snipsHeard < Math.min(bites, 2)) {
                     this.snipsHeard++;
                     view.playSound(SoundEvents.SHEEP_SHEAR, "item", 0.3F, 1.25F + view.level().getRandom().nextFloat() * 0.15F);
                  }
               }

               if (!this.strokeSent && this.strokeAge >= this.stroke.impact) {
                  this.strokeSent = true;
                  this.impact(view);
               }
            }

            ToolStroke.Pose pose = this.stroke.pose(new Vector3f(0.0F, this.strokeHeight, 0.0F), this.strokeAge, this.snipFrom, this.snipTo);
            if (striking && this.strokeAge >= this.stroke.length) {
               this.strokeAge = Float.NaN;
            }

            Vector3f at = pose.nodePosition(this.stroke.icon);
            Vector3f turned = pose.degrees();
            turn.moveTo(this.toolX, 0.0F, this.toolZ, 0.0F);
            turn.rotateTo(0.0F, -this.toolYaw * (180.0F / (float)Math.PI), 0.0F, 0.0F);
            node.moveTo(at.x, at.y, at.z, 0.0F);
            node.rotateTo(turned.x, turned.y, turned.z, 0.0F);
         }
      }
   }

   private void aim(StationView view, Vector3f over, float dt) {
      float wantX = over.x;
      float wantZ = over.z;
      int next = this.nextMark(view);
      if (ItemVoxels.icon(this.shownItem).isEmpty() && this.stroke != ToolStroke.SPLIT) {
         float reach = 1.3999999F;
         wantX = Clamp.clamp(wantX, -reach, reach);

         wantZ = switch (this.stroke) {
            case STRIP -> -2.75F;
            case DIG -> -2.8999999F;
            default -> Clamp.clamp(wantZ, -reach, reach);
         };
         this.toolYaw = 0.0F;
         this.overMark = next;
      } else if (next >= 0) {
         ItemVoxels.Cut mark = this.mark(view, this.shownItem, next);
         if (this.stroke == ToolStroke.SPLIT) {
            float reach = 1.3999999F;
            wantX = Clamp.clamp(wantX, -reach, reach);
         }

         this.toolYaw = towardsCook(mark.angle());
         float off = mark.distance(wantX, wantZ);
         if (Math.abs(off) < 1.4F) {
            this.overMark = next;
            wantX -= mark.normalX() * off;
            wantZ -= mark.normalZ() * off;
         }
      }

      float follow = 1.0F - (float)Math.exp(-dt * 22.0F);
      this.toolX = this.toolX + (wantX - this.toolX) * follow;
      this.toolZ = this.toolZ + (wantZ - this.toolZ) * follow;
   }

   private static float towardsCook(float angle) {
      return Mth.cos(angle) < 0.0F ? angle + (float) Math.PI : angle;
   }

   private float workHeight() {
      float top = this.itemHeight();

      return switch (this.stroke) {
         case STRIP -> top - 0.3F;
         case DIG -> top - 1.2F;
         case PRY -> top - 0.1F;
         case SPLIT -> top - 0.5F;
         default -> top;
      };
   }

   private void startStroke(StationView view, Optional<Vector3f> over) {
      Optional<ItemStack> tool = this.tool(view);
      if (!over.isEmpty() && !tool.isEmpty() && Float.isNaN(this.strokeAge)) {
         this.strokeTool = tool.get().getItem();
         this.strokeAge = 0.0F;
         view.playGesture("cut");
         this.strokeSent = false;
         this.snipsHeard = 0;
         this.strokeMark = this.overMark;
         this.strokeHeight = this.workHeight();
         if (this.stroke == ToolStroke.SNIP) {
            this.snipFrom = -0.5F;
            this.snipTo = 0.5F;
            int next = this.nextMark(view);
            if (this.strokeMark >= 0 && next >= 0) {
               ItemVoxels.Cut mark = this.mark(view, this.shownItem, next);
               float here = (this.toolX - mark.x()) * Mth.cos(mark.angle()) + (this.toolZ - mark.z()) * Mth.sin(mark.angle());
               float sign = Mth.cos(this.toolYaw - mark.angle()) >= 0.0F ? 1.0F : -1.0F;
               float a = sign * (this.markEnds[0] - here);
               float b = sign * (this.markEnds[1] - here);
               this.snipFrom = Math.min(a, b) + 0.4F;
               this.snipTo = Math.max(this.snipFrom, Math.max(a, b) - 0.4F);
            }
         }
      }
   }

   private void impact(StationView view) {
      if (!this.shownItem.isEmpty()) {
         boolean block = ItemVoxels.icon(this.shownItem).isEmpty();
         if (this.stroke != ToolStroke.STRIP && this.stroke != ToolStroke.SNIP) {
            view.node(block ? this.blockNode(view) : "item").ifPresent(work -> work.shake(0.25F, 0.12F));
         }

         if (this.strokeMark < 0) {
            view.playSound(BlockSounds.WOOD_HIT, "item", 0.25F, 1.6F);
         } else {
            this.pendingChops++;
            this.pendingSince = this.clock;
            CompoundTag at = new CompoundTag();
            at.putInt("mark", this.strokeMark);
            at.putFloat("at", this.middleZ + this.toolZ);
            at.putFloat("at_x", this.middleX + this.toolX);
            view.sendAction("chop", at);
            this.refresh(view);
         }
      }
   }

   private float itemHeight() {
      return !this.shownItem.isEmpty() && ItemVoxels.icon(this.shownItem).isEmpty() ? 5.2F : (this.shownItem.getCount() > 1 ? 0.65F : 0.0F) + 0.625F;
   }

   private static float[] extent(ItemStack stack) {
      float half = 2.6F;
      Optional<ItemVoxels.Icon> icon = stack.isEmpty() ? Optional.empty() : ItemVoxels.icon(stack);
      if (icon.isEmpty()) {
         return new float[]{-half, half, -half, half};
      }

      int[] bounds = icon.get().bounds();
      float pixel = 10.0F / Math.max(icon.get().width(), icon.get().height());
      return new float[]{
         (icon.get().width() / 2.0F - bounds[1] - 1.0F) * pixel,
         (icon.get().width() / 2.0F - bounds[0]) * pixel,
         (icon.get().height() / 2.0F - bounds[3] - 1.0F) * pixel,
         (icon.get().height() / 2.0F - bounds[2]) * pixel
      };
   }

   private Cutting.Plan plan(StationView view, ItemStack stack) {
      if (stack.isEmpty()) {
         return new Cutting.Plan(1, Cutting.Style.ACROSS);
      }

      Identifier cut = BoardBook.chosenCut(view);
      if (this.planned == null || this.planned.getItem() != stack.getItem() || !Objects.equals(this.plannedCut, cut)) {
         this.planned = stack.copyWithCount(1);
         this.plannedCut = cut;
         this.plan = this.splitsHere(view, this.planned) ? ChoppingBlockStation.SPLIT_PLAN : Cutting.plan(view.level(), this.planned, cut);
      }

      return this.plan;
   }

   private ItemVoxels.Cut mark(StationView view, ItemStack stack, int mark) {
      CompoundTag data = view.state().data();
      ListTag spots = data.getListOrEmpty("spots");
      ListTag angles = data.getListOrEmpty("angles");
      Cutting.Plan plan = this.plan(view, stack);
      float spot = mark < spots.size() ? spots.getFloatOr(mark, 0.0F) : (mark + 1.0F) / (plan.marks() + 1.0F);
      return line(stack, plan.style(), spot, mark < angles.size() ? angles.getFloatOr(mark, 0.0F) : 0.0F);
   }

   private static ItemVoxels.Cut line(ItemStack stack, Cutting.Style style, float spot, float angle) {
      ItemVoxels.Axis axis = axis(stack);
      if (style == Cutting.Style.WEDGES) {
         return new ItemVoxels.Cut(axis.x(), axis.z(), ItemVoxels.Axis.normalized(angle));
      }

      float[] at = axis.at(spot);
      float lean = style == Cutting.Style.ACROSS ? angle * (axis.elongation() >= 1.4F ? (float) (Math.PI / 9) : 0.61086524F) : 0.0F;
      return new ItemVoxels.Cut(at[0], at[1], ItemVoxels.Axis.normalized(axis.across() + lean));
   }

   private static ItemVoxels.Axis axis(ItemStack stack) {
      return ItemVoxels.icon(stack).map(icon -> icon.axis(10.0F)).orElse(ItemVoxels.Axis.square(2.6F));
   }

   private int nextMark(StationView view) {
      int next = view.state().data().getIntOr("marks", 0) + this.pendingChops;
      return next < this.plan(view, this.shownItem).marks() ? next : -1;
   }

   private void drawMarks(StationView view, boolean shown, float dt) {
      NodeView node = (NodeView)view.node("marks").orElse(null);
      if (node != null) {
         int next = shown ? this.nextMark(view) : -1;
         ItemVoxels.Cut mark = next < 0 ? null : this.mark(view, this.shownItem, next);
         int key = next < 0 ? 0 : Objects.hash(next, mark, this.itemHeight(), this.shownItem.getItem());
         if (this.markFade < 1.0F) {
            this.markFade = Math.min(1.0F, this.markFade + dt / 0.18F);
            node.setTint(fade(this.markFade));
         }

         if (key != this.drawnMarks) {
            this.drawnMarks = key;
            node.setVisible(next >= 0);
            if (next >= 0) {
               this.markFade = 0.0F;
               float alongX = Mth.cos(mark.angle());
               float alongZ = Mth.sin(mark.angle());
               Optional<ItemVoxels.Icon> icon = ItemVoxels.icon(this.shownItem);
               float[] ends;
               if (icon.isPresent()) {
                  ends = icon.get().solidSpan(mark.x(), mark.z(), mark.angle(), 10.0F);
               } else {
                  float[] extent = extent(this.shownItem);
                  ends = clip(mark.x(), alongX, extent[0], extent[1], -100.0F, 100.0F);
                  ends = clip(mark.z(), alongZ, extent[2], extent[3], ends[0], ends[1]);
               }

               this.markEnds[0] = ends[0];
               this.markEnds[1] = ends[1];
               float y = this.itemHeight() + 0.03F;
               float wideX = mark.normalX() * 0.16F;
               float wideZ = mark.normalZ() * 0.16F;
               Builder shape = MeshShape.builder();

               for (float t = ends[0]; t < ends[1]; t += 1.05F) {
                  float end = Math.min(ends[1], t + 0.6F);
                  float ax = mark.x() + alongX * t;
                  float az = mark.z() + alongZ * t;
                  float bx = mark.x() + alongX * end;
                  float bz = mark.z() + alongZ * end;
                  shape.corner(ax - wideX, y, az - wideZ, 0.0F, 1.0F, 0.0F, 1.0F, 0.0F)
                     .corner(ax + wideX, y, az + wideZ, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F)
                     .corner(bx + wideX, y, bz + wideZ, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F)
                     .corner(bx - wideX, y, bz - wideZ, 1.0F, 1.0F, 0.0F, 1.0F, 0.0F);
               }

               node.setTint(fade(this.markFade));
               node.setShape(shape.build(), WHITE, true);
            }
         }
      }
   }

   private static float[] clip(float start, float along, float low, float high, float from, float to) {
      if (!(Math.abs(along) < 1.0E-4F)) {
         float a = (low - start) / along;
         float b = (high - start) / along;
         return new float[]{Math.max(from, Math.min(a, b)), Math.min(to, Math.max(a, b))};
      } else {
         return start >= low && start <= high ? new float[]{from, to} : new float[]{0.0F, 0.0F};
      }
   }

   private static int fade(float amount) {
      return Math.round(160.0F * amount) << 24 | 16777215;
   }

   private Optional<Vector3f> overItem(StationView view) {
      return view.cursorOn(this.top + this.itemHeight())
         .filter(point -> Math.abs(point.x - this.middleX) < 6.0F && Math.abs(point.z - this.middleZ) < 6.0F)
         .map(point -> new Vector3f(Clamp.clamp(point.x - this.middleX, -4.0F, 4.0F), 0.0F, Clamp.clamp(point.z - this.middleZ, -4.0F, 4.0F)));
   }

   public void onEvent(StationView view, SceneEvent event) {
      if (event instanceof Click click && "book_open".equals(click.node())) {
         this.book.click(view, click.button());
      } else if (event instanceof Click click && "surface".equals(click.node())) {
         StationState state = view.state();
         if (carved(view)) {
            view.sendAction("take", new CompoundTag());
         } else if (!BoardLogic.layers(state).isEmpty()) {
            boolean ready = !state.data().getString("dish").isEmpty() && click.button() == 0;
            view.sendAction(ready ? "assemble" : "take", new CompoundTag());
         } else {
            if (!this.shownItem.isEmpty()) {
               if (click.button() != 0 || !this.tool(view).isPresent()) {
                  view.sendAction("take", new CompoundTag());
               } else if (this.overItem(view).isPresent()) {
                  this.chop(view);
               }
            }
         }
      }
   }

   private void chop(StationView view) {
      if (!view.trackedHand().isPresent()) {
         Optional<Vector3f> over = this.overItem(view);
         if (this.stroke != ToolStroke.CUT) {
            this.startStroke(view, over);
         } else if (!over.isEmpty() && Float.isNaN(this.chopAge)) {
            this.chopAge = 0.0F;
            view.playGesture("cut");
            if (this.overMark < 0) {
               view.playSound(BlockSounds.WOOD_HIT, "item", 0.25F, 1.6F);
            } else {
               this.pendingChops++;
               this.pendingSince = this.clock;
               CompoundTag at = new CompoundTag();
               at.putInt("mark", this.overMark);
               at.putFloat("at", this.middleZ + this.knifeZ);
               view.sendAction("chop", at);
               this.refresh(view);
            }
         }
      }
   }

   public boolean onKey(StationView view, int keyCode, int scanCode, int modifiers) {
      return this.book.key(view, keyCode, modifiers);
   }

   public boolean onChar(StationView view, char character, int modifiers) {
      return this.book.typed(view, character);
   }

   public boolean onScroll(StationView view, String node, double amount) {
      return "book_open".equals(node) && this.book.scroll(amount);
   }

   public boolean onItemClick(StationView view, String node, ItemStack stack, int button, boolean shift) {
      if ("book_open".equals(node)) {
         this.book.click(view, button);
         return true;
      } else if (shift && Cutting.canStick(stack) && this.shownItem.isEmpty() && !carved(view) && BoardLogic.layers(view.state()).isEmpty()) {
         view.sendAction("carve", new CompoundTag());
         return true;
      } else if (button == 1 && isTool(view, stack)) {
         view.putAwayCarried();
         return true;
      } else if (this.tool(view).isPresent()) {
         this.chop(view);
         return true;
      } else if (isTool(view, stack)) {
         view.playSound(BlockSounds.WOOD_HIT, "item", 0.25F, 1.6F);
         return true;
      } else {
         CompoundTag how = new CompoundTag();
         how.putBoolean("one", button == 1);
         view.sendAction("place", how);
         return true;
      }
   }

   private static boolean isTool(StationView view, ItemStack stack) {
      return Cutting.isTool(view.level(), stack, view.state().getItem(CuttingBoardStation.BOARD_SLOT), BoardDishes.all());
   }

   public boolean onInventoryShiftClick(StationView view, int slot, ItemStack stack) {
      if (!stack.isEmpty()
         && (
            !Cutting.recipesFor(view.level(), stack).isEmpty()
               || this.pages.goesIntoADish(view, stack)
               || this.stump && ChoppingBlockStation.splits(view.level(), stack)
         )) {
         CompoundTag how = new CompoundTag();
         how.putInt("from", slot);
         view.sendAction("place", how);
         return true;
      } else {
         return false;
      }
   }

   public void onEffect(StationView view, Identifier effect, String node, CompoundTag data) {
      if (CuttingBoardStation.EFFECT_CHOPPED.equals(effect)) {
         this.chopped(view, data);
      } else if (CuttingBoardStation.EFFECT_PLACED.equals(effect)) {
         float pitch = data.contains("at") ? 1.15F + 0.05F * data.getIntOr("at", 0) : 1.0F;
         view.playSound(FarmersDelightContent.BOARD_PLACE, "surface", 0.7F, pitch);
      } else if (CuttingBoardStation.EFFECT_REFUSED.equals(effect)) {
         ItemStack refused = ItemNbt.parse(view.level().registryAccess(), data.getCompound("stack"));
         if (!refused.isEmpty()) {
            this.bounced(view, refused);
         }

         if (this.pendingChops > 0) {
            this.pendingChops = 0;
            this.refresh(view);
         }

         view.playSound(BlockSounds.WOOD_HIT, "surface", 0.4F, 1.4F);
      } else if (CuttingBoardStation.EFFECT_TAKEN.equals(effect)) {
         ItemStack taken = ItemNbt.parse(view.level().registryAccess(), data.getCompound("stack"));
         if (!taken.isEmpty() && data.getBooleanOr("carved", false)) {
            this.pulledOut(view, taken);
         } else if (!taken.isEmpty()) {
            this.taken(view, taken, data.getIntOr("at", 0));
         }
      } else if (CuttingBoardStation.EFFECT_CARVED.equals(effect)) {
         view.playSound(FarmersDelightContent.BOARD_CARVE, "surface", 1.0F, 0.8F);
      } else if (CuttingBoardStation.EFFECT_ASSEMBLED.equals(effect)) {
         List<ItemStack> made = new ArrayList<>();
         ListTag layers = data.getListOrEmpty("layers");

         for (int i = 0; i < layers.size(); i++) {
            made.add(ItemNbt.parse(view.level().registryAccess(), layers.getCompound(i)));
         }

         this.assembled(view, finish(data.getStringOr("finish", "")), made);
         this.book.statsChanged();
      } else if (CuttingBoardStation.EFFECT_BOOK.equals(effect)) {
         BoardBook.received(data.getListOrEmpty("book"));
      }
   }

   private void chopped(StationView view, CompoundTag data) {
      Identifier toolId = Identifier.tryParse(data.getStringOr("tool", ""));
      Item tool = toolId == null ? null : (Item)BuiltInRegistries.ITEM.getValue(toolId);
      ItemStack worked = !this.shownItem.isEmpty() ? this.shownItem : (!this.lastShown.isEmpty() ? this.lastShown : this.lastCut);
      ItemStack toolStack = tool == null ? ItemStack.EMPTY : new ItemStack(tool);
      Identifier chosen = BoardBook.chosenCut(view);
      ToolStroke how = this.stroke(view, worked, toolStack);
      List<ItemStack> results = worked.isEmpty() || toolStack.isEmpty()
         ? List.of()
         : (
            how == ToolStroke.SPLIT
               ? List.of(ChoppingBlockStation.planks(view.level(), worked))
               : Cutting.findWith(view.level(), worked, toolStack, chosen).<List<ItemStack>>map(recipe -> RecipeParts.results(recipe)).orElse(List.of())
         );
      boolean block = !worked.isEmpty() && ItemVoxels.icon(worked).isEmpty();
      int color = worked.isEmpty() ? -2043744 : 0xFF000000 | FoodColors.main(worked);
      float x = data.contains("at_x") ? data.getFloatOr("at_x", 0.0F) : this.middleX;
      float top = this.top + (block ? 5.2F : 0.625F);
      Vector3f at = new Vector3f(x, top, data.getFloatOr("at", 0.0F));
      boolean done = data.getBooleanOr("done", false);
      if (done && how == ToolStroke.SPLIT && data.contains("angle")) {
         this.logCuts[this.logCuts.length - 1] = ItemVoxels.Axis.normalized(data.getFloatOr("angle", 0.0F));
      }

      switch (how) {
         case STRIP:
            view.spawnParticles(StationsParticles.DUST, new Vector3f(x, this.top + 1.8199999F, at.z), new Vector3f(0.0F, 1.0F, -3.0F), 2.0F, 12, color);
            break;
         case DIG:
            view.spawnParticles(
               StationsParticles.DUST, new Vector3f(x, this.top + 3.1200001F, this.middleZ - 2.6F), new Vector3f(0.0F, 5.0F, -3.0F), 1.6F, 9, color
            );
            break;
         case PRY:
            view.spawnParticles(StationsParticles.DUST, at, new Vector3f(0.0F, 3.0F, -1.0F), 1.0F, 4, color);
            break;
         case SPLIT:
            view.spawnParticles(StationsParticles.DUST, at, new Vector3f(0.0F, 5.0F, 0.0F), 2.0F, 12, color);
            break;
         case CUT:
            view.spawnParticles(StationsParticles.DUST, at, new Vector3f(0.0F, 4.0F, 0.0F), 1.2F, 4, color);
            break;
         case CHOP:
            view.spawnParticles(StationsParticles.DUST, at, new Vector3f(0.0F, 5.0F, 0.0F), 1.6F, 7, color);
            break;
         case SMASH:
            view.spawnParticles(StationsParticles.DUST, at, new Vector3f(0.0F, 6.0F, 0.0F), 2.2F, 10, color);
            break;
         case SNIP:
            view.spawnParticles(StationsParticles.DUST, at, new Vector3f(0.0F, 2.0F, 0.0F), 0.8F, 3, color);
      }

      if (done) {
         if (!(worked.getItem() instanceof BlockItem) && how != ToolStroke.CUT && how != ToolStroke.SNIP && how != ToolStroke.STRIP) {
            view.playSound(
               material(view.level(), worked, results) == null ? BlockSounds.WOOD_BREAK : material(view.level(), worked, results).getBreakSound(),
               "item",
               0.8F,
               0.95F + view.level().getRandom().nextFloat() * 0.1F
            );
         }

         if (block) {
            this.blockDone(view, how, results, color);
         } else {
            view.node("item_gone").ifPresent(gone -> {
               if (!this.lastCut.isEmpty() && !ItemVoxels.icon(this.lastCut).isEmpty()) {
                  Cutting.Plan cut = Cutting.plan(view.level(), this.lastCut, chosen);
                  List<ItemVoxels.Cut> spread = new ArrayList<>(this.lastCuts.subList(0, Math.min(this.lastCuts.size(), cut.marks() - 1)));
                  spread.add(line(this.lastCut, cut.style(), data.getFloatOr("spot", 0.0F), data.getFloatOr("angle", 0.0F)));
                  gone.setShape(ItemVoxels.build(ItemVoxels.icon(this.lastCut).get(), 10.0F, spread, 1.2800001F), sprite(this.lastCut));
                  gone.setTint(dyed(this.lastCut));
                  gone.setVisible(true);
                  gone.moveTo(0.0F, 0.0F, 0.0F, 0.0F);
                  gone.scaleTo(1.0F, 0.0F);
                  gone.moveTo(0.0F, 2.5F, 0.0F, 0.25F);
                  gone.scaleTo(0.0F, 0.25F);
               }
            });
         }

         view.playSound(SoundEvents.ITEM_PICKUP, "item", 0.35F, 1.3F);
      } else {
         float volume = how != ToolStroke.CUT && how != ToolStroke.STRIP ? 0.6F : 0.8F;
         view.playSound(strokeSound(view.level(), how, tool, worked, results), "item", volume, 0.95F + view.level().getRandom().nextFloat() * 0.15F);
      }
   }

   private void blockDone(StationView view, ToolStroke how, List<ItemStack> results, int color) {
      view.node("item_crack").ifPresent(crack -> crack.setVisible(false));
      this.crackStage = 0;
      if (how == ToolStroke.SPLIT) {
         this.splitApart(view);
      } else if (how == ToolStroke.STRIP && !results.isEmpty()) {
         view.node("block_gone").ifPresent(gone -> {
            gone.setVisual(Visual.ofItem(results.get(0).getItem()).withAnchor(new Vector3f(8.0F, 8.0F, 8.0F)));
            gone.setVisible(true);
            gone.moveTo(0.0F, 0.0F, 0.0F, 0.0F);
            gone.scaleTo(1.0F, 0.0F);
            gone.moveTo(0.0F, 3.0F, 0.0F, 0.3F);
            gone.scaleTo(0.0F, 0.3F);
         });
      } else {
         Vector3f middle = new Vector3f(this.middleX, this.top + 2.6F, this.middleZ);
         view.spawnParticles(StationsParticles.DUST, middle, new Vector3f(0.0F, 5.0F, 0.0F), 3.0F, how == ToolStroke.DIG ? 14 : 18, color);
      }
   }

   private void splitApart(StationView view) {
      ItemStack log = !this.lastShown.isEmpty() ? this.lastShown : this.shownItem;
      if (log.getItem() instanceof BlockItem) {
         view.node("item_block").ifPresent(node -> node.setVisible(false));
         view.node("log_cut").ifPresent(node -> node.setVisible(false));
         LogPieces.Faces faces = LogPieces.faces(view.level(), log);
         List<LogPieces.Piece> pieces = LogPieces.pieces(2.6F, (float[])this.logCuts.clone());

         for (int index = 0; index < pieces.size(); index++) {
            LogPieces.Piece piece = pieces.get(index);
            float out = piece.middle();
            float foot = piece.reach(out);
            float start = foot + 0.25F;
            float yaw = (float) (Math.PI / 2) - out;
            view.node("piece_" + index).ifPresent(node -> {
               node.setPainter((pose, buffers, light) -> LogPieces.draw(pose, buffers, light, faces, piece, 5.2F, 0.0F, 0.0F, yaw, foot));
               node.moveTo(Mth.cos(out) * start, 0.0F, Mth.sin(out) * start, 0.0F);
               node.rotateTo(0.0F, yaw * (180.0F / (float)Math.PI), 0.0F, 0.0F);
               node.scaleTo(1.0F, 0.0F);
               node.setVisible(true);
               float slide = start + 0.5F;
               node.moveTo(Mth.cos(out) * slide, 0.0F, Mth.sin(out) * slide, 0.26F);
               node.rotateTo(58.0F, yaw * (180.0F / (float)Math.PI), 0.0F, 0.26F);
               this.after(0.56F, () -> node.scaleTo(0.0F, 0.2F));
               this.after(0.76F, () -> node.setVisible(false));
            });
         }

         view.playSound(BlockSounds.WOOD_BREAK, "item", 0.6F, 0.8F);
      }
   }

   private static SoundEvent strokeSound(LevelReader level, ToolStroke how, Item tool, ItemStack worked, List<ItemStack> results) {
      return switch (how) {
         case STRIP -> SoundEvents.AXE_STRIP;
         default -> material(level, worked, results) == null ? BlockSounds.WOOD_HIT : material(level, worked, results).getHitSound();
         case SPLIT -> BlockSounds.WOOD_HIT;
         case CUT -> chopSound(tool);
         case SNIP -> SoundEvents.SHEEP_SHEAR;
      };
   }

   private static SoundType material(LevelReader level, ItemStack worked, List<ItemStack> results) {
      if (worked.getItem() instanceof BlockItem block) {
         return block.getBlock().defaultBlockState().getSoundType();
      }

      for (ItemStack result : results) {
         if (result.getItem() instanceof BlockItem block) {
            return block.getBlock().defaultBlockState().getSoundType();
         }
      }

      return null;
   }

   private boolean usable(StationView view, ItemStack stack) {
      return !this.stump || !ChoppingBlockStation.splits(view.level(), stack) && !ChoppingBlockStation.isAxe(stack)
         ? !Cutting.recipesFor(view.level(), stack).isEmpty()
            || this.pages.goesIntoADish(view, stack)
            || Cutting.all(view.level()).stream().anyMatch(recipe -> Cutting.tool(recipe).test(stack))
         : true;
   }

   private static AssemblyRecipes.Finish finish(String name) {
      for (AssemblyRecipes.Finish finish : AssemblyRecipes.Finish.values()) {
         if (finish.name().equals(name)) {
            return finish;
         }
      }

      return AssemblyRecipes.Finish.PRESS;
   }

   private void assembled(StationView view, AssemblyRecipes.Finish finish, List<ItemStack> made) {
      for (int i = 0; i < 9; i++) {
         this.rest(i, jitterX(i), i * 0.65F, jitterZ(i));
      }

      float arrive = Math.max(this.arrive(view, made), this.pourUntil - this.clock);
      int count = this.lastLayers.size();

      float finishing = switch (finish) {
         case TOSS -> 0.53999996F;
         case ROLL -> 0.68F;
         case SKEWER -> 0.18F + (count - 1) * 0.1F + 0.16F;
         case KNEAD -> 0.66F;
         case ARRANGE -> 0.18F + Math.max(0, count - 2) * 0.08F;
         case SANDWICH -> 0.42F;
         case SHAPE -> 0.14F + Math.max(1, count - 1) * 0.12F + 0.1F;
         case FREEZE -> 0.5F;
         case PRESS -> 0.0F;
      };
      this.melting = arrive + finishing + 0.28F;

      for (String dish : List.of("item", "item_block")) {
         view.node(dish).ifPresent(item -> item.scaleTo(arrive + finishing > 0.0F ? 0.0F : 0.3F, 0.0F));
      }

      view.node("pile").ifPresent(pile -> pile.setVisible(false));
      this.then(arrive, () -> {
         switch (finish) {
            case TOSS:
               this.toss(view);
               break;
            case ROLL:
               this.roll(view);
               break;
            case SKEWER:
               this.skewer(view);
               break;
            case KNEAD:
               this.knead(view);
               break;
            case ARRANGE:
               this.arrange(view);
               break;
            case SANDWICH:
               this.sandwich(view);
               break;
            case SHAPE:
               this.shape(view);
               break;
            case FREEZE:
               this.freeze(view);
            case PRESS:
         }

         this.then(finishing, () -> this.pop(view, finish));
      });
   }

   private void rest(int layer, float x, float y, float z) {
      this.restX[layer] = x;
      this.restY[layer] = y;
      this.restZ[layer] = z;
   }

   private void then(float seconds, Runnable run) {
      if (seconds > 0.0F) {
         this.after(seconds, run);
      } else {
         run.run();
      }
   }

   private float arrive(StationView view, List<ItemStack> made) {
      List<ItemStack> layers = made.isEmpty() ? List.copyOf(this.lastLayers) : made;
      float landed = 0.0F;
      int order = 0;

      for (int i = 0; i < layers.size() && i < 9; i++) {
         ItemStack layer = layers.get(i);
         boolean seen = made.isEmpty() || ItemStack.isSameItemSameComponents(this.shownLayers[i], layer);
         float delay = order * 0.16F;
         if (!seen) {
            order++;
            float takes = i > 0 && KitchenLooks.isPoured(layer)
               ? KitchenMotions.Pour.pouredBy(layer)
               : (KitchenLooks.isCracked(layer) ? KitchenMotions.Crack.landsBy() + 0.12F : 0.44F);
            landed = Math.max(landed, delay + takes);
         }

         int index = i;
         view.node("layer_" + i).ifPresent(node -> {
            this.dress(node, index, layer, layers);
            node.rotateTo(0.0F, turn(index), 0.0F, 0.0F);
            node.scaleTo(1.0F, 0.0F);
            node.setVisible(seen);
            if (seen) {
               node.moveTo(jitterX(index), 0.0F, jitterZ(index), 0.0F);
            } else {
               this.after(delay, () -> {
                  node.setVisible(true);
                  this.arrives(view, node, index, layer, true);
               });
            }
         });
      }

      this.lastLayers.clear();
      layers.forEach(layerx -> this.lastLayers.add(layerx.copy()));
      return landed;
   }

   private void pop(StationView view, AssemblyRecipes.Finish finish) {
      for (int i = 0; i < this.lastLayers.size(); i++) {
         int index = i;
         float x = this.restX[i] * 0.4F;
         float y = this.restY[i] * 0.08F - index * 0.65F;
         float z = this.restZ[i] * 0.4F;
         view.node("layer_" + i).ifPresent(node -> {
            node.scaleTo(0.1F, 0.28F);
            node.moveTo(x, y, z, 0.28F);
         });
      }

      boolean flat = ItemVoxels.icon(this.shownItem).isPresent();
      view.node(flat ? "item" : "item_block").ifPresent(item -> {
         item.scaleTo(0.3F, 0.0F);
         item.scaleTo(1.0F, 0.35F);
         item.hopTo(0.0F, flat ? this.pileLift() : 0.0F, 0.0F, 1.6F, 0.35F);
      });
      this.after(0.28F, () -> view.node("pile").ifPresent(pile -> pile.setVisible(this.shownItem.getCount() > 1)));
      Vector3f middle = new Vector3f(this.middleX, this.top + 1.0F, this.middleZ);
      if (finish == AssemblyRecipes.Finish.FREEZE) {
         view.spawnParticles(StationsParticles.DUST, middle, new Vector3f(0.0F, 2.0F, 0.0F), 2.5F, 12, -1510145);
      } else if (finish != AssemblyRecipes.Finish.TOSS && finish != AssemblyRecipes.Finish.ARRANGE) {
         view.spawnParticles(StationsParticles.DUST, middle, new Vector3f(0.0F, 3.0F, 0.0F), 2.5F, 12, -1186868);
      }

      view.spawnParticles(StationsParticles.GLINT, middle, new Vector3f(0.0F, 2.0F, 0.0F), 2.0F, 5, -5728);
      view.playSound(FarmersDelightContent.BOARD_PLACE, "surface", 0.8F, 0.75F);
      view.playSound(SoundEvents.ITEM_PICKUP, "surface", 0.35F, 1.4F);
   }

   private void toss(StationView view) {
      view.node("layer_0").ifPresent(bowl -> {
         bowl.hopTo(jitterX(0), 0.0F, jitterZ(0), 0.9F, 0.16F);
         bowl.rotateTo(-12.0F, 0.0F, 0.0F, 0.08F);
         this.after(0.08F, () -> bowl.rotateTo(0.0F, 0.0F, 0.0F, 0.08F));
      });
      int count = this.lastLayers.size();

      for (int i = 1; i < count; i++) {
         int index = i;
         int landsAt = count - i;
         this.rest(i, jitterX(landsAt), landsAt * 0.65F, jitterZ(landsAt));
         float height = 4.0F + i * 37 % 5 * 0.6F;
         float side = i % 2 == 0 ? 1.0F : -1.0F;
         float spin = turn(landsAt) + side * (120.0F + index * 53 % 80);
         view.node("layer_" + i).ifPresent(node -> {
            node.hopTo(jitterX(landsAt), (landsAt - index) * 0.65F, jitterZ(landsAt), height, 0.42F);
            node.rotateTo(side * 40.0F, (turn(index) + spin) / 2.0F, -side * 40.0F * 0.6F, 0.21F);
            this.after(0.21F, () -> node.rotateTo(0.0F, spin, 0.0F, 0.21F));
         });
         this.after(0.42F - 0.02F * i, () -> view.playSound(FarmersDelightContent.BOARD_PLACE, "surface", 0.3F, 1.3F + 0.05F * index));
      }

      view.playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), "surface", 0.5F, 1.4F);
   }

   private void roll(StationView view) {
      int count = this.lastLayers.size();

      for (int i = 0; i < count; i++) {
         int index = i;
         float y = i * 0.65F * 0.6F;
         this.rest(i, 0.0F, y, 0.0F);
         view.node("layer_" + i).ifPresent(node -> {
            node.moveTo(0.0F, y - index * 0.65F, 0.0F, 0.12F);
            node.rotateTo(0.0F, turn(index) * 0.3F, 0.0F, 0.12F);
         });
      }

      for (int stroke = 0; stroke <= 3; stroke++) {
         float amount = stroke == 3 ? 0.0F : (stroke % 2 == 0 ? 1.0F : -1.0F) * (3 - stroke) / 3.0F;
         int at = stroke;
         this.after(0.12F + stroke * 0.14F, () -> {
            for (int i = 0; i < count; i++) {
               int index = i;
               view.node("layer_" + i).ifPresent(node -> {
                  node.moveTo(0.0F, this.restY[index] - index * 0.65F, amount * 1.6F, 0.14F);
                  node.rotateTo(amount * 25.0F, turn(index) * 0.3F, 0.0F, 0.14F);
               });
            }

            if (at < 3) {
               view.playSound(BlockSounds.WOOL_STEP, "surface", 0.3F, 1.2F + 0.1F * at);
            }
         });
      }
   }

   private void skewer(StationView view) {
      int count = this.lastLayers.size();
      int pieces = Math.max(1, count - 1);
      ItemVoxels.Axis stick = axis(this.lastLayers.get(0));
      float baseX = jitterX(0);
      float baseZ = jitterZ(0);
      float[] tip = stick.at(0.0F);
      float stand = (float)Math.toDegrees(Math.atan2(stick.dirX(), stick.dirZ()));
      float y = 0.65F;

      for (int i = 1; i < count; i++) {
         int index = i;
         float share = pieces == 1 ? 0.37F : 0.62F - 0.5F * (i - 1) / (pieces - 1.0F);
         float[] at = stick.at(share);
         float x = baseX + at[0];
         float z = baseZ + at[1];
         this.rest(i, x, y, z);
         this.after((i - 1) * 0.1F, () -> view.node("layer_" + index).ifPresent(node -> {
            node.moveTo(baseX + tip[0], y - index * 0.65F, baseZ + tip[1], 0.18F);
            node.rotateTo(-60.0F, stand, 0.0F, 0.18F);
            node.scaleTo(0.7F, 0.18F);
            this.after(0.14400001F, () -> view.playSound(FarmersDelightContent.BOARD_PLACE, "surface", 0.3F, 1.4F + 0.06F * index));
         }));
      }

      this.after(0.18F + (count - 1) * 0.1F, () -> {
         for (int ix = 1; ix < count; ix++) {
            int indexx = ix;
            view.node("layer_" + ix).ifPresent(node -> node.moveTo(this.restX[indexx], this.restY[indexx] - indexx * 0.65F, this.restZ[indexx], 0.16F));
         }

         view.playSound(BlockSounds.WOOD_HIT, "surface", 0.25F, 1.6F);
      });
   }

   private void knead(StationView view) {
      int count = this.lastLayers.size();

      for (int i = 0; i < count; i++) {
         int index = i;
         float y = i * 0.65F * 0.35F;
         this.rest(i, jitterX(i) * 0.5F, y, jitterZ(i) * 0.5F);
         view.node("layer_" + i).ifPresent(node -> node.moveTo(this.restX[index], y - index * 0.65F, this.restZ[index], 0.12F));
      }

      view.playSound(FarmersDelightContent.BOARD_PLACE, "surface", 0.5F, 0.7F);

      for (int push = 0; push < 3; push++) {
         float twist = (push % 2 == 0 ? 1.0F : -1.0F) * 22.0F;
         float at = 0.12F + push * 0.09F * 2.0F;
         this.after(at, () -> {
            for (int i = 0; i < count; i++) {
               int index = i;
               float out = (index % 2 == 0 ? 1.0F : -1.0F) * 1.2F;
               view.node("layer_" + i).ifPresent(node -> {
                  node.moveTo(this.restX[index] + out, -index * 0.65F, this.restZ[index] + out * 0.6F, 0.09F);
                  node.rotateTo(0.0F, turn(index) + twist, 0.0F, 0.18F);
               });
            }

            view.playSound(BlockSounds.WOOL_STEP, "surface", 0.45F, 0.75F);
         });
         this.after(at + 0.09F, () -> {
            for (int i = 0; i < count; i++) {
               int index = i;
               view.node("layer_" + i).ifPresent(node -> node.moveTo(this.restX[index], this.restY[index] - index * 0.65F, this.restZ[index], 0.09F));
            }
         });
      }
   }

   private void arrange(StationView view) {
      int count = this.lastLayers.size();
      int sides = Math.max(1, count - 2);

      for (int i = 1; i < count; i++) {
         int index = i;
         float x = jitterX(0);
         float z = jitterZ(0);
         if (i > 1) {
            float around = (float) (Math.PI * 2) * (i - 2) / sides + 0.6F;
            x += Mth.cos(around) * 2.4F;
            z += Mth.sin(around) * 2.4F;
         }

         float y = 0.65F;
         this.rest(i, x, y, z);
         float px = x;
         float pz = z;
         this.after(Math.max(0, i - 2) * 0.08F, () -> view.node("layer_" + index).ifPresent(node -> {
            node.moveTo(px, y - index * 0.65F, pz, 0.18F);
            node.scaleTo(index == 1 ? 1.0F : 0.8F, 0.18F);
            node.rotateTo(0.0F, turn(index) * 0.5F, 0.0F, 0.18F);
            this.after(0.14400001F, () -> view.playSound(FarmersDelightContent.BOARD_PLACE, "surface", 0.3F, 1.25F + 0.05F * index));
         }));
      }
   }

   private void sandwich(StationView view) {
      int count = this.lastLayers.size();
      ItemStack bread = this.lastLayers.get(0);
      Optional<ItemVoxels.Icon> icon = ItemVoxels.icon(bread);
      if (!icon.isEmpty()) {
         ItemVoxels.Icon bottom = icon.get().half(false);
         ItemVoxels.Icon top = icon.get().half(true);
         view.node("layer_0").ifPresent(node -> node.setShape(ItemVoxels.build(bottom, 10.0F, List.of(), 0.0F), bottom.sprite()));
         float x = jitterX(0);
         float z = jitterZ(0);
         float over = count * 0.65F;
         this.ghost(view, bread, 10.0F).ifPresent(lid -> {
            lid.setShape(ItemVoxels.build(top, 10.0F, List.of(), 0.0F), top.sprite());
            lid.moveTo(x, 0.0F, z, 0.0F);
            lid.moveTo(x, over + 3.0F, z, 0.16F);
            this.after(0.16F, () -> lid.moveTo(x, over, z, 0.16F));
            this.after(0.32F, () -> {
               view.playSound(FarmersDelightContent.BOARD_PLACE, "surface", 0.6F, 0.9F);
               lid.moveTo(x, over - 0.3F, z, 0.05F);
               this.after(0.05F, () -> lid.moveTo(x, over, z, 0.05F));
            });
            this.after(0.42F, () -> {
               lid.scaleTo(0.1F, 0.28F);
               lid.moveTo(x * 0.4F, over * 0.08F, z * 0.4F, 0.28F);
            });
            this.after(0.7F, () -> lid.setVisible(false));
         });

         for (int i = 0; i < count; i++) {
            this.rest(i, jitterX(i), i * 0.65F, jitterZ(i));
         }
      }
   }

   private void shape(StationView view) {
      int count = this.lastLayers.size();
      ItemVoxels.Axis rice = axis(this.lastLayers.get(0));
      float along = (float)Math.toDegrees(-rice.along());
      view.node("layer_0").ifPresent(node -> {
         node.scaleTo(0.8F, 0.14F);
         node.hopTo(jitterX(0), 0.0F, jitterZ(0), 0.3F, 0.14F);
      });
      view.playSound(BlockSounds.WOOL_STEP, "surface", 0.35F, 1.1F);

      for (int i = 1; i < count; i++) {
         int index = i;
         float shift = (i - (count - 1) / 2.0F - 0.5F) * 0.8F;
         float x = jitterX(0) + rice.dirX() * shift;
         float z = jitterZ(0) + rice.dirZ() * shift;
         float y = 0.52F + (i - 1) * 0.15F;
         this.rest(i, x, y, z);
         this.after(0.14F + (i - 1) * 0.12F, () -> view.node("layer_" + index).ifPresent(node -> {
            node.moveTo(x, y - index * 0.65F, z, 0.12F);
            node.rotateTo(0.0F, along + 45.0F, 0.0F, 0.12F);
            view.playSound(FarmersDelightContent.BOARD_PLACE, "surface", 0.3F, 1.3F + 0.05F * index);
         }));
      }

      this.rest(0, jitterX(0), 0.0F, jitterZ(0));
      float pressAt = 0.14F + Math.max(1, count - 1) * 0.12F;
      this.after(pressAt, () -> {
         for (int i = 0; i < count; i++) {
            int indexx = i;
            view.node("layer_" + i).ifPresent(node -> node.hopTo(this.restX[indexx], this.restY[indexx] - indexx * 0.65F, this.restZ[indexx], -0.25F, 0.1F));
         }

         view.playSound(BlockSounds.WOOL_STEP, "surface", 0.4F, 0.9F);
      });
   }

   private void freeze(StationView view) {
      int count = this.lastLayers.size();
      ItemVoxels.Axis stick = axis(this.lastLayers.get(0));
      float[] top = stick.at(0.28F);
      float x = jitterX(0) + top[0];
      float z = jitterZ(0) + top[1];

      for (int i = 1; i < count; i++) {
         int index = i;
         boolean ice = this.lastLayers.get(i).is(Items.ICE) || this.lastLayers.get(i).is(Items.PACKED_ICE);
         float ox = (i * 37 % 5 - 2) * 0.35F;
         float oz = (i * 53 % 5 - 2) * 0.35F;
         float y = 0.65F + i * 0.12F;
         this.rest(i, x + ox, y, z + oz);
         view.node("layer_" + i).ifPresent(node -> {
            node.moveTo(x + ox, y - index * 0.65F, z + oz, 0.2F);
            node.scaleTo(ice ? 0.0F : 0.75F, ice ? 0.35000002F : 0.2F);
         });
      }

      this.after(0.2F, () -> {
         Vector3f at = new Vector3f(this.middleX + x, this.top + 1.3F, this.middleZ + z);
         view.spawnParticles(StationsParticles.DUST, at, new Vector3f(0.0F, 1.5F, 0.0F), 1.8F, 10, -1510145);
         view.spawnParticles(StationsParticles.GLINT, at, new Vector3f(0.0F, 1.0F, 0.0F), 1.5F, 4, -1510145);
         view.playSound(BlockSounds.GLASS_BREAK, "surface", 0.2F, 1.8F);

         for (int ix = 1; ix < count; ix++) {
            view.node("layer_" + ix).ifPresent(node -> node.setTint(-1510145));
         }
      });
   }

   private void dress(NodeView node, int index, ItemStack layer, List<ItemStack> layers) {
      if (index > 0 && index - 1 < layers.size() && KitchenLooks.isPoured(layer)) {
         ItemStack under = KitchenLooks.opened(layers.get(index - 1));
         Optional<ItemVoxels.Icon> shape = ItemVoxels.icon(under);
         Optional<KitchenLooks.Liquid> liquid = KitchenLooks.liquid(layer);
         if (shape.isPresent() && liquid.isPresent()) {
            float size = (index - 1 == 0 ? 10.0F : 9.0F) * 0.85F;
            KitchenLooks.Liquid it = liquid.get();
            node.setShape(ItemVoxels.film(shape.get(), size, 0.12F, it.icon(), it.column(), it.row(), it.lightColumn(), it.lightRow()), it.icon().sprite());
            node.setTint(-1);
            return;
         }
      }

      ItemStack look = KitchenLooks.opened(layer);
      node.setShape(shape(look, index == 0 ? 10.0F : 9.0F, List.of(), 0.0F), sprite(look));
      node.setTint(KitchenLooks.isCracked(layer) ? -924392744 : -1);
   }

   private void arrives(StationView view, NodeView node, int index, ItemStack layer, boolean fromPlayer) {
      float x = jitterX(index);
      float z = jitterZ(index);
      if (index > 0 && KitchenLooks.isPoured(layer) && view.node("hand_0").isPresent()) {
         node.moveTo(x, 0.0F, z, 0.0F);
         node.scaleTo(0.2F, 0.0F);
         node.setVisible(false);
         NodeView hand = (NodeView)view.node("hand_0").get();
         float top = this.top + index * 0.65F + 0.3F;
         Vector3f from = this.handFrom(view, top + 4.0F, fromPlayer, x, z);
         KitchenMotions.Pour pour = new KitchenMotions.Pour(
            hand, "pour", layer, from, new Vector3f(this.middleX + x, top, this.middleZ + z), () -> top, null, 5.0F, -1.0F, 0.0F
         );
         pour.onFlow(() -> {
            node.setVisible(true);
            node.scaleTo(1.0F, pour.flowTime());
         });
         this.startHand(pour);
         this.pourUntil = this.clock + pour.pouredBy();
      } else if (KitchenLooks.isCracked(layer) && view.node("hand_0").isPresent() && view.node("spill_0").isPresent()) {
         node.moveTo(x, 0.0F, z, 0.0F);
         node.setVisible(false);
         float top = this.top + index * 0.65F;
         Vector3f from = this.handFrom(view, top + 4.0F, fromPlayer, x, z);
         Vector3f knock = new Vector3f(this.middleX - 5.5F, this.top, this.middleZ + z);
         float size = index == 0 ? 10.0F : 9.0F;
         this.startHand(
            new KitchenMotions.Crack(
                  (NodeView)view.node("hand_0").get(),
                  (NodeView)view.node("spill_0").get(),
                  layer,
                  from,
                  knock,
                  new Vector3f(this.middleX + x, 0.0F, this.middleZ + z),
                  () -> top,
                  null,
                  3.6F,
                  size,
                  false,
                  0.0F
               )
               .insideTurn(turn(index))
               .onLanded(() -> {
                  node.setVisible(true);
                  view.playSound(FarmersDelightContent.BOARD_PLACE, "surface", 0.4F, 1.4F);
               })
         );
      } else {
         if (fromPlayer) {
            this.landFromPlayer(view, node, x, 0.0F, z);
            view.playSound(FarmersDelightContent.BOARD_PLACE, "surface", 0.7F, 1.15F + 0.05F * index);
         } else {
            this.land(view, node, x, 0.0F, z);
         }
      }
   }

   private void startHand(KitchenMotions.Motion motion) {
      if (this.handMotion != null) {
         this.handMotion.stop();
      }

      this.handMotion = motion;
   }

   private Vector3f handFrom(StationView view, float height, boolean fromPlayer, float x, float z) {
      if (fromPlayer) {
         Vector3f off = FromPlayer.offset(view, height, 0, 1);
         return new Vector3f(this.middleX + x + off.x, height, this.middleZ + z + off.z);
      } else {
         Optional<Vector3f> cursor = view.isFocused() ? view.cursorOn(height) : Optional.empty();
         return cursor.orElse(new Vector3f(this.middleX + x, height + 2.0F, this.middleZ + z));
      }
   }

   public void tick(StationView view) {
      int dishes = this.pages.version(view);
      if (dishes != this.usableFor) {
         this.usableFor = dishes;
         this.usable.clear();
      }

      if (!Float.isNaN(this.melting)) {
         this.melting -= 0.05F;
         if (this.melting <= 0.0F) {
            this.melting = Float.NaN;

            for (int i = 0; i < 9; i++) {
               this.shownLayers[i] = ItemStack.EMPTY;
               view.node("layer_" + i).ifPresent(node -> {
                  node.scaleTo(1.0F, 0.0F);
                  node.setVisible(false);
               });
            }
         }
      }

      this.refresh(view);
      view.node("item_gone").filter(gone -> gone.isVisible() && !gone.isMoving()).ifPresent(gone -> gone.setVisible(false));
      view.node("block_gone").filter(gone -> gone.isVisible() && !gone.isMoving()).ifPresent(gone -> gone.setVisible(false));
   }

   private static SoundEvent chopSound(Item tool) {
      if (tool.builtInRegistryHolder().is(ItemTags.AXES)) {
         return SoundEvents.AXE_STRIP;
      } else {
         return tool.builtInRegistryHolder().is(ItemTags.SHOVELS) ? SoundEvents.SHOVEL_FLATTEN : FarmersDelightContent.KNIFE_CUT;
      }
   }

   private record Step(float at, Runnable run) {
   }
}
