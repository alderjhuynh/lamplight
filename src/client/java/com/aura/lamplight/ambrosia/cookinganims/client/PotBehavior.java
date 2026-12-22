package com.aura.lamplight.ambrosia.cookinganims.client;

import com.aura.lamplight.ambrosia.stations.api.client.StationsParticles;
import com.aura.lamplight.ambrosia.stations.api.client.Floater;
import com.aura.lamplight.ambrosia.stations.api.client.HandFeel;
import com.aura.lamplight.ambrosia.stations.api.client.MeshShape;
import com.aura.lamplight.ambrosia.stations.api.client.NodeView;
import com.aura.lamplight.ambrosia.stations.api.client.StationBehavior;
import com.aura.lamplight.ambrosia.stations.api.client.StationView;
import com.aura.lamplight.ambrosia.stations.api.client.MeshShape.Builder;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent.Click;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent.Stroke;
import com.aura.lamplight.ambrosia.stations.api.scene.Visual;
import com.aura.lamplight.ambrosia.stations.api.state.StationState;
import com.aura.lamplight.ambrosia.stations.api.state.StationState.Changes;
import com.aura.lamplight.ambrosia.cookinganims.Clamp;
import com.aura.lamplight.ambrosia.cookinganims.FarmersDelightContent;
import com.aura.lamplight.ambrosia.cookinganims.RecipeParts;
import com.aura.lamplight.ambrosia.cookinganims.platform.Platform;
import com.aura.lamplight.ambrosia.cookinganims.station.CookingPotStation;
import com.aura.lamplight.ambrosia.cookinganims.station.KitchenPot;
import com.aura.lamplight.ambrosia.cookinganims.station.PotLogic;
import com.aura.lamplight.ambrosia.cookinganims.station.ScrollPot;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.DoubleSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.aura.lamplight.ambrosia.cookinganims.delight.CookingPotRecipe;

public final class PotBehavior implements StationBehavior {
   private static final int SLOTS = 6;
   private static final String[] ITEM_NODES = nodes("item_");
   private static final String[] MELT_NODES = nodes("melt_");
   private static final float SPOON_CLICK = 0.3F;
   private static final Identifier BADGE_TEXTURE = Identifier.fromNamespaceAndPath("minecraft", "block/white_concrete");
   private static final float ITEM_REST = 7.75F;
   private static final float DRIFT_RADIUS = 2.2F;
   private static final float PIXEL = 0.125F;
   static final String[] STAR = new String[]{"..#..", ".###.", "#####", ".###.", ".#.#."};
   static final int STAR_SIZE = 5;
   private static final int STARS = 3;
   private static final int STAR_GAP = 1;
   private static final int STAR_TOP = -14;
   private static final int BAR_LEFT = -7;
   private static final int BAR_TOP = 10;
   private static final int BAR_LENGTH = 14;
   private static final float GRADE_WAIT = 0.3F;
   private static final float GRADE_SHOWN = 2.8F;
   private static final float GRADE_STAGGER = 0.18F;
   private static final float[] GRADE_PITCH = new float[]{1.0F, 1.26F, 1.5F};
   private static final String[] PLUS = new String[]{"...", ".#.", "###", ".#.", "..."};
   static final String[][] DIGITS = new String[][]{
      {"###", "#.#", "#.#", "#.#", "###"},
      {".#.", "##.", ".#.", ".#.", "###"},
      {"###", "..#", "###", "#..", "###"},
      {"###", "..#", ".##", "..#", "###"},
      {"#.#", "#.#", "###", "..#", "..#"},
      {"###", "#..", "###", "..#", "###"},
      {"###", "#..", "###", "#.#", "###"},
      {"###", "..#", ".#.", ".#.", ".#."},
      {"###", "#.#", "###", "#.#", "###"},
      {"###", "#.#", "###", "..#", "###"}
   };
   private static final int COUNT_RIGHT = 9;
   static final String[] FLAME = new String[]{"..#..", ".##.#", "#####", "#####", ".###."};
   private static final int FLAME_LEFT = -2;
   private static final int FLAME_TOP = 8;
   private static final int COUNT_TOP = 4;
   private static final Vector3f ITEM_MIDDLE = new Vector3f(8.0F, 8.0F, 8.0F);
   private static final Vector3f RISE = new Vector3f(0.0F, 3.5F, 0.0F);
   private static final Vector3f STEAM_RISE = new Vector3f(0.0F, 3.2F, 0.0F);
   private static final int STEAM_COLOR = 1828716543;
   private static final Vector3f SPLASH_UP = new Vector3f(0.0F, 7.0F, 0.0F);
   private static final int DIAL_COLOR = -13461;
   private static final int TRACK_COLOR = 1358951132;
   private static final int PLATE_COLOR = -1944185844;
   private static final int PIECES_BASE = 14;
   private static final int PIECES_PER_SERVING = 5;
   private static final int PIECES_MOST = 32;
   private static final float SWELL_TIME = 0.16F;
   private static final float SWELL = 1.4F;
   private static final float MELT_TIME = 0.55F;
   private static final float MELT_STAGGER = 0.07F;
   private static final float PIECES_WAIT = 0.25F;
   private static final Vector3f PUFF_UP = new Vector3f(0.0F, 4.0F, 0.0F);
   private static final int GLINT_COLOR = -5728;
   private static final int WATER_ALPHA = 160;
   private static final int SOUP_ALPHA = 240;
   private static final int OOZE_ALPHA = 224;
   private static final float OOZE_TAKES = 0.35F;
   private static final float RAW_TINT = 0.3F;
   private static final float SPOON_REACH = 2.3F;
   private static final float STIR_LEAN = 7.0F;
   private static final float SPOON_RADIUS = 1.05F;
   private static final float SPOON_HOME_EASE = 0.6F;
   private static final float SPOON_HOME_RATE = 1.8F;
   private static final float SPOON_HOME_GRIP = 2.0F;
   private static final float ITEM_CLEARANCE = 2.1F;
   private static final float ITEM_ROOM = 2.9F;
   private static final float ITEM_RADIUS = 1.15F;
   private static final float POT_HALF = 5.0F;
   private static final float TUMBLE_FROM = 0.3F;
   private static final float TUMBLE_RATE = 0.35F;
   private static final float TUMBLE_TIME = 0.7F;
   private static final float TUMBLE_HOP = 0.7F;
   private static final float PUSH_HALF_LIFE = 0.35F;
   private static final float HAND_MEMORY = 2.5F;
   private static final float SEND_INTERVAL = 0.12F;
   private static final float SEND_TRAVEL = 0.2F;
   private static final float RIPPLE_INTERVAL = 0.09F;
   private static final float RIPPLE_STRENGTH = 0.17F;
   private static final float BODY_RESTING = 0.3F;
   private static final float BODY_COOKING = 0.7F;
   private static final float STIR_VOLUME = 0.7F;
   private static final float BLUB_VOLUME = 0.32F;
   private static final float SIZZLE_VOLUME = 0.22F;
   private static final float ADD_FOOD_VOLUME = 0.16F;
   private static final float BOIL_EVERY = 2.6F;
   private static final float BOIL_EVERY_COOKING = 1.7F;
   private static final float SIZZLE_EVERY = 3.0F;
   private static final float BLUB_GAP = 0.11F;
   private static final int MOST_BLUBS = 9;
   private static final float SWIRL_HALF_LIFE = 0.9F;
   private static final float ITEM_WAKE = 0.7F;
   private static final float WATER_WAKE_LIFE = 1.2F;
   private static final float SOUP_WAKE_LIFE = 9.0F;
   private static final float WATER_WAKE_CONTRAST = 0.25F;
   private static final float SOUP_WAKE_CONTRAST = 1.0F;
   private static final float ITEM_WAKE_WIDTH = 1.4F;
   private static final float ITEM_WAKE_FROM = 0.4F;
   private static final float ITEM_WAKE_RANGE = 1.6F;
   private static final float SWIRL_SPEED = 1.5F;
   private static final float CALM_DRIFT = 0.05F;
   private static final float EDGE_BUBBLE_SIZE = 0.5F;
   private static final float ARRIVE_STAGGER = 0.16F;
   private static final float ARRIVE_TIME = 0.4F;
   private static final float ARRIVE_FROM = 9.0F;
   private static final float ARRIVE_ARC = 4.0F;
   private static final int OFFERED = -1929379841;
   private static final float OFFER_LIFT = 1.5F;
   private static final float OFFER_AWAY = 0.35F;
   private static final List<String> BADGE_PARTS = List.of("badge", "dial_track", "dial", "preview");
   private final int slots;
   private final float brothFloor;
   private final float brothDepth;
   private final float spoonEnd;
   private final int liquid;
   private final float rimTop;
   private final float restLean;
   private final PotScroll scroll;
   private Identifier waitingFor;
   private Identifier cookedUnder;
   private String cookedBase;
   private final RecipeBook book;
   private final UsableCache usable = new UsableCache();
   private final ItemStack[] shown = new ItemStack[6];
   private ItemStack preview = ItemStack.EMPTY;
   private boolean here;
   private float shownProgress;
   private float shownStars;
   private float gradeAge = Float.NaN;
   private float time;
   private float bubbles;
   private float edgeBubbles;
   private float steam;
   private final float[] places = new float[6];
   private float level;
   private float turned;
   private float circleStart = Float.NaN;
   private int drawnDial = -1;
   private int drawnTrack = -1;
   private int bubbleColor = -1;
   private Item forMeal;
   private List<Floater> mealPieces = List.of();
   private int servings = -1;
   private final float[] meltAge = new float[6];
   private final float[] meltX = new float[6];
   private final float[] meltY = new float[6];
   private final float[] meltZ = new float[6];
   private final float[] arriveAge = new float[6];
   private final float[] arriveX = new float[6];
   private final float[] arriveZ = new float[6];
   private final KitchenMotions.Motion[] going = new KitchenMotions.Motion[6];
   private final boolean[] sunk = new boolean[6];
   private final boolean[] again = new boolean[6];
   private KitchenMotions.Dip dip;
   private final Vector3f scoopAt = new Vector3f();
   private float scoopScale = 1.0F;
   private float scoopedHere = -10.0F;
   private int brothTarget;
   private int brothShown;
   private boolean brothKnown;
   private boolean recolour;
   private float piecesWait;
   private int brothColor;
   private static final float HAND_SIZE = 2.9F;
   private static final float EGG_SIZE = 2.4F;
   private static final float EGG_INSIDE = 2.6F;
   private static final float POUR_SPREAD = 1.4F;
   private static final float POUR_X = 7.4F;
   private static final float POUR_Z = 8.8F;
   private static final float RIM_OUT = 5.0F;
   private static final float RECOLOUR_RATE = 4.0F;
   private static final Vector3f SCOOP_ORIGIN = new Vector3f(8.0F, 8.0F, 8.0F);
   private static final float SCOOP_BASE = 0.3F;
   private static final float POURED_SHARE = 0.6F;
   private static final float FILLED_SCALE = 0.45F;
   private static final float FILLED_LIFT = 5.0F;
   private static final float TAKE_BACK_SCALE = 0.6F;
   private float shownTurn = Float.NaN;
   private float shownFacing = Float.NaN;
   private boolean stroking;
   private float tipX;
   private float tipZ;
   private float grip;
   private float homing;
   private float swirl;
   private float handLeft;
   private float spoonX;
   private float spoonZ;
   private final float[] itemX = new float[6];
   private final float[] itemZ = new float[6];
   private final float[] lastItemX = new float[6];
   private final float[] lastItemZ = new float[6];
   private final boolean[] itemFloating = new boolean[6];
   private final float[] pushX = new float[6];
   private final float[] tumbling = new float[6];
   private final float[] pushZ = new float[6];
   private float swirlSign = 1.0F;
   private float strokeStart;
   private ItemStack offered = ItemStack.EMPTY;
   private Item offeredItem;
   private ItemStack takeBack = ItemStack.EMPTY;
   private float scoopedAt = -10.0F;
   private boolean heldByClick;
   private final Matrix4f potInverse = new Matrix4f();
   private final Quaternionf lean = new Quaternionf();
   private final Vector3f restAxis = new Vector3f();
   private final Vector3f leanAxis = new Vector3f();
   private final Vector3f poseAngles = new Vector3f();
   private final Vector3f spoonTip = new Vector3f();
   private final Vector3f spoonThrough = new Vector3f();
   private final float[][] obstacles = new float[7][];
   private final ItemStack[] cookedFor = new ItemStack[6];
   private ItemStack cookedMade = ItemStack.EMPTY;
   private float sendClock;
   private float sendTravel;
   private float rippleClock;
   private float boilClock;
   private float sizzleClock;
   private int blubs;
   private float blubClock;
   private int piecesShown;
   private static final float STIR_FELT = 0.5F;

   public PotBehavior(StationView view) {
      this(view, PotBehavior.Shape.COOKING_POT);
   }

   public PotBehavior(StationView view, PotBehavior.Shape shape) {
      this.slots = shape.slots();
      this.brothFloor = shape.floor();
      this.brothDepth = shape.depth();
      this.spoonEnd = shape.spoonEnd();
      this.liquid = shape.liquid();
      this.rimTop = shape.rim();
      this.restLean = shape.lean();
      this.scroll = shape.scroll() ? new PotScroll() : null;
      this.book = new RecipeBook(new PotBook(this.slots));
      Arrays.fill(this.shown, ItemStack.EMPTY);
      Arrays.fill(this.meltAge, Float.NaN);
      Arrays.fill(this.arriveAge, Float.NaN);
      Arrays.fill(this.sunk, false);
   }

   public void onSceneReady(StationView view) {
      PotLookCheck.check(view.level().getBlockState(view.pos()), view.level().getBlockEntity(view.pos()));
      this.drawnDial = -1;
      this.drawnTrack = -1;
      this.shownTurn = Float.NaN;
      view.node("dial").ifPresent(dial -> dial.setTint(-13461));
      view.node("dial_track").ifPresent(track -> track.setTint(1358951132));
      view.node("badge").ifPresent(plate -> {
         plate.setTint(-1944185844);
         Builder shape = MeshShape.builder();
         pixels(shape, -10.0F, -16.0F, 20.0F, 28.0F);
         pixels(shape, -9.0F, -17.0F, 18.0F, 1.0F);
         pixels(shape, -9.0F, 12.0F, 18.0F, 1.0F);
         plate.setShape(shape.build(), BADGE_TEXTURE, true);
      });

      for (String part : BADGE_PARTS) {
         view.node(part).ifPresent(node -> node.setOnTop(true));
      }

      view.node("book_open").ifPresent(node -> node.setPainter(this.book));
      view.setLift(POT_LIFT);
      if (this.scroll != null) {
         this.scroll.ready(view);
      }

      for (int i = 0; i < 6; i++) {
         if (this.going[i] != null) {
            this.going[i].stop();
            this.going[i] = null;
         }
      }

      if (this.dip != null) {
         this.dip.stop();
         this.dip = null;
      }

      Arrays.fill(this.shown, ItemStack.EMPTY);
      Arrays.fill(this.meltAge, Float.NaN);
      this.offeredItem = null;
      this.forMeal = null;
      this.refresh(view, true);
   }

   public void onOpen(StationView view) {
      this.usable.clear();
      view.setInventoryFilter(stack -> this.usable.test(stack, it -> usable(view, it)));
      this.book.opened(view);
      this.refresh(view, true);
      if (this.scroll != null) {
         this.scroll.opened(view);
      }
   }

   public void onClose(StationView view) {
      this.stroking = false;
      this.heldByClick = false;
      this.book.shut(view);
      this.refresh(view, true);
   }

   public void onStateChanged(StationView view, Changes changes) {
      this.refresh(view, false);
   }

   @SuppressWarnings("incomplete-switch")
   public void onEvent(StationView view, SceneEvent event) {
      if (event instanceof Stroke stroke) {
         switch (stroke.phase()) {
            case START:
               this.stroking = true;
               if (!this.heldByClick) {
                  this.strokeStart = this.time;
               }
               break;
            case END:
               this.stroking = false;
               if (this.heldByClick) {
                  this.heldByClick = false;
               } else if (this.time - this.strokeStart < 0.3F) {
                  this.heldByClick = true;
                  view.holdStroke();
               }
         }
      }

      if (event instanceof Click click && click.node().equals("book_open")) {
         this.book.click(view, click.button());
      } else if (event instanceof Click click && click.node().equals("soup") && click.button() == 0 && !this.offered.isEmpty()) {
         CompoundTag how = new CompoundTag();
         how.putBoolean("from_inventory", true);
         how.putBoolean("all", Minecraft.getInstance().hasShiftDown());
         view.sendAction("scoop", how);
         this.scoopedAt = this.time;
         ItemStack meal = view.state().getItem(CookingPotStation.MEAL_SLOT);
         if (!isFilledNotDipped(this.offered) && !meal.isEmpty()) {
            this.dipOffered(view, meal.getItem(), () -> {});
         }
      } else if (event instanceof Click click && click.node().equals("sunk") && !this.takeBack.isEmpty()) {
         view.sendAction("take_back", new CompoundTag());
         this.dipOffered(view, this.takeBack.getItem(), () -> view.playSound(PotSounds.SCOOP, "broth", 0.45F, 1.1F));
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
      } else if (this.scroll != null && !"preview".equals(node) && this.scroll.click(view, stack)) {
         return true;
      } else if (!"preview".equals(node) && canScoop(view, stack)) {
         CompoundTag how = new CompoundTag();
         how.putBoolean("all", shift);
         view.sendAction("scoop", how);
         float surface = this.brothFloor + this.brothDepth * this.level;
         view.cursorOn(surface)
            .ifPresent(
               point -> {
                  this.scoopedHere = this.time;
                  view.node("broth").ifPresent(broth -> broth.ripple(point.x, point.z, 0.45F));
                  view.spawnParticles(
                     StationsParticles.SPLASH, new Vector3f(point.x, surface, point.z), new Vector3f(0.0F, 6.0F, 0.0F), 0.6F, 4, 0xFF000000 | this.brothColor
                  );
               }
            );
         return true;
      } else {
         return "mouth".equals(node) && FullZone.offer(view, "ingredients", stack, button);
      }
   }

   private void dipOffered(StationView view, Item filled, Runnable onDipped) {
      NodeView node = (NodeView)view.node("scoop").orElse(null);
      if (node != null && node.isVisible()) {
         float surface = this.brothFloor + this.brothDepth * this.level;
         Vector3f away = FromPlayer.point(view, surface + 6.0F, 0, 1).orElse(new Vector3f(this.scoopAt.x, surface + 8.0F, this.scoopAt.z));
         this.dip = new KitchenMotions.Dip(
            node,
            filled,
            this.scoopAt,
            SCOOP_ORIGIN,
            away,
            () -> this.brothFloor + this.brothDepth * this.level,
            (NodeView)view.node("broth").orElse(null),
            this.scoopScale,
            2.4F * this.scoopScale,
            0xFF000000 | this.brothColor,
            onDipped
         );
      }
   }

   private static boolean usable(StationView view, ItemStack stack) {
      KitchenPot pot = KitchenPot.of(view.level().getBlockEntity(view.pos()));
      if (pot != null && pot.cookinganims$servesIn(stack)) {
         return true;
      }

      ScrollPot scrolls = ScrollPot.of(view.level().getBlockEntity(view.pos()));
      return scrolls != null && scrolls.cookinganims$isScroll(stack)
         ? true
         : PotLogic.offered(
            KitchenPot.recipes(view.level().getBlockEntity(view.pos()), view.level()).stream().<CookingPotRecipe>map(RecipeHolder::value).toList(), stack
         );
   }

   private static boolean canScoop(StationView view, ItemStack stack) {
      KitchenPot pot = KitchenPot.of(view.level().getBlockEntity(view.pos()));
      return pot != null && !pot.cookinganims$meal().isEmpty() && pot.cookinganims$isContainerValid(stack);
   }

   private void offerBowl(StationView view) {
      this.offered = ItemStack.EMPTY;
      if (this.dip != null) {
         view.node("soup").ifPresent(soup -> soup.setEnabled(false));
      } else {
         LocalPlayer player = Minecraft.getInstance().player;
         NodeView node = (NodeView)view.node("scoop").orElse(null);
         boolean spoon = this.stroking || this.heldByClick || view.node("ladle").<Boolean>map(NodeView::isHovered).orElse(false);
         if (node != null
            && player != null
            && view.isFocused()
            && !spoon
            && player.inventoryMenu.getCarried().isEmpty()
            && !(this.time - this.scoopedAt < 0.35F)
            && view.level().getBlockEntity(view.pos()) instanceof KitchenPot pot) {
            int var10 = PotLogic.containerSlot(pot, player.getInventory());
            float surface = this.brothFloor + this.brothDepth * this.level;
            Optional<Vector3f> over = var10 < 0
               ? Optional.empty()
               : view.cursorOn(surface + 1.5F).filter(point -> Math.abs(point.x - 8.0F) < 5.0F && Math.abs(point.z - 8.0F) < 5.0F);
            node.setVisible(over.isPresent());
            view.node("soup").ifPresent(soup -> soup.setEnabled(over.isPresent()));
            if (!over.isEmpty()) {
               this.offered = player.getInventory().getItem(var10);
               if (this.offeredItem != this.offered.getItem()) {
                  this.offeredItem = this.offered.getItem();
                  node.setVisual(Visual.ofItem(this.offeredItem).withAnchor(ITEM_MIDDLE));
                  node.setTint(-1929379841);
               }

               this.scoopScale = isFilledNotDipped(this.offered) ? 0.45F : 1.0F;
               node.scaleTo(this.scoopScale, 0.0F);
               float lift = isFilledNotDipped(this.offered) ? 5.0F : 1.5F;
               this.scoopAt.set(over.get().x, surface + lift, over.get().z);
               node.moveTo(over.get().x - 8.0F, surface + lift - 8.0F, over.get().z - 8.0F, 0.0F);
            }
         } else {
            if (node != null) {
               node.setVisible(false);
            }

            view.node("soup").ifPresent(soup -> soup.setEnabled(false));
         }
      }
   }

   private void offerTakeBack(StationView view) {
      this.takeBack = ItemStack.EMPTY;
      NodeView sunkNode = (NodeView)view.node("sunk").orElse(null);
      LocalPlayer player = Minecraft.getInstance().player;
      int last = -1;

      for (int i = 0; i < this.slots; i++) {
         if (this.sunk[i] && !this.shown[i].isEmpty()) {
            last = i;
         }
      }

      boolean spoon = this.stroking || this.heldByClick || view.node("ladle").<Boolean>map(NodeView::isHovered).orElse(false);
      boolean on = sunkNode != null
         && player != null
         && view.isFocused()
         && !spoon
         && this.offered.isEmpty()
         && last >= 0
         && player.inventoryMenu.getCarried().isEmpty()
         && this.dip == null
         && this.time - this.scoopedAt >= 0.35F;
      float surface = this.brothFloor + this.brothDepth * this.level;
      if (sunkNode != null) {
         sunkNode.setEnabled(on);
         sunkNode.moveTo(0.0F, surface, 0.0F, 0.0F);
      }

      NodeView node = (NodeView)view.node("scoop").orElse(null);
      if (on && node != null && sunkNode.isHovered()) {
         Optional<Vector3f> over = view.cursorOn(surface + 1.5F);
         if (!over.isEmpty()) {
            this.takeBack = this.shown[last];
            Item container = RecipeParts.remainder(this.takeBack.getItem());
            Item shownItem = container != null && container != Items.AIR ? container : this.takeBack.getItem();
            if (this.offeredItem != shownItem) {
               this.offeredItem = shownItem;
               node.setVisual(Visual.ofItem(this.offeredItem).withAnchor(ITEM_MIDDLE));
               node.setTint(-1929379841);
            }

            this.scoopScale = 0.6F;
            node.scaleTo(0.6F, 0.0F);
            node.setVisible(true);
            this.scoopAt.set(over.get().x, surface + 1.5F, over.get().z);
            node.moveTo(over.get().x - 8.0F, surface + 1.5F - 8.0F, over.get().z - 8.0F, 0.0F);
         }
      }
   }

   private static boolean isFilledNotDipped(ItemStack container) {
      return container.getItem() instanceof BlockItem;
   }

   private boolean bowlOverSoup(StationView view) {
      LocalPlayer player = Minecraft.getInstance().player;
      return player != null && view.isFocused() && canScoop(view, player.inventoryMenu.getCarried())
         ? view.cursorOn(this.brothFloor + this.brothDepth * this.level)
            .filter(point -> Math.abs(point.x - 8.0F) < 5.0F && Math.abs(point.z - 8.0F) < 5.0F)
            .isPresent()
         : false;
   }

   public void onEffect(StationView view, Identifier effect, String node, CompoundTag data) {
      if (CookingPotStation.EFFECT_SCOOPED.equals(effect)) {
         this.book.statsChanged();
         if (this.dip == null && this.time - this.scoopedHere > 1.0F) {
            view.node("broth").ifPresent(broth -> broth.ripple(8.0F, 8.0F, 0.5F));
            view.spawnOnLiquid(StationsParticles.SPLASH, "broth", 4, 0xFF000000 | this.brothColor, SPLASH_UP);
         }

         if (isFilledNotDipped(this.offered)) {
            view.node("scoop")
               .<Vector3f>map(NodeView::scenePosition)
               .ifPresent(
                  into -> view.spawnParticles(
                     StationsParticles.DROPLET,
                     new Vector3f(8.0F, this.brothFloor + this.brothDepth * this.level, 8.0F),
                     new Vector3f(into).sub(8.0F, this.brothFloor + this.brothDepth * this.level, 8.0F),
                     0.3F,
                     8,
                     0xFF000000 | this.brothColor
                  )
               );
         }

         view.playSound(PotSounds.SCOOP, "broth", 0.55F, 1.0F);
      }
   }

   private void refresh(StationView view, boolean quiet) {
      StationState state = view.state();
      ItemStack[] items = state.getItems("ingredients");
      ItemStack meal = state.getItem(CookingPotStation.MEAL_SLOT);
      if (this.scroll != null) {
         this.scroll.refresh(view, quiet);
      }

      if (!quiet && this.servings >= 0 && meal.getCount() > this.servings) {
         this.cookedThrough(view, items);
         this.graded(view);
      }

      this.servings = meal.getCount();
      List<Integer> arrivals = new ArrayList<>();
      List<Integer> more = new ArrayList<>();

      for (int i = 0; i < this.slots; i++) {
         ItemStack now = items[i];
         if (!now.isEmpty() && this.shown[i].isEmpty() && !quiet) {
            arrivals.add(i);
         } else if (!quiet && sinks(now) && ItemStack.isSameItem(now, this.shown[i]) && now.getCount() > this.shown[i].getCount()) {
            more.add(i);
         }

         if (now.isEmpty() || quiet) {
            this.arriveAge[i] = Float.NaN;
         }

         if (!ItemStack.isSameItem(now, this.shown[i])) {
            if (this.going[i] != null) {
               this.going[i].stop();
               this.going[i] = null;
            }

            this.again[i] = false;
            this.sunk[i] = quiet && sinks(now);
            int index = i;
            view.node(ITEM_NODES[i]).ifPresent(node -> node.scaleTo(this.sunk[index] ? 0.0F : 1.0F, 0.0F));
         }

         this.shown[i] = now.copy();
      }

      if (arrivals.size() > 1 && !FromPlayer.byHand(view)) {
         float height = this.brothFloor + this.brothDepth * this.level + 9.0F;

         for (int k = 0; k < arrivals.size(); k++) {
            int index = arrivals.get(k);
            Vector3f from = FromPlayer.point(view, height, k, arrivals.size()).orElse(new Vector3f(8.0F, height, 8.0F));
            this.arriveAge[index] = -k * 0.16F;
            this.arriveX[index] = from.x - 8.0F;
            this.arriveZ[index] = from.z - 8.0F;
            if (sinks(this.shown[index])) {
               view.node(ITEM_NODES[index]).ifPresent(node -> node.scaleTo(0.0F, 0.0F));
            }
         }
      } else {
         arrivals.forEach(indexx -> this.splashIn(view, indexx));
      }

      for (int index : more) {
         if (this.going[index] == null && !(this.arriveAge[index] < 0.0F)) {
            this.splashIn(view, index);
         } else {
            this.again[index] = true;
         }
      }

      for (int i = 0; i < this.slots; i++) {
         boolean there = !this.shown[i].isEmpty() && !(this.arriveAge[i] < 0.0F) && !this.sunk[i];
         view.node(ITEM_NODES[i]).ifPresent(node -> node.setEnabled(there));
      }

      view.node("served").ifPresent(node -> node.setEnabled(!state.getItem(CookingPotStation.SERVED_SLOT).isEmpty()));
      this.preview = meal.isEmpty() ? this.cooked(view, items) : meal;
      view.node("preview").ifPresent(node -> {
         node.setVisible(this.here && !this.preview.isEmpty());
         if (!this.preview.isEmpty()) {
            node.setVisual(Visual.ofItem(this.preview.getItem()).withAnchor(ITEM_MIDDLE));
         }
      });
      this.badge(view);
      this.tooltip(view, meal);
      this.colour(view, meal, items);
      if (quiet) {
         this.brothKnown = false;
      }

      this.pieces(view, meal);
   }

   private void splashIn(StationView view, int index) {
      if (sinks(this.shown[index])) {
         float height = this.brothFloor + this.brothDepth * this.level + 9.0F;
         this.goesIn(view, index, view.cursorOn(height).orElse(new Vector3f(8.0F, height, 8.0F)));
      } else {
         view.node("broth").ifPresent(broth -> broth.ripple(8.0F, 8.0F, 0.5F));
         view.spawnParticles(StationsParticles.SPLASH, ITEM_NODES[index], 5, 0xFF000000 | this.brothColor);
         view.playSound(PotSounds.PLOP, ITEM_NODES[index], 0.5F, 0.92F + 0.03F * index);
         if (view.state().getControl("heated") > 0.5F) {
            view.playSound(FarmersDelightContent.SKILLET_ADD_FOOD, ITEM_NODES[index], 0.16F, 0.8F);
         }
      }
   }

   private static boolean sinks(ItemStack stack) {
      return PotLogic.sinks(stack);
   }

   private void goesIn(StationView view, int index, Vector3f from) {
      ItemStack stack = this.shown[index];
      view.node(ITEM_NODES[index]).ifPresent(node -> node.scaleTo(0.0F, 0.0F));
      NodeView hand = (NodeView)view.node("hand_" + index).orElse(null);
      NodeView broth = (NodeView)view.node("broth").orElse(null);
      if (hand == null) {
         this.sunk[index] = true;
      } else {
         DoubleSupplier surface = () -> this.brothFloor + this.brothDepth * this.level;
         Vector3f onto = new Vector3f(7.4F, 0.0F, 8.8F + 1.4F * (index % 3 - 1));
         if (KitchenLooks.isCracked(stack)) {
            Vector3f rim = new Vector3f(3.0F, this.rimTop, onto.z);
            Vector3f over = new Vector3f(6.0F, 0.0F, onto.z);
            NodeView inside = view.node("spill_" + index).orElse(hand);
            this.going[index] = new KitchenMotions.Crack(hand, inside, stack, from, rim, over, surface, broth, 2.4F, 2.6F, true, 0.0F)
               .onLanded(() -> view.playSound(PotSounds.PLOP, "broth", 0.35F, 1.25F));
         } else if (KitchenLooks.isPoured(stack)) {
            this.going[index] = new KitchenMotions.Pour(hand, "pour_" + index, stack, from, onto, surface, "broth", 2.9F, -1.0F, 0.0F)
               .onFlow(() -> this.recolour = true);
         } else {
            this.going[index] = new KitchenMotions.Shake(hand, stack, from, onto, surface, broth, 2.3200002F, -1.0F, 0.0F);
         }
      }
   }

   private void wentIn(StationView view, int index) {
      ItemStack stack = this.shown[index];
      if (!KitchenLooks.isCracked(stack) && !KitchenLooks.isPoured(stack)) {
         view.spawnInLiquid(StationsParticles.BUBBLE, "broth", 6, this.bubbleColor, RISE);
         view.playSound(PotSounds.PLOP, "broth", 0.25F, 1.35F);
      }
   }

   private void arrivals(StationView view, float dt) {
      for (int i = 0; i < this.slots; i++) {
         if (!Float.isNaN(this.arriveAge[i])) {
            float before = this.arriveAge[i];
            this.arriveAge[i] = this.arriveAge[i] + dt;
            if (before < 0.0F && this.arriveAge[i] >= 0.0F && sinks(this.shown[i])) {
               this.arriveAge[i] = Float.NaN;
               this.goesIn(view, i, new Vector3f(this.arriveX[i] + 8.0F, this.brothFloor + this.brothDepth * this.level + 9.0F, this.arriveZ[i] + 8.0F));
            } else {
               if (before < 0.0F && this.arriveAge[i] >= 0.0F) {
                  view.node(ITEM_NODES[i]).ifPresent(node -> node.setEnabled(true));
               }

               if (this.arriveAge[i] >= 0.4F) {
                  this.arriveAge[i] = Float.NaN;
                  this.splashIn(view, i);
               }
            }
         }
      }
   }

   private void badge(StationView view) {
      boolean shown = this.here && !this.preview.isEmpty();
      boolean running = shown && (view.state().getItem(CookingPotStation.MEAL_SLOT).isEmpty() || this.hasIngredients(view) || !Float.isNaN(this.gradeAge));
      view.node("badge").ifPresent(plate -> plate.setVisible(shown));
      boolean waiting = this.waitingFor != null && view.state().getItem(CookingPotStation.MEAL_SLOT).isEmpty();
      view.node("dial_track").ifPresent(track -> track.setVisible(running && !waiting));
      view.node("dial").ifPresent(dial -> dial.setVisible(running && !waiting));
   }

   private void badgeFrame(StationView view) {
      float appear = RecipeBook.appear(view);
      boolean nowHere = RecipeBook.isWorkedAt(view) && appear > 0.08F;
      if (nowHere != this.here) {
         this.here = nowHere;
         view.node("preview").ifPresent(node -> node.setVisible(this.here && !this.preview.isEmpty()));
         this.badge(view);
      }

      for (String part : BADGE_PARTS) {
         view.node(part).ifPresent(node -> node.scaleTo(appear, 0.0F));
      }
   }

   private void graded(StationView view) {
      this.gradeAge = view.isFocused() ? 0.0F : Float.NaN;
      this.book.statsChanged();
      this.badge(view);
   }

   private static int grade(StationView view) {
      return Clamp.clamp(view.state().data().getIntOr("grade", 0), 0, 3);
   }

   private static int bonus(StationView view) {
      return Math.max(0, view.state().data().getIntOr("bonus", 0));
   }

   private static int openStars(StationView view) {
      return Clamp.clamp(view.state().data().getIntOr("open_stars", 0), 1, 3);
   }

   private static float starLeft(int open, int star) {
      return -(open * 6 - 1) / 2.0F + star * 6;
   }

   private static int starTop(int open, int star) {
      return open == 3 && star == 1 ? -15 : -14;
   }

   private void showGrade(StationView view, float dt) {
      if (!Float.isNaN(this.gradeAge)) {
         float before = this.gradeAge;
         this.gradeAge += dt;
         NodeView plate = (NodeView)view.node("badge").orElse(null);

         for (int star = 0; star < grade(view) && plate != null; star++) {
            float at = 0.3F + star * 0.18F;
            if (before <= at && this.gradeAge > at) {
               float x = -(starLeft(openStars(view), star) + 2.5F) * 0.125F;
               float z = -(starTop(openStars(view), star) + 2.5F) * 0.125F;
               Vector3f middle = plate.sceneMatrix().transformPosition(new Vector3f(x, 0.0F, z));
               view.spawnParticles(StationsParticles.GLINT, middle, PUFF_UP, 0.4F, 3, -5728);
               if (bonus(view) > 0) {
                  view.playSound((SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.value(), "badge", 0.35F, GRADE_PITCH[star]);
               }
            }
         }

         if (this.gradeAge >= 2.8F) {
            this.gradeAge = Float.NaN;
            this.badge(view);
         }
      }
   }

   private void cookedThrough(StationView view, ItemStack[] items) {
      float surface = this.brothFloor + this.brothDepth * this.level - 7.75F;
      int melting = 0;

      for (int i = 0; i < this.slots; i++) {
         int index = i;
         if (!this.shown[i].isEmpty() && this.floats(i) && items[i].isEmpty()) {
            this.meltX[i] = this.itemX[i];
            this.meltY[i] = surface;
            this.meltZ[i] = this.itemZ[i];
            this.meltAge[i] = -(melting++) * 0.07F;
            view.node(MELT_NODES[i]).ifPresent(node -> {
               node.setVisual(Visual.ofItem(this.shown[index].getItem()).withAnchor(ITEM_MIDDLE));
               node.moveTo(this.meltX[index], this.meltY[index], this.meltZ[index], 0.0F);
               node.scaleTo(1.0F, 0.0F);
               node.setVisible(true);
            });
         }
      }

      if (melting > 0) {
         this.piecesWait = melting * 0.07F + 0.55F + 0.25F;
         view.spawnInLiquid(StationsParticles.BUBBLE, "broth", 10, this.bubbleColor, RISE);
         view.node("broth").ifPresent(broth -> broth.ripple(8.0F, 8.0F, 0.3F));
      }
   }

   private void melt(StationView view, float dt) {
      for (int i = 0; i < this.slots; i++) {
         if (!Float.isNaN(this.meltAge[i])) {
            this.meltAge[i] = this.meltAge[i] + dt;
            float age = this.meltAge[i];
            if (!(age < 0.0F)) {
               NodeView node = (NodeView)view.node(MELT_NODES[i]).orElse(null);
               if (node == null) {
                  this.meltAge[i] = Float.NaN;
               } else if (age >= 0.55F) {
                  this.meltAge[i] = Float.NaN;
                  node.setVisible(false);
                  this.burst(view, i);
               } else {
                  float left = 1.0F - (age - 0.16F) / 0.39000002F;
                  node.scaleTo(age < 0.16F ? Mth.lerp(age / 0.16F, 1.0F, 1.4F) : 1.4F * left * left, 0.0F);
                  node.moveTo(this.meltX[i], this.meltY[i] - age * 0.7F, this.meltZ[i], 0.0F);
               }
            }
         }
      }

      if (this.piecesWait > 0.0F) {
         this.piecesWait -= dt;
         if (this.piecesWait <= 0.0F) {
            this.pieces(view, view.state().getItem(CookingPotStation.MEAL_SLOT));
         }
      }
   }

   private void burst(StationView view, int slot) {
      Vector3f at = new Vector3f(8.0F + this.meltX[slot], 8.0F + this.meltY[slot], 8.0F + this.meltZ[slot]);
      view.spawnParticles(StationsParticles.STEAM, at, PUFF_UP, 0.5F, 4, 0);
      view.spawnParticles(StationsParticles.GLINT, at, PUFF_UP, 0.9F, 3, -5728);
      view.node("broth").ifPresent(broth -> broth.ripple(at.x, at.z, 0.35F));
      view.playSound(PotSounds.BURST, "broth", 0.55F, 0.95F + 0.05F * slot);
   }

   private void pieces(StationView view, ItemStack meal) {
      if (!(this.piecesWait > 0.0F)) {
         int count = meal.isEmpty() ? 0 : Math.min(32, 14 + 5 * meal.getCount());
         if (this.preview.getItem() != this.forMeal) {
            this.forMeal = this.preview.isEmpty() ? null : this.preview.getItem();
            this.mealPieces = this.preview.isEmpty() ? List.of() : CookedPieces.of(view.level(), this.preview, FoodColors.broth(view.level(), this.preview));
         }

         int shownCount = count;
         view.node("broth").ifPresent(broth -> broth.setFloating(this.mealPieces, shownCount));
         this.blubs = Math.min(9, this.blubs + Math.max(0, count - this.piecesShown));
         this.piecesShown = count;
      }
   }

   private boolean hasIngredients(StationView view) {
      return Arrays.stream(view.state().getItems("ingredients")).anyMatch(stack -> !stack.isEmpty());
   }

   private void colour(StationView view, ItemStack meal, ItemStack[] items) {
      int water = this.liquid != 0
         ? -536870912 | this.liquid
         : -1610612736 | BiomeColors.getAverageWaterColor((ClientLevel)view.level(), view.pos()) & 16777215;
      if (meal.isEmpty()) {
         for (int i = 0; i < items.length; i++) {
            ItemStack item = items[i];
            boolean waiting = i < 6
               && !this.sunk[i]
               && (this.going[i] instanceof KitchenMotions.Pour pour && !pour.hasFlowed() || sinks(item) && this.arriveAge[i] < 0.0F);
            if (KitchenLooks.isPoured(item) && !waiting) {
               water = blend(water, -268435456 | KitchenLooks.liquidColor(item) & 16777215, 0.6F);
            }
         }
      }

      List<ItemStack> food = new ArrayList<>();
      if (!meal.isEmpty()) {
         food.add(meal);
      } else {
         food.addAll(List.of(items));
         food.add(view.state().getItem(CookingPotStation.SERVED_SLOT));
      }

      food.removeIf(ItemStack::isEmpty);
      int colour = water;
      float uneven = 0.0F;
      if (!food.isEmpty()) {
         float cooked = meal.isEmpty() ? 0.3F + 0.7F * view.state().getControl("progress") : 1.0F;
         int soup = this.preview.isEmpty() ? FoodColors.mix(food) : FoodColors.broth(view.level(), this.preview);
         colour = blend(water, -268435456 | soup, this.liquid != 0 ? cooked * 0.35F : cooked);
         uneven = cooked;
      }

      float mottle = uneven;
      view.node("broth").ifPresent(broth -> {
         broth.setMottle(mottle);
         broth.setWakeLook(Mth.lerp(mottle, 1.2F, 9.0F), Mth.lerp(mottle, 0.25F, 1.0F));
      });
      this.brothTarget = colour;
   }

   private void showColour(StationView view, float dt) {
      if (this.recolour) {
         this.recolour = false;
         StationState state = view.state();
         this.colour(view, state.getItem(CookingPotStation.MEAL_SLOT), state.getItems("ingredients"));
      }

      int was = this.brothShown;
      this.brothShown = this.brothKnown ? blend(this.brothShown, this.brothTarget, Math.min(1.0F, dt * 4.0F)) : this.brothTarget;
      if (!this.brothKnown || was != this.brothShown) {
         this.brothKnown = true;
         int shownColor = this.brothShown;
         this.brothColor = shownColor & 16777215;
         this.bubbleColor = -536870912 | blend(shownColor, -1, 0.6F) & 16777215;
         view.node("broth").ifPresent(broth -> broth.setLiquidColor(shownColor));
      }
   }

   private static int blend(int from, int to, float amount) {
      int result = 0;

      for (int shift = 0; shift < 32; shift += 8) {
         result |= Math.round(Mth.lerp(amount, from >>> shift & 0xFF, to >>> shift & 0xFF)) << shift;
      }

      return result;
   }

   private void tooltip(StationView view, ItemStack meal) {
      view.node("preview").ifPresent(node -> {
         if (!this.preview.isEmpty()) {
            StationState state = view.state();
            if (!meal.isEmpty()) {
               node.setTooltip(Component.translatable("handson_delight.pot.ready", new Object[]{meal.getCount(), meal.getHoverName()}));
            } else if (!(state.getControl("heated") < 0.5F) && !(state.getControl("stirring") < 0.5F)) {
               int seconds = Mth.ceil(state.data().getIntOr("cook_left", 0) / 20.0F);
               node.setTooltip(Component.translatable("handson_delight.pot.cooking", new Object[]{this.preview.getHoverName(), seconds}));
            } else {
               node.setTooltip(this.preview.getHoverName());
            }
         }
      });
   }

   private ItemStack cooked(StationView view, ItemStack[] items) {
      ScrollPot scrolls = ScrollPot.of(view.level().getBlockEntity(view.pos()));
      Identifier under = scrolls == null ? null : scrolls.cookinganims$school();
      boolean same = Objects.equals(under, this.cookedUnder);
      this.cookedUnder = under;
      KitchenPot kitchen = KitchenPot.of(view.level().getBlockEntity(view.pos()));
      String base = kitchen == null ? "" : kitchen.cookinganims$baseKey();
      same &= base.equals(this.cookedBase);
      this.cookedBase = base;

      for (int i = 0; i < this.slots && same; i++) {
         same = this.cookedFor[i] != null && ItemStack.matches(this.cookedFor[i], items[i]);
      }

      if (!same) {
         for (int i = 0; i < this.slots; i++) {
            this.cookedFor[i] = items[i].copy();
         }

         KitchenPot pot = KitchenPot.of(view.level().getBlockEntity(view.pos()));
         this.cookedMade = KitchenPot.findRecipe(view.level().getBlockEntity(view.pos()), view.level(), Arrays.asList(items))
            .map(
               found -> pot != null
                  ? pot.cookinganims$cooked((CookingPotRecipe)found.value())
                  : Platform.INSTANCE.cooked(view.level(), (CookingPotRecipe)found.value(), Arrays.asList(items))
            )
            .orElse(ItemStack.EMPTY);
         this.waitingFor = null;
         Optional<CookingPotRecipe> waiting = scrolls == null
            ? Optional.empty()
            : scrolls.cookinganims$waiting(view.level(), Arrays.asList(items)).map(RecipeHolder::value);
         if (waiting.isPresent()) {
            this.waitingFor = scrolls.cookinganims$schoolFor(waiting.get());
            this.cookedMade = RecipeParts.result((Recipe<?>)waiting.get());
         }
      }

      return this.cookedMade;
   }

   private static String[] nodes(String prefix) {
      String[] names = new String[6];

      for (int i = 0; i < 6; i++) {
         names[i] = prefix + i;
      }

      return names;
   }

   private static final float POT_LIFT = 6.0F;

   public void frame(StationView view, float dt) {
      this.time += dt;
      StationState state = view.state();
      float progress = state.getControl("progress");
      this.shownProgress = Mth.lerp(Math.min(1.0F, dt * 6.0F), this.shownProgress, progress);
      this.shownStars = Mth.lerp(Math.min(1.0F, dt * 6.0F), this.shownStars, state.getControl("stars"));
      boolean heated = state.getControl("heated") > 0.5F;
      boolean stirred = state.getControl("stirring") > 0.5F;
      boolean meal = !state.getItem(CookingPotStation.MEAL_SLOT).isEmpty();
      boolean cooking = heated && stirred && !this.preview.isEmpty() && !meal;
      boolean soup = !this.preview.isEmpty() || meal;
      this.turnToBlock(view);
      this.level = Mth.lerp(Math.min(1.0F, dt * 3.0F), this.level, state.getTank("broth").amount() / 100.0F);
      float boil = this.scroll == null ? 1.0F : this.scroll.boil();
      if (this.scroll != null) {
         this.scroll.frame(view, dt, heated, cooking, this.brothFloor + this.brothDepth * this.level);
         this.scroll.badge(view, this.here && !this.preview.isEmpty(), meal ? null : this.waitingFor);
      }

      this.moveSpoon(view, dt, stirred);
      this.arrivals(view, dt);
      this.drift(view, dt);
      this.melt(view, dt);
      this.book.frame(view, dt);
      this.badgeFrame(view);
      if (this.dip != null && !this.dip.frame(view, dt)) {
         this.dip = null;
         this.offeredItem = null;
         this.scoopedAt = this.time;
      }

      this.offerBowl(view);
      this.offerTakeBack(view);
      this.showColour(view, dt);
      boolean offering = view.node("mouth").<Boolean>map(NodeView::isHovered).orElse(false) || this.bowlOverSoup(view) || !this.offered.isEmpty();
      view.node("pot").ifPresent(pot -> pot.setOutlined(offering));
      view.node("broth").ifPresent(broth -> {
         broth.setAgitation((!heated ? 0.0F : (cooking ? 0.12F : 0.03F)) * boil);
         broth.setEdgeBoil(Math.min(1.0F, (!heated ? 0.0F : (cooking ? 0.9F : (soup ? 0.55F : 0.3F))) * boil));
      });
      this.bubbles += dt * boil * (!heated ? 0.0F : (cooking ? 7.0F : (soup ? 2.2F : 0.8F)));
      if (this.bubbles >= 1.0F) {
         view.spawnInLiquid(StationsParticles.BUBBLE, "broth", (int)this.bubbles, this.bubbleColor, RISE);
         this.bubbles = this.bubbles - (int)this.bubbles;
      }

      this.steam += dt * (!heated ? 0.0F : (cooking ? 6.5F : (soup ? 3.2F : 1.6F)));
      if (this.steam >= 1.0F) {
         view.spawnOnLiquid(StationsParticles.STEAM, "broth", (int)this.steam, 1828716543, STEAM_RISE);
         this.steam = this.steam - (int)this.steam;
      }

      this.edgeBubbles += dt * boil * (!heated ? 0.0F : (cooking ? 16.0F : (soup ? 8.0F : 4.0F)));
      if (this.edgeBubbles >= 1.0F) {
         view.spawnAtLiquidEdge(StationsParticles.BUBBLE_POP, "broth", (int)this.edgeBubbles, this.bubbleColor, 0.5F);
         this.edgeBubbles = this.edgeBubbles - (int)this.edgeBubbles;
      }

      this.sounds(view, dt, heated, cooking, soup || this.hasFood());
      this.showGrade(view, dt);
      this.drawDial(view);
   }

   private boolean hasFood() {
      for (ItemStack stack : this.shown) {
         if (!stack.isEmpty()) {
            return true;
         }
      }

      return false;
   }

   private void sounds(StationView view, float dt, boolean heated, boolean cooking, boolean soup) {
      view.loopSound("body", PotSounds.BODY, heated && soup ? (cooking ? 0.7F : 0.3F) : 0.0F, 1.0F);
      view.loopSound("stir", PotSounds.STIR, this.swirl * 0.7F, 0.9F + 0.15F * this.swirl);
      this.boilClock -= dt;
      if (heated && soup && this.boilClock <= 0.0F) {
         this.boilClock = cooking ? 1.7F : 2.6F;
         view.playSound(FarmersDelightContent.BOIL_SOUP, "broth", 1.0F, 0.95F + 0.1F * view.level().getRandom().nextFloat());
      }

      this.sizzleClock -= dt;
      if (cooking && this.sizzleClock <= 0.0F) {
         this.sizzleClock = 3.0F;
         view.playSound(FarmersDelightContent.SKILLET_SIZZLE, "broth", 0.22F, 0.9F);
      }

      this.blubClock -= dt;
      if (this.blubs > 0 && this.blubClock <= 0.0F) {
         this.blubs--;
         this.blubClock = 0.11F;
         view.playSound(PotSounds.BLUB, "broth", 0.32F, 0.9F + 0.04F * this.blubs);
      }
   }

   private void turnToBlock(StationView view) {
      BlockState state = view.level().getBlockState(view.pos());
      if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
         Direction block = (Direction)state.getValue(BlockStateProperties.HORIZONTAL_FACING);
         float facing = view.facing().toYRot();
         float turn = facing - block.toYRot();
         if (turn != this.shownTurn) {
            this.shownTurn = turn;
            view.node("pot").ifPresent(node -> node.rotateTo(0.0F, turn, 0.0F, 0.0F));
         }

         if (facing != this.shownFacing) {
            if (!Float.isNaN(this.shownFacing)) {
               this.turned = this.turned - (facing - this.shownFacing) * (float) (Math.PI / 180.0);
            }

            this.shownFacing = facing;
         }
      }
   }

   private void moveSpoon(StationView view, float dt, boolean stirred) {
      NodeView spoon = (NodeView)view.node("ladle").orElse(null);
      NodeView pot = (NodeView)view.node("pot").orElse(null);
      if (spoon != null && pot != null) {
         float wantX = 0.0F;
         float wantZ = 0.0F;
         boolean hand = this.stroking && view.isFocused();
         if (hand) {
            Optional<Vector3f> cursor = view.cursorOn(this.brothFloor + this.brothDepth * this.level);
            if (cursor.isPresent()) {
               Vector3f inPot = this.potInverse.set(pot.sceneMatrix()).invert().transformPosition(cursor.get());
               float distance = (float)Math.hypot(inPot.x, inPot.z);
               float shorter = distance > 2.3F ? 2.3F / distance : 1.0F;
               wantX = inPot.x * shorter;
               wantZ = inPot.z * shorter;
            }

            this.handLeft = 2.5F;
         } else if (stirred && this.handLeft > 0.0F) {
            wantX = this.tipX;
            wantZ = this.tipZ;
         } else if (stirred) {
            wantX = view.state().getControl("spoon_x") * 2.3F;
            wantZ = view.state().getControl("spoon_z") * 2.3F;
         }

         this.handLeft -= dt;
         boolean goingHome = !hand && !stirred;
         this.homing = goingHome ? Math.min(1.0F, this.homing + dt / 0.6F) : 0.0F;
         this.grip = Mth.lerp(Math.min(1.0F, dt * (goingHome ? 2.0F * this.homing : 7.0F)), this.grip, goingHome ? 0.0F : 1.0F);
         float follow = 1.0F - (float)Math.exp(-dt * (hand ? 18.0F : (goingHome ? 1.8F * this.homing : 9.0F)));
         float stepX = (wantX - this.tipX) * follow;
         float stepZ = (wantZ - this.tipZ) * follow;
         float across = this.tipX * stepZ - this.tipZ * stepX;
         this.tipX += stepX;
         this.tipZ += stepZ;
         float moved = (float)Math.hypot(stepX, stepZ);
         boolean inSoup = this.grip > 0.5F;
         if (inSoup && dt > 0.0F) {
            if (moved > 0.02F && Math.abs(across) > 0.001F) {
               this.swirlSign = Mth.lerp(Math.min(1.0F, dt * 1.5F), this.swirlSign, Math.signum(across));
            }

            float wanted = Math.min(1.0F, moved / dt / 7.0F);
            if (wanted > this.swirl) {
               this.swirl = Mth.lerp(Math.min(1.0F, dt * 2.5F), this.swirl, wanted);
            }

            this.stirEffects(view, pot, moved, dt, hand);
         }

         this.swirl = this.swirl * (float)Math.pow(0.5, dt / 0.9F);
         this.pose(spoon, pot);
      }
   }

   private void stirEffects(StationView view, NodeView pot, float moved, float dt, boolean hand) {
      if (moved > 0.005F) {
         view.node("broth").ifPresent(broth -> broth.leaveWake(this.spoonX + 8.0F, this.spoonZ + 8.0F));
      }

      this.rippleClock -= dt;
      if (moved > 0.01F && this.rippleClock <= 0.0F) {
         this.rippleClock = 0.09F;
         Vector3f at = pot.sceneMatrix().transformPosition(new Vector3f(this.tipX, 0.0F, this.tipZ));
         view.node("broth").ifPresent(broth -> broth.ripple(at.x, at.z, 0.17F));
      }

      if (hand && moved > 0.01F) {
         view.feelHand(HandFeel.THICK, 0.5F);
      }

      if (hand) {
         this.sendClock -= dt;
         this.sendTravel += moved;
         if (this.sendClock <= 0.0F && this.sendTravel >= 0.2F) {
            this.sendClock = 0.12F;
            this.sendTravel = 0.0F;
            CompoundTag where = new CompoundTag();
            where.putFloat("x", this.tipX / 2.3F);
            where.putFloat("z", this.tipZ / 2.3F);
            where.putFloat("at", this.time * 20.0F);
            view.sendAction("stir", where);
         }
      }
   }

   private void pose(NodeView spoon, NodeView pot) {
      float rest = (float)Math.tan(this.restLean * (float) (Math.PI / 180.0));
      float held = (float)Math.tan(0.12217305F) / 2.3F;
      float leanX = Mth.lerp(this.grip, rest, this.tipX * held);
      float leanZ = Mth.lerp(this.grip, 0.0F, this.tipZ * held);
      Quaternionf turn = this.lean.rotationTo(this.restAxis.set(rest, 1.0F, 0.0F).normalize(), this.leanAxis.set(leanX, 1.0F, leanZ).normalize());
      Vector3f angles = turn.getEulerAnglesYXZ(this.poseAngles).mul(180.0F / (float)Math.PI);
      Vector3f end = turn.transform(this.spoonTip.set(0.0F, this.spoonEnd, 0.0F));
      spoon.moveTo(this.tipX - end.x, this.spoonEnd - end.y, this.tipZ - end.z, 0.0F);
      spoon.rotateTo(angles.x, angles.y, angles.z, 0.0F);
      float height = this.brothFloor + this.brothDepth * this.level - this.spoonEnd;
      Vector3f through = pot.sceneMatrix().transformPosition(this.spoonThrough.set(this.tipX + leanX * height, 0.0F, this.tipZ + leanZ * height));
      this.spoonX = through.x - 8.0F;
      this.spoonZ = through.z - 8.0F;
   }

   private void drift(StationView view, float dt) {
      float current = (0.05F + this.swirl * 1.5F) * this.swirlSign;
      this.turned += dt * current;
      view.node("broth").ifPresent(broth -> broth.setCurrent(current));
      int present = 0;

      for (int i = 0; i < this.slots; i++) {
         present += this.floats(i) ? 1 : 0;
      }

      float surface = this.brothFloor + this.brothDepth * this.level - 7.75F;
      if (this.grip < 0.05F && this.spoonX * this.spoonX + this.spoonZ * this.spoonZ > 0.01F) {
         float wanted = (float)Mth.atan2(this.spoonZ, this.spoonX) + (float) Math.PI / Math.max(present, 1);
         this.circleStart = Float.isNaN(this.circleStart)
            ? wanted
            : this.circleStart
               + Mth.wrapDegrees((wanted - this.circleStart) * (180.0F / (float)Math.PI)) * (float) (Math.PI / 180.0) * Math.min(1.0F, dt * 2.5F);
      }

      float start = Float.isNaN(this.circleStart) ? 0.0F : this.circleStart;
      int rank = 0;

      for (int i = 0; i < this.slots; i++) {
         if (this.floats(i)) {
            this.places[i] = Mth.lerp(Math.min(1.0F, dt * 2.5F), this.places[i], rank++ * (float) (Math.PI * 2) / Math.max(present, 1));
            float angle = this.turned + start + this.places[i];
            this.place(i, Mth.cos(angle) * 2.2F, Mth.sin(angle) * 2.2F, dt);
         }
      }

      this.shoulder();
      this.itemWakes(view, dt);

      for (int i = 0; i < this.slots; i++) {
         int index = i;
         if (this.going[i] != null) {
            if (!this.going[i].frame(view, dt)) {
               this.going[i] = null;
               this.sunk[i] = true;
               this.wentIn(view, i);
               if (this.again[i]) {
                  this.again[i] = false;
                  this.splashIn(view, i);
               }
            }
         } else if (!this.sunk[i]) {
            view.node(ITEM_NODES[i])
               .ifPresent(
                  node -> {
                     float angle = this.turned + start + this.places[index];
                     float bob = Mth.sin(this.time * 0.9F + index * 1.3F) * 0.07F;
                     float roll = this.tumble(view, index, dt);
                     float hop = Mth.sin(roll * (float) Math.PI) * 0.7F;
                     float over = roll * roll * (3.0F - 2.0F * roll) * 360.0F;
                     float x = this.itemX[index];
                     float y = surface + bob + hop;
                     float z = this.itemZ[index];
                     float flight = this.arriveAge[index];
                     if (flight >= 0.0F) {
                        float t = Math.min(1.0F, flight / 0.4F);
                        float eased = t * t * (3.0F - 2.0F * t);
                        x = Mth.lerp(eased, this.arriveX[index], x);
                        z = Mth.lerp(eased, this.arriveZ[index], z);
                        y = Mth.lerp(t, y + 9.0F, y) + 4.0F * Mth.sin(t * (float) Math.PI);
                        over += (1.0F - eased) * 180.0F;
                     }

                     node.moveTo(x, y, z, 0.0F);
                     node.rotateTo(
                        Mth.sin(this.time * 0.5F + index) * 3.0F + over, -angle * (180.0F / (float)Math.PI), Mth.cos(this.time * 0.4F + index) * 3.0F, 0.0F
                     );
                  }
               );
         }
      }

      if (this.obstacles[present] == null) {
         this.obstacles[present] = new float[3 + present * 3];
      }

      float[] standing = this.obstacles[present];
      standing[0] = this.spoonX + 8.0F;
      standing[1] = this.spoonZ + 8.0F;
      standing[2] = 1.05F;
      int at = 3;

      for (int i = 0; i < this.slots; i++) {
         if (this.floats(i)) {
            standing[at++] = this.itemX[i] + 8.0F;
            standing[at++] = this.itemZ[i] + 8.0F;
            standing[at++] = 1.15F;
         }
      }

      view.node("broth").ifPresent(broth -> broth.setFloatingObstacles(standing));
      view.node("served").ifPresent(node -> node.moveTo(0.0F, surface, 0.0F, 0.0F));
   }

   private void itemWakes(StationView view, float dt) {
      view.node("broth").ifPresent(broth -> {
         for (int i = 0; i < this.slots; i++) {
            if (this.floats(i) && Float.isNaN(this.arriveAge[i])) {
               if (this.itemFloating[i] && dt > 0.0F) {
                  float speed = (float)Math.hypot(this.itemX[i] - this.lastItemX[i], this.itemZ[i] - this.lastItemZ[i]) / dt;
                  float strength = 0.7F * Math.min(1.0F, (speed - 0.4F) / 1.6F);
                  if (strength > 0.0F) {
                     broth.leaveWake(this.itemX[i] + 8.0F, this.itemZ[i] + 8.0F, 1.4F, strength);
                  }
               }

               this.lastItemX[i] = this.itemX[i];
               this.lastItemZ[i] = this.itemZ[i];
               this.itemFloating[i] = true;
            } else {
               this.itemFloating[i] = false;
            }
         }
      });
   }

   private boolean floats(int i) {
      return !this.shown[i].isEmpty() && !this.sunk[i] && this.going[i] == null && (!sinks(this.shown[i]) || !(this.arriveAge[i] < 0.0F));
   }

   private void shoulder() {
      for (int pass = 0; pass < 2; pass++) {
         for (int i = 0; i < this.slots; i++) {
            for (int j = i + 1; j < this.slots; j++) {
               if (this.floats(i) && this.floats(j)) {
                  float dx = this.itemX[j] - this.itemX[i];
                  float dz = this.itemZ[j] - this.itemZ[i];
                  float apart = (float)Math.hypot(dx, dz);
                  if (apart < 2.3F) {
                     float nx = apart > 0.001F ? dx / apart : Mth.cos(i + j);
                     float nz = apart > 0.001F ? dz / apart : Mth.sin(i + j);
                     float move = (2.3F - apart) / 2.0F;
                     this.shift(i, -nx * move, -nz * move);
                     this.shift(j, nx * move, nz * move);
                  }
               }
            }
         }
      }
   }

   private void shift(int index, float x, float z) {
      float nx = Clamp.clamp(this.itemX[index] + x, -2.9F, 2.9F);
      float nz = Clamp.clamp(this.itemZ[index] + z, -2.9F, 2.9F);
      this.pushX[index] = this.pushX[index] + (nx - this.itemX[index]);
      this.pushZ[index] = this.pushZ[index] + (nz - this.itemZ[index]);
      this.itemX[index] = nx;
      this.itemZ[index] = nz;
   }

   private float tumble(StationView view, int index, float dt) {
      if (this.tumbling[index] > 0.0F) {
         this.tumbling[index] = this.tumbling[index] + dt / 0.7F;
         if (this.tumbling[index] >= 1.0F) {
            this.tumbling[index] = 0.0F;
         }
      } else if (this.swirl > 0.3F && view.level().getRandom().nextFloat() < dt * 0.35F * this.swirl) {
         this.tumbling[index] = 0.001F;
      }

      return this.tumbling[index];
   }

   private void place(int index, float x, float z, float dt) {
      float settle = (float)Math.pow(0.5, dt / 0.35F);
      this.pushX[index] = this.pushX[index] * settle;
      this.pushZ[index] = this.pushZ[index] * settle;
      float px = x + this.pushX[index];
      float pz = z + this.pushZ[index];

      for (int pass = 0; pass < 2; pass++) {
         float dx = px - this.spoonX;
         float dz = pz - this.spoonZ;
         float away = (float)Math.hypot(dx, dz);
         if (away < 2.1F) {
            float out = 2.1F / Math.max(away, 0.01F);
            px = this.spoonX + dx * out;
            pz = this.spoonZ + dz * out;
         }

         px = Clamp.clamp(px, -2.9F, 2.9F);
         pz = Clamp.clamp(pz, -2.9F, 2.9F);
      }

      this.pushX[index] = px - x;
      this.pushZ[index] = pz - z;
      this.itemX[index] = px;
      this.itemZ[index] = pz;
   }

   private void drawDial(StationView view) {
      boolean holding = !Float.isNaN(this.gradeAge);
      boolean cold = view.state().getControl("heated") < 0.5F;
      int bar = holding ? 14 : (cold ? 0 : Math.round(this.shownProgress * 14.0F));
      int lit = holding ? Clamp.clamp(Mth.floor((this.gradeAge - 0.3F) / 0.18F) + 1, 0, grade(view)) : 0;
      int open = openStars(view);
      int rows = Math.min(open * STAR.length, holding ? lit * STAR.length : Math.round(this.shownStars * STAR.length));
      int added = holding && lit == grade(view) && this.gradeAge > 0.3F + grade(view) * 0.18F ? Math.min(bonus(view), 99) : 0;
      int key = ((added * 4 + open) * 100 + bar) * 100 + rows;
      if (key != this.drawnDial) {
         int track = open * 2 + (cold ? 1 : 0);
         if (track != this.drawnTrack) {
            this.drawnTrack = track;
            MeshShape shape = cold ? flame(open) : dial(open, 14, open * STAR.length, 0);
            view.node("dial_track").ifPresent(node -> node.setShape(shape, BADGE_TEXTURE, true));
         }

         this.drawnDial = key;
         view.node("dial").ifPresent(dial -> dial.setShape(bar == 0 && rows == 0 ? null : dial(open, bar, rows, added), BADGE_TEXTURE, true));
      }
   }

   private static MeshShape flame(int open) {
      Builder shape = MeshShape.builder();

      for (int star = 0; star < open; star++) {
         glyph(shape, STAR, starLeft(open, star), starTop(open, star));
      }

      glyph(shape, FLAME, -2.0F, 8.0F);
      return shape.build();
   }

   private static void glyph(Builder shape, String[] rows, float left, float top) {
      for (int row = 0; row < rows.length; row++) {
         for (int column = 0; column < rows[row].length(); column++) {
            if (rows[row].charAt(column) == '#') {
               pixels(shape, left + column, top + row, 1.0F, 1.0F);
            }
         }
      }
   }

   private static void count(Builder shape, int added) {
      String digits = "+" + added;
      int x = 9 - digits.length() * 4 + 1;

      for (char c : digits.toCharArray()) {
         String[] glyph = c == '+' ? PLUS : DIGITS[c - '0'];

         for (int row = 0; row < glyph.length; row++) {
            for (int column = 0; column < 3; column++) {
               if (glyph[row].charAt(column) == '#') {
                  pixels(shape, x + column, 4 + row, 1.0F, 1.0F);
               }
            }
         }

         x += 4;
      }
   }

   private static MeshShape dial(int open, int bar, int rows, int added) {
      Builder shape = MeshShape.builder();
      if (added > 0) {
         count(shape, added);
      }

      if (bar > 0) {
         pixels(shape, -7.0F, 10.0F, bar, 1.0F);
      }

      for (int star = 0; star < open; star++) {
         int lit = Clamp.clamp(rows - star * STAR.length, 0, STAR.length);

         for (int row = STAR.length - lit; row < STAR.length; row++) {
            for (int column = 0; column < 5; column++) {
               if (STAR[row].charAt(column) == '#') {
                  pixels(shape, starLeft(open, star) + column, starTop(open, star) + row, 1.0F, 1.0F);
               }
            }
         }
      }

      return shape.build();
   }

   static void pixels(Builder shape, float x, float z, float width, float height) {
      float left = -(x + width) * 0.125F;
      float right = -x * 0.125F;
      float top = -z * 0.125F;
      float bottom = -(z + height) * 0.125F;
      shape.corner(left, 0.0F, top, 0.0F, 1.0F, 0.0F, 1.0F, 0.0F)
         .corner(right, 0.0F, top, 1.0F, 1.0F, 0.0F, 1.0F, 0.0F)
         .corner(right, 0.0F, bottom, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F)
         .corner(left, 0.0F, bottom, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F);
   }

   public record Shape(int slots, float floor, float depth, float spoonEnd, float rim, float lean, boolean scroll, int liquid) {
      public static final PotBehavior.Shape COOKING_POT = new PotBehavior.Shape(6, 2.0F, 6.5F, 3.0F, 10.0F, 22.5F, false, 0);
      public static final PotBehavior.Shape COPPER_POT = new PotBehavior.Shape(4, 1.0F, 5.5F, 2.0F, 10.0F, 22.5F, false, 0);
      public static final PotBehavior.Shape MONSTER_POT = new PotBehavior.Shape(6, 2.0F, 6.5F, 3.0F, 10.0F, 22.5F, false, 4695119);
      public static final PotBehavior.Shape ALCHEMIST_POT = new PotBehavior.Shape(6, 2.0F, 5.5F, 3.0F, 9.0F, -22.5F, true, 0);
   }
}
