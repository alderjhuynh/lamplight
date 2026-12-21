package com.aura.lamplight.ambrosia.cookinganims.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.aura.lamplight.ambrosia.stations.api.client.StationsClient;
import com.aura.lamplight.ambrosia.stations.api.client.NodePainter;
import com.aura.lamplight.ambrosia.stations.api.client.NodeView;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.api.client.StationView;
import com.aura.lamplight.ambrosia.stations.api.scene.Transform;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneDraw;
import com.aura.lamplight.ambrosia.cookinganims.BookMath;
import com.aura.lamplight.ambrosia.cookinganims.Clamp;
import com.aura.lamplight.ambrosia.cookinganims.Cookable;
import com.aura.lamplight.ambrosia.cookinganims.CookingAnimsConfig;
import com.aura.lamplight.ambrosia.cookinganims.CookingAnims;
import com.aura.lamplight.ambrosia.cookinganims.RecipeParts;
import com.aura.lamplight.ambrosia.cookinganims.station.PotLogic;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket.Action;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.util.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

final class RecipeBook implements NodePainter {
   private static final Identifier PAPER = CookingAnims.id("textures/entity/recipe_book_paper.png");
   private static final Identifier WHITE = CookingAnims.id("block/white");
   private static final Quaternionf LYING = new Matrix3f(0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F).getNormalizedRotation(new Quaternionf());
   private static final float SIZE = 0.72F;
   private static final float PAGE_WIDTH = 4.32F;
   private static final float PAGE_HEIGHT = 5.76F;
   private static final int UNITS_WIDE = 72;
   private static final int UNITS_HIGH = 96;
   private static final float UNIT = 0.060000002F;
   private static final float OPEN = 1.17F;
   private static final float PAGE_GAP = 0.09F;
   private static final float SHEET_LIFT = 0.13F;
   private static final float OPEN_TIME = 0.31F;
   private static final float OPEN_FROM = 0.98F;
   private static final float APPEAR_FROM = 0.25F;
   static final float SPECK = 0.08F;
   private static final float FLIP_TIME = 0.4F;
   private static final float FLIP_QUICK = 0.16F;
   private static final float QUICK_GAP = 0.5F;
   private static final long TURN_SOUND_GAP = 80L;
   private static final float FLIP_LIVE = 0.6F;
   private static final float WELL_LIFT = 0.3F;
   private static final float ITEM_LIFT = 1.2F;
   private static final float ITEM_DEPTH = 8.0F;
   private static final float BLOCK_DEPTH = 0.5F;
   private static final float COVER_LIFT = 1.9F;
   private static final int COLUMNS = 3;
   private static final int ROWS = 4;
   private static final int PITCH = 18;
   private static final int WELL_SIZE = 17;
   private static final int PER_PAGE = 12;
   private static final int GRID_X = 7;
   private static final int GRID_Y = 5;
   private static final int ARROW_Y = 81;
   private static final int ARROW_WIDTH = 12;
   private static final int ARROW_HEIGHT = 11;
   private static final int ARROW_HEAD = 5;
   private static final int ARROW_SHAFT = 1;
   private static final float FOOT_TOP = 78.0F;
   private static final float NUMBER_ROOM = 27.0F;
   private static final float LIST_WIDE = 53.0F;
   private static final float FOOT_MIDDLE = 33.5F;
   private static final int INK = -11914216;
   private static final int WELL = 509230104;
   private static final int WELL_READY = 1893771324;
   private static final int WELL_PICKED = -7710165;
   private static final int FADED = -4806765;
   private static final int RULE = 1079655448;
   private static final int STAR_OPEN = -3110370;
   private static final int STAR_EARNING = -1865381346;
   private static final int STAR_SHUT = 811219992;
   private static final float PAPER_SIZE = 128.0F;
   private static final int PAPER_TONE = 16182997;
   private static final int SPRITE_TONE = 13620694;
   private static final float PAPER_U1 = 0.5625F;
   private static final float PAPER_V1 = 0.75F;
   private static final float RIBBON_U = 80.0F;
   private static final float RIBBON_LIT_U = 88.0F;
   private static final float TAB_PAPER_U = 8.0F;
   private static final float TAB_PAPER_V = 8.0F;
   private static final float REFRESH_TIME = 1.0F;
   private static final float CLOSED_SIZE = 0.62F;
   private static final float CLOSED_TURN = (float) (Math.PI / 2);
   private static final float CLOSED_SHIFT = 0.1875F;
   private static final float TABS_X = 7.0F;
   private static final float TAB_WIDE = 16.0F;
   private static final float TAB_PITCH = 18.0F;
   private static final float TAB_HIGH = 14.0F;
   private static final float TAB_DROP = 3.0F;
   private static final float TAB_ICON = 11.0F;
   private static final int TAB_EDGE = -1873134568;
   private static final float TAB_MARGIN = 2.0F;
   private static final float TAB_PITCH_TIGHT = 14.0F;
   private static final int TABS_IN_VIEW = 4;
   private static final int TABS_SCROLLING = 3;
   private static final float TAB_PITCH_SCROLLING = 16.0F;
   private static final int TABS_AT_EASE = 3;
   private static final float ARROW_TAB_WIDE = 9.0F;
   private static final int ARROW_TAB_HEAD = 4;
   private static final int ARROW_TAB_HIGH = 7;
   private static final float NUDGE_TIME = 1.5F;
   private static final float NUDGE_EVERY = 0.5F;
   private static final float NUDGE_FAR = 1.5F;
   private static final float FILTER_X = 6.0F;
   private static final float SEARCH_X = 24.0F;
   private static final float SLIP_HIGH = 11.0F;
   private static final float SLIP_TEXT_X = 11.0F;
   private static final int QUERY_MOST = 50;
   private static final float CARET_BLINK = 0.5F;
   private static final float NOD_TIME = 0.8F;
   private static final float NOD_HEIGHT = 2.0F;
   private static final int RECENT_MOST = 24;
   static final String RECENT = "#recent";
   private static final int RIBBON_X = 62;
   private static final int RIBBON_WIDTH = 6;
   private static final int RIBBON_HEIGHT = 13;
   private static final float RIBBON_REACH = 2.0F;
   private static final int FOLD = 677002264;
   private static final int FOLD_WIDTH = 5;
   private static final float RIGHT_MIDDLE = 38.5F;
   private static final float FOOT_SIZE = 12.0F;
   private static final float FOOT_PITCH = 15.0F;
   private static final float DISH_SIZE = 20.0F;
   private static final float DISH_Y = 3.0F;
   private static final int LIT = 12;
   private static final float HANDOFF_WAIT = 1.0F;
   private static final float SIZE_LEAST = 0.75F;
   private static final float SIZE_MOST = 1.6F;
   private static final float HALF_WIDE = 5.04F;
   private static final float HALF_HIGH = 3.6000001F;
   private static final int SIZING_CORNER_X = -1;
   private static final int SIZING_CORNER_Y = 1;
   private static final float CORNER_IN = 0.25F;
   private static final float MOVE_WIDE = 0.75F;
   private static final float MOVE_HIGH = 0.5F;
   private static final float SCREEN_MARGIN = 0.3F;
   private static final float CORNER_RISE = 5.0F;
   private static final float HELD_GROWTH = 0.03F;
   private static final float BAR_X = 66.5F;
   private static final float BAR_WIDE = 2.0F;
   private static final float BAR_LEAST = 6.0F;
   private static final int BAR_TRACK = 677002264;
   private static final int BAR_GRIP = -1601545685;
   private static final float PAGE_FOOT = 93.0F;
   private static final String[] PLACE_KEYS = new String[]{"book.size", "book.x", "book.y"};
   private static float[] kept;
   private RecipeBookModel model;
   private float shownSize;
   private float shownX;
   private float shownY;
   private Vector3f pointer;
   private RecipeBook.Hold hold;
   private float held;
   private float riseX;
   private float riseY;
   private int firstRow;
   private Object rowsFor;
   private int pickedRow;
   private Object pickedRowFor;
   private RecipeBook.Bar bar;
   private float gripHeld = -1.0F;
   private final Vector3f moved = new Vector3f();
   private List<RecipeBook.Entry> entries = List.of();
   private boolean wanted;
   private float open;
   private float flip = 1.0F;
   private int flipWay = 1;
   private float flipTime = 0.4F;
   private float lastTurn = -10.0F;
   private long lastTurnSound;
   private RecipeBook.Leaf flipFrom;
   private int leafing;
   private float leafSince;
   private int leafDone;
   private int page;
   private RecipeBook.Entry picked;
   private Object clicked;
   private RecipeBook.Entry hovered;
   private RecipeBook.Entry previewed;
   private RecipeBook.Drawn hoveredDrawn;
   private ItemStack drawnShown = ItemStack.EMPTY;
   private RecipeBook.Entry drawnOf;
   private RecipeBook.Page drawnTarget;
   private boolean overDish;
   private Map<Item, List<RecipeBook.Page>> makes = Map.of();
   private String query = "";
   private boolean typing;
   private float typingFrom;
   private boolean overSearch;
   private boolean overSlip;
   private boolean overFilter;
   private float switchNodFrom = -10.0F;
   private boolean emptiedBySwitch;
   private ItemStack filterIcon = ItemStack.EMPTY;
   private static final Map<String, Integer> PAGES = new HashMap<>();
   private List<RecipeBook.Tab> tabs = List.of();
   private String tab;
   private String chosenTab;
   private boolean tabRemembered;
   private RecipeBook.Tab hoveredTab;
   private int tabFirst;
   private int overTabArrow;
   private List<Object> rowShownFor = List.of();
   private float openedAt = -10.0F;
   private static boolean tabsScrolled;
   private boolean keepOrder;
   private final List<RecipeBook.Drawn> drawn = new ArrayList<>();
   private RecipeBook.Entry drawnFor;
   private Component tip;
   private ItemStack tipItem = ItemStack.EMPTY;
   private static final Map<String, Object> PICKED = new HashMap<>();
   private float refresh;
   private float reach;
   private float time;
   private int shade = 15728880;
   private long statsAsked;
   private RecipeBook.Entry nameFor;
   private List<FormattedCharSequence> nameLines = List.of();
   private float cursorX = -1.0F;
   private float cursorY = -1.0F;
   private StationView station;
   private static boolean putAway;
   private static RecipeBook.Handoff handoff;
   private RecipeBook.Handoff leaving;
   private Vector3f arrivingFrom;
   private float arrivingLeft = 1.0F;
   private boolean arrivingHeld;
   private final RecipeBook.Source source;
   private boolean pointerHeld;

   RecipeBook(RecipeBook.Source source) {
      this.source = source;
      float[] place = kept();
      this.shownSize = place[0];
      this.shownX = place[1];
      this.shownY = place[2];
   }

   private static float[] kept() {
      if (kept == null) {
         kept = new float[]{
            Clamp.clamp(BookTabs.number(PLACE_KEYS[0], 1.0F), 0.75F, 1.6F), BookTabs.number(PLACE_KEYS[1], 0.0F), BookTabs.number(PLACE_KEYS[2], 0.0F)
         };
      }

      return kept;
   }

   private static void keep(float size, float x, float y) {
      float[] place = kept();
      place[0] = size;
      place[1] = x;
      place[2] = y;
      boolean usual = Math.abs(size - 1.0F) < 0.005F && Math.abs(x) < 0.005F && Math.abs(y) < 0.005F;
      BookTabs.putNumbers(PLACE_KEYS, usual ? new Float[3] : new Float[]{size, x, y});
   }

   boolean isOpen() {
      return this.wanted;
   }

   void opened(StationView view) {
      if (!this.wanted && !putAway && CookingAnimsConfig.recipeBook()) {
         this.toggle(view);
      }
   }

   void toggle(StationView view) {
      this.station = view;
      this.wanted = !this.wanted;
      if (this.wanted) {
         ClientPacketListener connection = Minecraft.getInstance().getConnection();
         if (connection != null) {
            connection.send(new ServerboundClientCommandPacket(Action.REQUEST_STATS));
         }

         this.keepOrder = false;
         this.read(view);
         this.restore(view);
      } else {
         this.leafing = 0;
         this.endSearch();
         Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PUT, 1.0F, 0.5F));
      }
   }

   private void restore(StationView view) {
      this.previewed = null;
      this.clicked = null;
      this.picked = this.shown(view);
      Object current = this.source.current(view);
      boolean making = current != null && this.picked != null && this.picked.page().key().equals(current);
      Integer keptPage = PAGES.get(this.memoryKey());
      int at = this.picked == null ? 0 : Math.max(0, this.entries.indexOf(this.picked)) / 12;
      this.page = Clamp.clamp(keptPage != null && !making ? keptPage : at, 0, this.pages() - 1);
   }

   private String bookId() {
      String memory = this.source.memory();
      return memory.isEmpty() ? this.source.getClass().getSimpleName() : memory;
   }

   private String memoryKey() {
      return this.bookId() + "/" + (this.tab == null ? "" : this.tab);
   }

   private void rememberPage() {
      if (!this.searching()) {
         PAGES.put(this.memoryKey(), this.page);
      }
   }

   private boolean filtering() {
      return "true".equals(BookTabs.get(this.bookId() + ".ready"));
   }

   void shut(StationView view) {
      if (this.hold != null) {
         this.letGo();
      }

      this.leafing = 0;
      this.endSearch();
      Optional<NodeView> node = view.node("book_open");
      boolean otherStation = focusedWithoutBook();
      if (StationsClient.goingOver() < 1.0F && !otherStation && node.isPresent() && node.get().isVisible()) {
         this.passOn(node.get());
      } else {
         this.arrivingFrom = null;
         this.arrivingHeld = false;
         this.wanted = false;
         if (otherStation) {
            this.open = 0.0F;
            node.ifPresent(n -> n.setVisible(false));
         }
      }
   }

   static float appear(StationView view) {
      boolean worked = StationsClient.focusedStation().map(focused -> focused.pos().equals(view.pos())).orElse(false);
      if (worked && !(StationsClient.goingOver() < 1.0F)) {
         float t = Clamp.clamp((StationsClient.arrival() - 0.25F) / 0.75F, 0.0F, 1.0F);
         return t * t * (3.0F - 2.0F * t);
      } else {
         return 1.0F;
      }
   }

   private void passOn(NodeView node) {
      if (this.arrivingFrom != null && !this.arrivingHeld) {
         this.arrivingFrom.mul(this.arrivingLeft);
         this.arrivingHeld = true;
      }

      this.leaving = new RecipeBook.Handoff(node.worldPosition(), this.open, this.wanted, this.time);
      handoff = this.leaving;
   }

   private void arrive(StationView view, NodeView node, RecipeBook.Handoff passing) {
      handoff = null;
      passing.taken = true;
      this.station = view;
      this.arrivingHeld = false;
      this.wanted = passing.wanted;
      this.open = passing.open;
      this.time = passing.time;
      if (this.wanted) {
         ClientPacketListener connection = Minecraft.getInstance().getConnection();
         if (connection != null) {
            connection.send(new ServerboundClientCommandPacket(Action.REQUEST_STATS));
         }

         this.keepOrder = false;
         this.read(view);
         this.restore(view);
         this.turnSound();
      }

      Vector3f home = new Vector3f(node.definition().transform().pos());
      Vec3 origin = view.toWorld(home.x, home.y, home.z);
      Vec3 alongX = view.toWorld(home.x + 1.0F, home.y, home.z).subtract(origin);
      Vec3 alongY = view.toWorld(home.x, home.y + 1.0F, home.z).subtract(origin);
      Vec3 alongZ = view.toWorld(home.x, home.y, home.z + 1.0F).subtract(origin);
      Vec3 away = passing.where.subtract(origin);
      this.arrivingFrom = new Vector3f(
         (float)(away.dot(alongX) / alongX.lengthSqr()), (float)(away.dot(alongY) / alongY.lengthSqr()), (float)(away.dot(alongZ) / alongZ.lengthSqr())
      );
   }

   static boolean isWorkedAt(StationView view) {
      return StationsClient.focusedStation().map(focused -> focused.pos().equals(view.pos())).orElse(false);
   }

   private static boolean focusedWithoutBook() {
      return StationsClient.focusedStation().map(focused -> !"lamplight".equals(focused.type().id().getNamespace())).orElse(false);
   }

   private void turnSound() {
      this.turnSound(false);
   }

   private void turnSound(boolean quick) {
      long now = Util.getMillis();
      if (!quick || now - this.lastTurnSound >= 80L) {
         this.lastTurnSound = now;
         Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F, quick ? 0.35F : 0.6F));
      }
   }

   private RecipeBook.Entry shown(StationView view) {
      List<Object> wanted = new ArrayList<>();

      for (String memory : List.of(this.placeMemory(view), this.kindMemory())) {
         Object kept = PICKED.get(memory);
         if (kept != null && this.source.fits(view, kept)) {
            wanted.add(kept);
         }
      }

      Object current = this.source.current(view);
      if (current != null) {
         wanted.add(current);
      }

      for (Object key : wanted) {
         Optional<RecipeBook.Entry> found = this.find(key);
         if (found.isEmpty() && this.tab != null) {
            this.chosenTab = null;
            this.keepOrder = false;
            this.read(view);
            found = this.find(key);
         }

         if (found.isPresent()) {
            return found.get();
         }
      }

      return this.entries.isEmpty() ? null : this.entries.get(0);
   }

   private Optional<RecipeBook.Entry> find(Object key) {
      return this.entries.stream().filter(entry -> entry.page().key().equals(key)).findFirst();
   }

   private String kindMemory() {
      return this.source.getClass().getName();
   }

   private String placeMemory(StationView view) {
      return this.kindMemory() + "@" + view.pos().asLong();
   }

   Object pickedKey() {
      return this.picked == null ? null : this.picked.page().key();
   }

   void statsChanged() {
      long now = Util.getMillis();
      ClientPacketListener connection = Minecraft.getInstance().getConnection();
      if (this.wanted && connection != null && now - this.statsAsked > 1000L) {
         this.statsAsked = now;
         connection.send(new ServerboundClientCommandPacket(Action.REQUEST_STATS));
      }
   }

   private void read(StationView view) {
      if (!this.tabRemembered) {
         this.tabRemembered = true;
         this.chosenTab = BookTabs.get(this.bookId());
      }

      List<ItemStack> pool = this.pool(view);
      List<String> recent = this.recent();
      boolean filtering = this.filtering();
      List<RecipeBook.Page> all = new ArrayList<>();
      Map<Object, RecipeBook.Page> byKey = new HashMap<>();
      Map<Item, List<RecipeBook.Page>> making = new HashMap<>();
      Set<String> kinds = new HashSet<>();
      boolean anyRecent = false;

      for (RecipeBook.Page page : this.source.pages(view)) {
         if (Cookable.all(page.ingredients())) {
            all.add(page);
            byKey.putIfAbsent(page.key(), page);
            making.computeIfAbsent(page.dish().getItem(), item -> new ArrayList<>()).add(page);
            if (page.kind() != null) {
               kinds.add(page.kind());
            }

            anyRecent |= recent.contains(page.key().toString());
         }
      }

      this.tabs = this.offered(view, kinds, anyRecent);
      this.tab = this.tabs.stream().anyMatch(it -> Objects.equals(it.kind(), this.chosenTab)) ? this.chosenTab : null;
      List<Object> row = new ArrayList<>(this.tabs.size() + 1);
      row.add(this.tab);
      this.tabs.forEach(one -> row.add(one.kind()));
      if (!row.equals(this.rowShownFor)) {
         this.rowShownFor = row;
         this.showChosenTab();
      } else {
         this.tabFirst = Clamp.clamp(this.tabFirst, 0, Math.max(0, this.tabs.size() - this.tabsShown()));
      }

      boolean searched = !this.query.isBlank();
      boolean lately = !searched && "#recent".equals(this.tab);
      List<RecipeBook.Entry> found = new ArrayList<>();
      int inTab = 0;

      for (RecipeBook.Page page : all) {
         if (searched
            ? BookMath.matches(this.query, page.dish().getHoverName().getString(), page.key().toString())
            : (lately ? recent.contains(page.key().toString()) : this.tab == null || this.tab.equals(page.kind()))) {
            inTab++;
            RecipeBook.Entry entry = entry(page, pool);
            if (!filtering || entry.isReady()) {
               found.add(entry);
            }
         }
      }

      if (this.keepOrder && !this.entries.isEmpty()) {
         Map<Object, Integer> before = new HashMap<>();

         for (int i = 0; i < this.entries.size(); i++) {
            before.putIfAbsent(this.entries.get(i).page().key(), i);
         }

         found.sort(Comparator.comparingInt(entryx -> before.getOrDefault(entryx.page().key(), Integer.MAX_VALUE)));
      } else if (lately) {
         found.sort(Comparator.comparingInt(entryx -> recent.indexOf(entryx.page().key().toString())));
      } else {
         Map<RecipeBook.Entry, String> names = new IdentityHashMap<>();
         found.forEach(entryx -> names.put(entryx, entryx.dish().getHoverName().getString()));
         found.sort(Comparator.<RecipeBook.Entry, Boolean>comparing(entryx -> !entryx.isReady()).thenComparing(names::get));
      }

      if (this.picked != null) {
         Object kept = this.picked.page().key();
         RecipeBook.Page page = byKey.get(kept);
         this.picked = found.stream()
            .filter(entryx -> entryx.page().key().equals(kept))
            .findFirst()
            .orElse(page != null ? entry(page, pool) : (found.isEmpty() ? null : found.get(0)));
      }

      if (this.previewed != null) {
         Object kept = this.previewed.page().key();
         this.previewed = found.stream().filter(entryx -> entryx.page().key().equals(kept)).findFirst().orElse(null);
      }

      this.entries = found;
      this.makes = making;
      this.keepOrder = true;
      this.page = Math.min(this.page, this.pages() - 1);
      boolean emptied = filtering && found.isEmpty() && inTab > 0;
      if (emptied && !this.emptiedBySwitch) {
         this.switchNodFrom = this.time;
      }

      this.emptiedBySwitch = emptied;
   }

   private List<RecipeBook.Tab> offered(StationView view, Set<String> kinds, boolean anyRecent) {
      List<RecipeBook.Tab> offered = new ArrayList<>(this.source.tabs(view));
      if (offered.isEmpty()) {
         offered.add(new RecipeBook.Tab(null, new ItemStack(Items.COMPASS), Component.translatable("handson_delight.book.tab.all")));
      }

      offered.removeIf(it -> it.kind() != null && !kinds.contains(it.kind()));
      if (offered.stream().filter(it -> it.kind() != null).count() == 1L) {
         offered.removeIf(it -> it.kind() != null);
      }

      if (anyRecent) {
         offered.add(1, new RecipeBook.Tab("#recent", new ItemStack(Items.CLOCK), Component.translatable("handson_delight.book.tab.recent")));
      }

      return offered.size() >= 2 ? offered : List.of();
   }

   private List<String> recent() {
      String kept = BookTabs.get(this.bookId() + ".recent");
      return kept != null && !kept.isEmpty() ? List.of(kept.split(",")) : List.of();
   }

   private void made(RecipeBook.Page page) {
      List<String> recent = new ArrayList<>(this.recent());
      String key = page.key().toString();
      recent.remove(key);
      recent.add(0, key);

      while (recent.size() > 24) {
         recent.remove(recent.size() - 1);
      }

      BookTabs.put(this.bookId() + ".recent", String.join(",", recent));
   }

   private List<ItemStack> pool(StationView view) {
      List<ItemStack> pool = new ArrayList<>();
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null) {
         for (int i = 0; i < 36; i++) {
            pool.add(this.source.asIngredient(view, player.getInventory().getItem(i)));
         }

         pool.add(this.source.asIngredient(view, player.inventoryMenu.getCarried()));
      }

      pool.addAll(this.source.inStation(view));
      pool.removeIf(ItemStack::isEmpty);
      return pool;
   }

   private static RecipeBook.Entry entry(RecipeBook.Page page, List<ItemStack> pool) {
      int[] left = pool.stream().mapToInt(ItemStack::getCount).toArray();
      List<Ingredient> ingredients = page.ingredients();
      boolean[] found = new boolean[ingredients.size()];
      int missing = 0;

      for (int i = 0; i < found.length; i++) {
         for (int stack = 0; stack < left.length && !found[i]; stack++) {
            if (left[stack] > 0 && ingredients.get(i).test(pool.get(stack))) {
               left[stack]--;
               found[i] = true;
            }
         }

         missing += found[i] ? 0 : 1;
      }

      LocalPlayer player = Minecraft.getInstance().player;
      int made = player == null ? 0 : player.getStats().getValue(Stats.ITEM_CRAFTED.get(page.dish().getItem()));
      return new RecipeBook.Entry(page, found, missing, made);
   }

   private int pages() {
      return Math.max(1, (this.entries.size() + 12 - 1) / 12);
   }

   void frame(StationView view, float dt) {
      this.station = view;
      NodeView node = (NodeView)view.node("book_open").orElse(null);
      if (node != null) {
         if (!CookingAnimsConfig.recipeBook()) {
            node.setVisible(false);
         } else {
            RecipeBook.Handoff passing = handoff;
            float flight = StationsClient.goingOver();
            if (this.leaving != null && !this.leaving.taken && isWorkedAt(view) && flight >= 1.0F) {
               if (handoff == this.leaving) {
                  handoff = null;
               }

               this.wanted = this.leaving.wanted;
               this.leaving = null;
               this.arrivingFrom = null;
               this.arrivingHeld = false;
            }

            boolean otherStation = focusedWithoutBook();
            if (this.leaving != null) {
               if (this.leaving.taken || this.leaving.isStale() || otherStation) {
                  if (handoff == this.leaving) {
                     handoff = null;
                  }

                  this.leaving = null;
                  this.arrivingFrom = null;
                  this.arrivingHeld = false;
                  this.wanted = false;
                  this.open = 0.0F;
               }
            } else if (passing != null && !passing.taken && !passing.isStale() && isWorkedAt(view)) {
               this.arrive(view, node, passing);
            }

            if (this.arrivingFrom != null && !this.arrivingHeld && this.leaving == null && flight < 1.0F && !isWorkedAt(view) && !otherStation) {
               this.passOn(node);
            }

            if (this.arrivingFrom != null && !this.arrivingHeld && (flight >= 1.0F || !isWorkedAt(view))) {
               this.arrivingFrom = null;
            }

            float appear = appear(view);
            boolean involved = view.isFocused() || this.leaving != null || this.arrivingFrom != null || isWorkedAt(view);
            node.setVisible(involved && appear > 0.08F);
            if (!node.isVisible() && this.leaving == null) {
               this.open = 0.0F;
            }

            if (!involved) {
               this.wanted = false;
            }

            this.time += dt;
            boolean opening = this.wanted && appear >= 0.98F;
            if (opening && this.open <= 0.0F && node.isVisible()) {
               this.turnSound();
            }

            float before = this.open;
            this.open = Clamp.clamp(this.open + (opening ? dt : -dt) / 0.31F, 0.0F, 1.0F);
            if (this.open >= 1.0F && before < 1.0F) {
               this.openedAt = this.time;
            }

            this.flip = Math.min(1.0F, this.flip + dt / this.flipTime);
            float eased = this.eased();
            this.reach = Mth.lerp(Math.min(1.0F, dt * 12.0F), this.reach, node.isHovered() && !this.wanted ? 1.0F : 0.0F);
            this.place(view, node, dt, appear >= 1.0F && this.arrivingFrom == null);
            node.scaleTo(Mth.lerp(eased, 0.62F * (1.0F + 0.08F * this.reach), 1.0F) * appear * this.drawnSize(), 0.0F);
            float bob = Mth.sin(this.time * 1.3F) * 0.14F;
            Vector3f shift = onScene(node, this.shownX, this.shownY);
            Quaternionf turn = this.facing(view, node, shift);
            if (this.arrivingFrom != null) {
               float left = this.arrivingHeld ? 1.0F : 1.0F - flight;
               this.arrivingLeft = left;
               this.moved.set(this.arrivingFrom).mul(left).add(shift.x * (1.0F - left), shift.y * (1.0F - left) + bob, shift.z * (1.0F - left));
            } else {
               this.moved.set(shift.x, shift.y + bob, shift.z);
            }

            node.moveTo(this.moved.x, this.moved.y, this.moved.z, 0.0F);
            turn.mul(
               Transform.toQuaternion(
                  new Vector3f(Mth.sin(this.time * 0.9F) * 1.2F - this.riseY * 5.0F, Mth.cos(this.time * 0.7F) * 1.5F, this.riseX * 5.0F), new Quaternionf()
               )
            );
            Vector3f angles = turn.getEulerAnglesYXZ(new Vector3f());
            node.rotateTo(angles.x * (180.0F / (float)Math.PI), angles.y * (180.0F / (float)Math.PI), angles.z * (180.0F / (float)Math.PI), 0.0F);
            this.refresh -= dt;
            if (this.refresh <= 0.0F && this.wanted) {
               this.refresh = 1.0F;
               this.read(view);
            }

            Item block = view.level().getBlockState(view.pos()).getBlock().asItem();
            if (this.filterIcon.getItem() != block) {
               this.filterIcon = new ItemStack(block);
            }

            this.follow(view, node);
            this.leaf();
            this.name(node);
         }
      }
   }

   private void leaf() {
      if (this.leafing != 0) {
         if (this.leftHeld() && this.wanted && !(this.open < 1.0F) && this.footSide() == this.leafing) {
            while (BookMath.repeatDue(this.time - this.leafSince, this.leafDone)) {
               this.leafDone++;
               int before = this.page;
               this.turn(this.leafing, false);
               if (this.page == before) {
                  this.leafing = 0;
                  return;
               }
            }
         } else {
            this.leafing = 0;
         }
      }
   }

   private void setTyping(boolean value) {
      if (this.typing != value) {
         this.typing = value;
         StationsClient.textInput(value);
      }
   }

   private boolean searching() {
      return this.typing || !this.query.isEmpty();
   }

   private void endSearch() {
      this.setTyping(false);
      this.query = "";
   }

   private void setQuery(StationView view, String text) {
      if (!text.equals(this.query)) {
         this.query = text;
         this.previewed = null;
         this.keepOrder = false;
         this.read(view);
         this.page = 0;
      }
   }

   boolean key(StationView view, int keyCode, int modifiers) {
      if (this.wanted && !(this.open < 1.0F) && CookingAnimsConfig.recipeBook()) {
         boolean control = (modifiers & 192) != 0;
         if (!this.typing) {
            return this.pageKey(keyCode);
         }

         if (keyCode == 40 || keyCode == 88 || keyCode == 41) {
            this.setTyping(false);
            if (this.query.isBlank()) {
               this.stopSearch(view);
            }
         } else if (keyCode == 42 && !this.query.isEmpty()) {
            this.setQuery(view, control ? "" : this.query.substring(0, this.query.length() - 1));
         } else if (keyCode == 25 && control) {
            this.type(view, Minecraft.getInstance().keyboardHandler.getClipboard());
         } else {
            this.pageKey(keyCode);
         }

         return true;
      } else {
         this.setTyping(false);
         return false;
      }
   }

   boolean typed(StationView view, char character) {
      if (this.typing && this.wanted) {
         this.type(view, String.valueOf(character));
         return true;
      } else {
         return false;
      }
   }

   private void type(StationView view, String text) {
      StringBuilder added = new StringBuilder(this.query);

      for (char character : text.toCharArray()) {
         if (StringUtil.isAllowedChatCharacter(character) && added.length() < 50) {
            added.append(character);
         }
      }

      this.setQuery(view, added.toString());
   }

   private boolean pageKey(int keyCode) {
      switch (keyCode) {
         case 74:
            this.turn(-this.page, false);
            break;
         case 75:
            this.turn(-1, false);
            break;
         case 76:
         default:
            return false;
         case 77:
            this.turn(this.pages() - 1 - this.page, false);
            break;
         case 78:
            this.turn(1, false);
      }

      return true;
   }

   private void stopSearch(StationView view) {
      this.endSearch();
      this.keepOrder = false;
      this.read(view);
      Integer keptPage = PAGES.get(this.memoryKey());
      this.page = Clamp.clamp(keptPage == null ? 0 : keptPage, 0, this.pages() - 1);
   }

   private void place(StationView view, NodeView node, float dt, boolean settled) {
      node.setPointedAt(true);
      this.pointerHeld = view.isPointerHeld();
      this.pointer = (Vector3f)view.pointerOn("book_open", 0.0F).orElse(null);
      RecipeBook.Bar ingredients = this.bar;
      if (this.gripHeld >= 0.0F) {
         if (!this.leftHeld() || ingredients == null || this.open < 1.0F) {
            this.gripHeld = -1.0F;
         } else if (this.pointer != null) {
            float y = (2.88F - this.pointer.z) / 0.060000002F;
            int row = Clamp.clamp(ingredients.rowAt(y - this.gripHeld), 0, ingredients.rows() - ingredients.shown());
            if (row != this.firstRow) {
               this.firstRow = row;
               rowSound();
            }
         }
      }

      boolean taking = this.hold != null;
      if (!taking || this.leftHeld() && node.isVisible() && !(this.open < 1.0F)) {
         if (taking && this.pointer != null) {
            this.follow(this.hold, settled ? onScreen(view, node, this.home(node)) : null);
         }
      } else {
         this.letGo();
      }

      float[] place = kept();
      float size = place[0];
      float x = place[1];
      float y = place[2];
      float[] screen = settled && this.hold == null ? onScreen(view, node, this.home(node)) : null;
      if (screen != null) {
         float[] fitted = fit(screen, size, x, y, 0, 0);
         size = fitted[0];
         x = fitted[1];
         y = fitted[2];
      }

      float ease = this.hold != null ? 1.0F : Math.min(1.0F, dt * 12.0F);
      this.shownSize = Mth.lerp(ease, this.shownSize, size);
      this.shownX = Mth.lerp(ease, this.shownX, x);
      this.shownY = Mth.lerp(ease, this.shownY, y);
      float step = Math.min(1.0F, dt * 14.0F);
      this.held = Mth.lerp(step, this.held, this.hold != null ? 1.0F : 0.0F);
      int[] corner = this.hold != null
         ? (this.hold.bySize() ? new int[]{this.hold.cornerX(), this.hold.cornerY()} : null)
         : (this.onNothing() && node.isHovered() ? this.corner(this.riseX == 0.0F && this.riseY == 0.0F ? 0.0F : 0.15F) : null);
      this.riseX = Mth.lerp(step, this.riseX, corner == null ? 0.0F : corner[0]);
      this.riseY = Mth.lerp(step, this.riseY, corner == null ? 0.0F : corner[1]);
      if (Math.abs(this.riseX) < 0.002F && Math.abs(this.riseY) < 0.002F) {
         this.riseX = 0.0F;
         this.riseY = 0.0F;
      }
   }

   private void follow(RecipeBook.Hold taken, float[] screen) {
      float size;
      float x;
      float y;
      if (taken.bySize()) {
         float handX = this.shownX + this.pointer.x * this.drawnSize();
         float handY = this.shownY + this.pointer.z * this.drawnSize();
         float stayX = taken.x() - taken.cornerX() * 5.04F * taken.size();
         float stayY = taken.y() - taken.cornerY() * 3.6000001F * taken.size();
         float fromX = taken.x() + taken.grabX() * taken.size() - stayX;
         float fromY = taken.y() + taken.grabY() * taken.size() - stayY;
         float along = ((handX - stayX) * fromX + (handY - stayY) * fromY) / Math.max(1.0E-4F, fromX * fromX + fromY * fromY);
         size = Clamp.clamp(taken.size() * along, 0.75F, 1.6F);
         x = stayX + taken.cornerX() * 5.04F * size;
         y = stayY + taken.cornerY() * 3.6000001F * size;
      } else {
         size = taken.size();
         x = this.shownX + (this.pointer.x - taken.grabX()) * this.drawnSize();
         y = this.shownY + (this.pointer.z - taken.grabY()) * this.drawnSize();
      }

      float[] fitted = screen == null
         ? limited(size, x, y)
         : fit(screen, size, x, y, taken.bySize() ? taken.cornerX() : 0, taken.bySize() ? taken.cornerY() : 0);
      kept()[0] = fitted[0];
      kept()[1] = fitted[1];
      kept()[2] = fitted[2];
   }

   private boolean leftHeld() {
      return this.pointerHeld;
   }

   private float drawnSize() {
      return this.shownSize * (1.0F + 0.03F * this.held);
   }

   private static float[] limited(float size, float x, float y) {
      return new float[]{size, Clamp.clamp(x, -7.56F, 7.56F), Clamp.clamp(y, -3.6000001F, 3.6000001F)};
   }

   private static float[] fit(float[] screen, float size, float x, float y, int cornerX, int cornerY) {
      float stayX = x - cornerX * 5.04F * size;
      float stayY = y - cornerY * 3.6000001F * size;
      float[] place = limited(size, x, y);

      for (int tries = 0; tries < 40; tries++) {
         place = limited(size, x, y);
         if (pushIn(screen, place) || size <= 0.75F) {
            return place;
         }

         size = Math.max(0.75F, size - 0.02F);
         x = cornerX != 0 ? stayX + cornerX * 5.04F * size : x;
         y = cornerY != 0 ? stayY + cornerY * 3.6000001F * size : y;
      }

      return place;
   }

   private static boolean pushIn(float[] screen, float[] place) {
      for (int pass = 0; pass < 3; pass++) {
         for (int edge = 0; edge < 4; edge++) {
            float[] in = inward(screen, edge);
            float clear = in == null ? 0.3F : clearance(in, place);
            if (clear < 0.3F) {
               place[1] += in[0] * (0.3F - clear);
               place[2] += in[1] * (0.3F - clear);
            }
         }
      }

      for (int edge = 0; edge < 4; edge++) {
         float[] in = inward(screen, edge);
         if (in != null && clearance(in, place) < 0.15F) {
            return false;
         }
      }

      return true;
   }

   private static float[] inward(float[] screen, int edge) {
      float fromX = screen[edge * 2];
      float fromY = screen[edge * 2 + 1];
      float alongX = screen[(edge + 1) % 4 * 2] - fromX;
      float alongY = screen[(edge + 1) % 4 * 2 + 1] - fromY;
      float length = Mth.sqrt(alongX * alongX + alongY * alongY);
      if (length < 1.0E-4F) {
         return null;
      }

      float inX = -alongY / length;
      float inY = alongX / length;
      float middleX = (screen[0] + screen[2] + screen[4] + screen[6]) / 4.0F;
      float middleY = (screen[1] + screen[3] + screen[5] + screen[7]) / 4.0F;
      float sign = inX * (middleX - fromX) + inY * (middleY - fromY) < 0.0F ? -1.0F : 1.0F;
      return new float[]{inX * sign, inY * sign, fromX, fromY};
   }

   private static float clearance(float[] in, float[] place) {
      return in[0] * (place[1] - in[2]) + in[1] * (place[2] - in[3]) - Math.abs(in[0]) * 5.04F * place[0] - Math.abs(in[1]) * 3.6000001F * place[0];
   }

   private static float[] onScreen(StationView view, NodeView node, Vector3f origin) {
      Transform own = node.definition().transform();
      Quaternionf turn = Transform.toQuaternion(own.rotation(), new Quaternionf());
      float base = own.scale().x();
      Vector3f across = turn.transform(new Vector3f(base, 0.0F, 0.0F));
      Vector3f up = turn.transform(new Vector3f(0.0F, 0.0F, base));
      Vector3f normal = turn.transform(new Vector3f(0.0F, 1.0F, 0.0F));
      float[] corners = new float[8];

      for (int i = 0; i < 4; i++) {
         float screenX = i != 1 && i != 2 ? 0.0F : 1.0F;
         float screenY = i >= 2 ? 1.0F : 0.0F;
         Vector3f[] line = line(view, screenX, screenY, origin.y);
         if (line == null) {
            return null;
         }

         float towards = line[1].dot(normal);
         if (Math.abs(towards) < 1.0E-4F) {
            return null;
         }

         Vector3f hit = new Vector3f(line[1]).mul(new Vector3f(origin).sub(line[0]).dot(normal) / towards).add(line[0]).sub(origin);
         corners[i * 2] = hit.dot(across) / across.lengthSquared();
         corners[i * 2 + 1] = hit.dot(up) / up.lengthSquared();
      }

      return corners;
   }

   private Vector3f home(NodeView node) {
      return node.scenePosition().sub(this.moved);
   }

   private Quaternionf facing(StationView view, NodeView node, Vector3f move) {
      Vector3f origin = this.home(node);
      Vector3f eye = eye(view, origin.y);
      if (eye == null) {
         return new Quaternionf();
      }

      Vector3f fromHome = new Vector3f(eye).sub(origin).normalize();
      Vector3f fromHere = new Vector3f(eye).sub(origin).sub(move).normalize();
      Quaternionf own = Transform.toQuaternion(node.definition().transform().rotation(), new Quaternionf());
      Quaternionf turn = new Quaternionf().rotationTo(fromHome, fromHere);
      return new Quaternionf(own).conjugate().mul(turn).mul(own);
   }

   private static Vector3f eye(StationView view, float height) {
      Vector3f[] middle = line(view, 0.5F, 0.5F, height);
      Vector3f[] corner = line(view, 0.1F, 0.1F, height);
      if (middle != null && corner != null) {
         Vector3f across = new Vector3f(middle[0]).sub(corner[0]);
         float aa = middle[1].dot(middle[1]);
         float ab = middle[1].dot(corner[1]);
         float bb = corner[1].dot(corner[1]);
         float ad = middle[1].dot(across);
         float bd = corner[1].dot(across);
         float under = aa * bb - ab * ab;
         if (Math.abs(under) < 1.0E-6F) {
            return null;
         }

         float along = (ab * bd - bb * ad) / under;
         return new Vector3f(middle[1]).mul(along).add(middle[0]);
      } else {
         return null;
      }
   }

   private static Vector3f[] line(StationView view, float x, float y, float height) {
      Optional<Vector3f> near = view.screenOn(x, y, height);
      Optional<Vector3f> far = view.screenOn(x, y, height - 8.0F);
      return !near.isEmpty() && !far.isEmpty() ? new Vector3f[]{far.get(), new Vector3f((Vector3fc)near.get()).sub((Vector3fc)far.get())} : null;
   }

   private static Vector3f onScene(NodeView node, float x, float y) {
      Transform home = node.definition().transform();
      float base = home.scale().x();
      return Transform.toQuaternion(home.rotation(), new Quaternionf()).transform(new Vector3f(x * base, 0.0F, y * base));
   }

   private int[] corner(float more) {
      if (this.pointer == null) {
         return null;
      }

      float x = Math.abs(this.pointer.x);
      float y = Math.abs(this.pointer.z);
      float in = 0.25F + more;
      boolean onCorner = x > 4.32F - in && y > 2.88F - in && x < 5.04F + in && y < 3.6000001F + in;
      return onCorner && this.pointer.x < 0.0F && this.pointer.z > 0.0F ? new int[]{-1, 1} : null;
   }

   boolean scroll(double amount) {
      if (this.wanted && !(this.open < 1.0F) && amount != 0.0) {
         int way = amount > 0.0 ? -1 : 1;
         if (this.cursorX >= 72.0F && this.cursorY >= 0.0F && this.bar != null) {
            this.scrollRows(way);
         } else if (this.cursorY < 0.0F && this.cursorX >= 0.0F && this.cursorX < 72.0F && !this.searching() && this.tabsScroll()) {
            this.scrollTabs(way);
         } else {
            this.turn(way, false);
         }

         return true;
      } else {
         return this.wanted;
      }
   }

   private void scrollRows(int by) {
      RecipeBook.Bar ingredients = this.bar;
      if (ingredients != null) {
         int row = Clamp.clamp(this.firstRow + by, 0, ingredients.rows() - ingredients.shown());
         if (row != this.firstRow) {
            this.firstRow = row;
            rowSound();
         }
      }
   }

   private static void rowSound() {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.6F, 0.15F));
   }

   private void take(int button) {
      if (!(this.open < 1.0F) && !(this.flip < 1.0F) && this.pointer != null) {
         float[] place = kept();
         if (button == 1) {
            if (place[0] != 1.0F || place[1] != 0.0F || place[2] != 0.0F) {
               keep(1.0F, 0.0F, 0.0F);
               Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PUT, 1.1F, 0.4F));
            }
         } else if (button == 0) {
            int[] corner = this.corner(0.15F);
            this.hold = new RecipeBook.Hold(
               corner == null ? 0 : corner[0], corner == null ? 0 : corner[1], this.pointer.x, this.pointer.z, this.shownSize, this.shownX, this.shownY
            );
            place[0] = this.shownSize;
            place[1] = this.shownX;
            place[2] = this.shownY;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.3F, 0.35F));
         }
      }
   }

   private void letGo() {
      this.hold = null;
      float[] place = kept();
      keep(place[0], place[1], place[2]);
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PUT, 1.25F, 0.3F));
   }

   private void name(NodeView node) {
      ItemStack under = this.hovered != null ? this.hovered.dish() : (this.hoveredDrawn != null ? this.drawnShown : ItemStack.EMPTY);
      boolean overItem = this.hoveredTab == null && !this.overFilter && !this.overSearch && !under.isEmpty();
      Component text = (Component)(this.hoveredTab != null
         ? this.hoveredTab.name()
         : (
            this.overFilter
               ? Component.translatable(this.filtering() ? "handson_delight.book.only_ready" : "handson_delight.book.showing_all")
               : (this.overSearch ? Component.translatable("gui.recipebook.search_hint") : (under.isEmpty() ? Component.empty() : under.getHoverName()))
         ));
      if (!Objects.equals(text, this.tip)) {
         this.tip = text;
         node.setTooltip(text);
      }

      ItemStack whole = overItem && Minecraft.getInstance().hasShiftDown() ? under : ItemStack.EMPTY;
      if (!ItemStack.matches(whole, this.tipItem)) {
         this.tipItem = whole.copy();
         node.setTooltipItem(this.tipItem);
      }
   }

   private float eased() {
      return this.open * this.open * (3.0F - 2.0F * this.open);
   }

   private float pageTilt() {
      return (float) (Math.PI / 2) - 1.4625F * this.eased();
   }

   private float foldHeight() {
      return (Mth.sin(1.4625F * this.eased()) + 0.09F) * 0.72F;
   }

   private void follow(StationView view, NodeView node) {
      this.cursorX = -1.0F;
      this.cursorY = -1.0F;
      this.hovered = null;
      this.hoveredTab = null;
      this.overFilter = false;
      this.overSearch = false;
      this.overSlip = false;
      RecipeBook.Drawn wasDrawn = this.hoveredDrawn;
      RecipeBook.Entry wasOf = this.drawnOf;
      this.hoveredDrawn = null;
      this.overDish = false;
      this.followCursor(view);
      if (this.hovered != null) {
         this.previewed = this.hovered;
      } else if (this.cursorX < 0.0F || this.cursorX >= 72.0F || this.cursorY < 0.0F) {
         this.previewed = null;
      }

      RecipeBook.Entry right = this.rightShown();
      if (right != null && right == this.drawnFor && this.cursorX >= 72.0F && this.cursorY >= 0.0F && !this.onRibbon()) {
         float x = this.cursorX - 72.0F;
         this.overDish = x >= 28.5F && x < 48.5F && this.cursorY >= 3.0F && this.cursorY < 23.0F;

         for (RecipeBook.Drawn thing : this.drawn) {
            if (thing.contains(x, this.cursorY)) {
               this.hoveredDrawn = thing;
            }
         }
      }

      if (this.hoveredDrawn == null) {
         this.drawnOf = null;
         this.drawnTarget = null;
      } else if (wasDrawn == null || !wasDrawn.sameSpot(this.hoveredDrawn) || wasOf != right) {
         this.drawnOf = right;
         this.drawnShown = this.hoveredDrawn.stack();
         this.drawnTarget = this.hoveredDrawn.ingredient() < 0 ? null : this.target(right, this.hoveredDrawn.ingredient(), this.drawnShown);
      }
   }

   private RecipeBook.Entry rightShown() {
      return this.hovered != null ? this.hovered : (this.previewed != null ? this.previewed : this.picked);
   }

   private RecipeBook.Page target(RecipeBook.Entry entry, int index, ItemStack shown) {
      List<RecipeBook.Page> making = shown.isEmpty() ? null : this.makes.get(shown.getItem());
      if (making == null) {
         for (ItemStack choice : RecipeParts.items(entry.ingredients().get(index))) {
            making = this.makes.get(choice.getItem());
            if (making != null) {
               break;
            }
         }
      }

      if (making != null && this.station != null) {
         List<ItemStack> pool = this.pool(this.station);
         RecipeBook.Page first = null;

         for (RecipeBook.Page page : making) {
            if (!page.key().equals(entry.page().key())) {
               if (entry(page, pool).isReady()) {
                  return page;
               }

               first = first == null ? page : first;
            }
         }

         return first;
      } else {
         return null;
      }
   }

   private void followCursor(StationView view) {
      if (!(this.open < 1.0F)) {
         float tilt = this.pageTilt();
         float fold = this.foldHeight();
         float height = fold;
         Vector3f point = null;

         for (int step = 0; step < 4; step++) {
            Optional<Vector3f> cursor = view.pointerOn("book_open", height);
            if (cursor.isEmpty()) {
               return;
            }

            point = cursor.get();
            height = fold + Math.abs(point.x) * Mth.sin(tilt) / Mth.cos(tilt);
         }

         float y = (2.88F - point.z) / 0.060000002F;
         float along = Math.abs(point.x) / Mth.cos(tilt);
         float x = point.x > 0.0F ? (4.32F - along) / 0.060000002F : 72.0F + along / 0.060000002F;
         boolean overRow = x >= 0.0F && x < 72.0F && y >= -14.0F && y < 0.0F;
         boolean onSlip = this.searching() && overRow && x >= 2.0F && x < 70.0F && y >= -11.0F;
         boolean overTabs = !this.searching() && !this.tabs.isEmpty() && overRow;
         boolean onSearch = x >= 96.0F && x < 112.0F && y >= -14.0F && y < 0.0F;
         boolean onFilter = x >= 78.0F && x < 94.0F && y >= -14.0F && y < 0.0F;
         boolean nearRibbon = x >= 132.0F && x < 142.0F && y >= -2.0F && y < 0.0F;
         if (x >= 0.0F && x < 144.0F && (y >= 0.0F || overTabs || onFilter || nearRibbon || onSlip || onSearch) && y < 96.0F) {
            this.cursorX = x;
            this.cursorY = y;
            this.hovered = this.flip >= 0.6F && y >= 0.0F ? this.entryAt(x, y) : null;
            this.overTabArrow = overTabs ? this.tabArrowAt(x) : 0;
            this.hoveredTab = overTabs && this.overTabArrow == 0 ? this.tabAt(x) : null;
            this.overFilter = onFilter;
            this.overSearch = onSearch;
            this.overSlip = onSlip;
         }
      }
   }

   private int footSide() {
      if (this.pages() > 1 && !(this.cursorY < 78.0F) && !(this.cursorY >= 96.0F) && !(this.cursorX < 0.0F) && !(this.cursorX >= 72.0F)) {
         return this.cursorX < 33.5F ? -1 : 1;
      } else {
         return 0;
      }
   }

   private boolean onNothing() {
      RecipeBook.Bar ingredients = this.bar;
      boolean onBar = ingredients != null && this.cursorX >= 72.0F && ingredients.onTrack(this.cursorX - 72.0F, this.cursorY);
      return this.wanted
         && this.open >= 1.0F
         && this.flip >= 1.0F
         && this.hovered == null
         && this.hoveredTab == null
         && this.overTabArrow == 0
         && !this.overFilter
         && !this.overSearch
         && !this.overSlip
         && !this.onRibbon()
         && this.footSide() == 0
         && this.hoveredDrawn == null
         && !this.overDish
         && !onBar;
   }

   private RecipeBook.Entry entryAt(float x, float y) {
      int column = Mth.floor((x - 7.0F) / 18.0F);
      int row = Mth.floor((y - 5.0F) / 18.0F);
      int index = this.page * 12 + row * 3 + column;
      return column >= 0 && column < 3 && row >= 0 && row < 4 && index < this.entries.size() ? this.entries.get(index) : null;
   }

   private RecipeBook.Tab tabAt(float x) {
      float start = this.tabsX();
      float pitch = this.tabPitch();
      int shown = this.tabsShown();
      int slot = Math.min(Mth.floor((x - start) / pitch), shown - 1);
      float into = x - start - slot * pitch;
      int index = this.tabFirst + slot;
      return slot >= 0 && into < 16.0F && index < this.tabs.size() ? this.tabs.get(index) : null;
   }

   private boolean tabsScroll() {
      return this.tabs.size() > 4;
   }

   private float tabsX() {
      return this.tabsScroll() ? 12.0F : 7.0F;
   }

   private float tabPitch() {
      if (this.tabsScroll()) {
         return 16.0F;
      } else {
         return this.tabs.size() <= 3 ? 18.0F : 14.0F;
      }
   }

   private int tabsShown() {
      return this.tabsScroll() ? 3 : this.tabs.size();
   }

   private float arrowOnX() {
      return this.tabsEnd() + 1.0F;
   }

   private float tabsEnd() {
      return this.tabsX() + (this.tabsShown() - 1) * this.tabPitch() + 16.0F;
   }

   private int tabArrowAt(float x) {
      if (!this.tabsScroll()) {
         return 0;
      } else if (x >= 2.0F && x < 11.0F) {
         return -1;
      } else {
         return x >= this.arrowOnX() && x < this.arrowOnX() + 9.0F ? 1 : 0;
      }
   }

   private boolean tabsBeyond(int way) {
      return way < 0 ? this.tabFirst > 0 : this.tabFirst + this.tabsShown() < this.tabs.size();
   }

   private float arrowNudge() {
      float since = this.time - this.openedAt;
      return !tabsScrolled && this.tabsBeyond(1) && !(since < 0.0F) && !(since >= 1.5F) ? 1.5F * Math.abs(Mth.sin(since / 0.5F * (float) Math.PI)) : 0.0F;
   }

   private void scrollTabs(int by) {
      tabsScrolled = true;
      int first = Clamp.clamp(this.tabFirst + by, 0, Math.max(0, this.tabs.size() - this.tabsShown()));
      if (first != this.tabFirst) {
         this.tabFirst = first;
         rowSound();
      }
   }

   private void showChosenTab() {
      int shown = this.tabsShown();
      int chosen = 0;

      for (int i = 0; i < this.tabs.size(); i++) {
         if (Objects.equals(this.tabs.get(i).kind(), this.tab)) {
            chosen = i;
         }
      }

      if (chosen < this.tabFirst) {
         this.tabFirst = chosen;
      } else if (chosen >= this.tabFirst + shown) {
         this.tabFirst = chosen - shown + 1;
      }

      this.tabFirst = Clamp.clamp(this.tabFirst, 0, Math.max(0, this.tabs.size() - shown));
   }

   private boolean onRibbon() {
      return this.cursorX >= 132.0F && this.cursorX < 142.0F && this.cursorY >= -2.0F && this.cursorY < 16.0F;
   }

   void click(StationView view, int button) {
      int foot = this.footSide();
      if (this.typing && !this.overSlip && !this.overSearch) {
         this.setTyping(false);
         if (this.query.isBlank()) {
            this.stopSearch(view);
         }
      }

      RecipeBook.Bar ingredients = this.bar;
      if (this.wanted && ingredients != null && this.cursorX >= 72.0F && ingredients.onTrack(this.cursorX - 72.0F, this.cursorY)) {
         if (button == 0 && ingredients.onGrip(this.cursorX - 72.0F, this.cursorY)) {
            this.gripHeld = Clamp.clamp(this.cursorY - ingredients.gripTop(), 0.0F, ingredients.gripHigh());
         } else if (button == 0) {
            this.scrollRows(this.cursorY < ingredients.gripTop() ? -ingredients.shown() : ingredients.shown());
         }
      } else if (this.overSearch && this.wanted) {
         if (this.searching()) {
            this.stopSearch(view);
         } else {
            this.rememberPage();
            this.setTyping(true);
            this.typingFrom = this.time;
         }

         this.turnSound();
      } else if (this.overSlip && this.wanted) {
         this.setTyping(true);
         this.typingFrom = this.time;
      } else if (this.onNothing()) {
         this.take(button);
      } else if (!this.wanted || this.onRibbon()) {
         this.toggle(view);
         putAway = !this.wanted;
      } else if (this.overFilter) {
         this.flipFrom = this.leafNow();
         BookTabs.put(this.bookId() + ".ready", this.filtering() ? null : "true");
         this.keepOrder = false;
         this.read(view);
         this.page = 0;
         this.rememberPage();
         this.startFlip(1, false);
      } else if (this.overTabArrow != 0) {
         this.scrollTabs(this.overTabArrow);
      } else if (this.hoveredTab != null) {
         if (!Objects.equals(this.tab, this.hoveredTab.kind())) {
            this.rememberPage();
            this.chosenTab = this.hoveredTab.kind();
            BookTabs.put(this.bookId(), this.chosenTab);
            this.flip = 1.0F;
            this.previewed = null;
            this.keepOrder = false;
            this.read(view);
            Integer keptPage = PAGES.get(this.memoryKey());
            this.page = Clamp.clamp(keptPage == null ? 0 : keptPage, 0, this.pages() - 1);
            if (this.picked == null && !this.entries.isEmpty()) {
               this.picked = this.entries.get(0);
            }

            this.turnSound();
         }
      } else if (this.hoveredDrawn != null && this.drawnTarget != null && !this.overDish) {
         this.goTo(view, this.drawnTarget);
      } else if (this.overDish) {
         RecipeBook.Entry shown = this.rightShown();
         if (shown != null) {
            this.pick(view, shown);
         }
      } else if (this.hovered != null) {
         this.pick(view, this.hovered);
      } else if (foot != 0) {
         int before = this.page;
         this.turn(foot, true);
         boolean wrapped = foot > 0 ? this.page < before : this.page > before;
         this.leafing = wrapped ? 0 : foot;
         this.leafSince = this.time;
         this.leafDone = 1;
      }
   }

   private void pick(StationView view, RecipeBook.Entry entry) {
      boolean again = entry.page().key().equals(this.clicked);
      this.picked = entry;
      this.previewed = null;
      this.clicked = this.picked.page().key();
      PICKED.put(this.placeMemory(view), this.picked.page().key());
      PICKED.put(this.kindMemory(), this.picked.page().key());
      if (again) {
         this.source.picked(view, this.picked.page());
         this.made(this.picked.page());
      } else {
         Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.4F, 0.3F));
      }
   }

   private void goTo(StationView view, RecipeBook.Page target) {
      Optional<RecipeBook.Entry> listed = this.find(target.key());
      if (listed.isEmpty() && (this.tab != null || this.searching())) {
         this.rememberPage();
         this.endSearch();
         this.chosenTab = null;
         this.keepOrder = false;
         this.read(view);
         listed = this.find(target.key());
      }

      if (listed.isPresent()) {
         this.picked = listed.get();
         int at = this.entries.indexOf(this.picked) / 12;
         if (at != this.page) {
            this.flipFrom = this.leafNow();
            int way = at > this.page ? 1 : -1;
            this.page = at;
            this.startFlip(way, false);
            this.rememberPage();
         } else {
            this.turnSound();
         }
      } else {
         this.picked = entry(target, this.pool(view));
         this.turnSound();
      }

      this.previewed = null;
      this.clicked = target.key();
      PICKED.put(this.placeMemory(view), target.key());
      PICKED.put(this.kindMemory(), target.key());
   }

   private RecipeBook.Leaf leafNow() {
      return new RecipeBook.Leaf(this.entries, this.page);
   }

   private void startFlip(int way, boolean quick) {
      this.flip = 0.0F;
      this.flipWay = way > 0 ? 1 : -1;
      this.flipTime = quick ? 0.16F : 0.4F;
      this.previewed = null;
      this.turnSound(quick);
   }

   private void turn(int by, boolean wrap) {
      int next = BookMath.turned(this.page, by, this.pages(), wrap);
      if (next != this.page) {
         this.flipFrom = this.leafNow();
         this.page = next;
         this.startFlip(by, this.time - this.lastTurn < 0.5F);
         this.lastTurn = this.time;
         this.rememberPage();
      }
   }

   public boolean smooth() {
      return true;
   }

   public void paint(PoseStack poseStack, SceneBuffers buffers, int light) {
      this.shade = LightCoordsUtil.pack(Math.max(LightCoordsUtil.block(light), 12), Math.max(LightCoordsUtil.sky(light), 12));
      if (this.model == null) {
         this.model = RecipeBookModel.bake();
      }

      float eased = this.eased();
      float closed = 1.0F - eased;
      float angle = 1.4625F * eased;
      poseStack.pushPose();
      poseStack.mulPose(LYING);
      poseStack.scale(11.52F, 11.52F, 11.52F);
      poseStack.mulPose(new Quaternionf().rotationY((float) (Math.PI / 2) * closed));
      poseStack.translate(-0.1875F * closed, 0.0F, 0.0F);
      this.model.setupAnim(angle);
      this.model.render(poseStack, buffers.getBuffer(RenderTypes.entityCutout(RecipeBookModel.TEXTURE)), this.shade, OverlayTexture.NO_OVERLAY);
      poseStack.popPose();
      if (this.open > 0.0F) {
         poseStack.pushPose();
         poseStack.mulPose(new Quaternionf().rotationZ((float) (Math.PI / 2) * closed));
         poseStack.translate(0.0F, -2.16F * closed, 0.0F);
         this.spread(poseStack, buffers, (float) (Math.PI / 2) - angle, (Mth.sin(angle) + 0.09F) * 0.72F);
         poseStack.popPose();
      }
   }

   private void spread(PoseStack poseStack, SceneBuffers buffers, float tilt, float height) {
      RecipeBook.Leaf now = this.leafNow();
      if (this.flip >= 1.0F) {
         this.side(poseStack, buffers, true, tilt, height, now, true);
         this.side(poseStack, buffers, false, -tilt, height, now, true);
      } else {
         RecipeBook.Leaf from = this.flipFrom == null ? now : this.flipFrom;
         float over = this.flip * this.flip * (3.0F - 2.0F * this.flip);
         boolean forward = this.flipWay > 0;
         this.side(poseStack, buffers, true, tilt, height, forward ? from : now, true);
         this.side(poseStack, buffers, false, -tilt, height, now, true);
         float right = -tilt;
         float left = tilt - (float) Math.PI;
         float turn = forward ? Mth.lerp(over, right, left) : Mth.lerp(over, left, right);
         float lifted = height + 0.13F;
         if (turn > (float) (-Math.PI / 2)) {
            this.side(poseStack, buffers, false, turn, lifted, now, false);
         } else {
            this.side(poseStack, buffers, true, turn + (float) Math.PI, lifted, forward ? now : from, false);
         }
      }
   }

   private void side(PoseStack poseStack, SceneBuffers buffers, boolean left, float turn, float height, RecipeBook.Leaf leaf, boolean resting) {
      poseStack.pushPose();
      poseStack.translate(0.0F, height, 0.0F);
      poseStack.mulPose(new Quaternionf().rotationZ(turn));
      Matrix4f sheet = new Matrix4f(
         -0.060000002F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.060000002F, 0.0F, 0.0F, 0.060000002F, 0.0F, 0.0F, left ? 4.32F : 0.0F, 0.0F, 2.88F, 1.0F
      );
      poseStack.last().pose().mul(sheet);
      RecipeBook.Sheet canvas = new RecipeBook.Sheet(poseStack, buffers);
      canvas.paper(left);
      canvas.rect(left ? 67.0F : 0.0F, 0.0F, 5.0F, 96.0F, 0.1F, 677002264);
      canvas.rect(left ? 70.0F : 0.0F, 0.0F, 2.0F, 96.0F, 0.15F, 677002264);
      boolean live = resting && (this.flip >= 1.0F || !left || leaf.page() == this.page);
      if (left) {
         if (resting) {
            this.drawTabs(canvas);
         }

         this.drawList(canvas, leaf, live);
      } else {
         if (resting) {
            float since = this.time - this.switchNodFrom;
            float nod = since >= 0.0F && since < 0.8F ? Math.abs(Mth.sin(since / 0.8F * (float) (Math.PI * 2))) * 2.0F : 0.0F;
            boolean on = this.filtering();
            canvas.tab(6.0F, on, this.overFilter, this.filterIcon, nod, on);
            canvas.tab(24.0F, this.searching(), this.overSearch, ItemStack.EMPTY, 0.0F, false);
            canvas.magnifier(28.5F, -(this.searching() ? 14.0F : 11.0F) + 3.0F);
            canvas.ribbon(this.onRibbon());
         }

         RecipeBook.Entry shown = this.rightShown();
         if (shown != null) {
            this.drawDish(canvas, shown, resting);
         } else if (resting) {
            this.drawn.clear();
            this.drawnFor = null;
            this.bar = null;
         }
      }

      poseStack.popPose();
   }

   private void drawSlip(RecipeBook.Sheet canvas) {
      Font font = Minecraft.getInstance().font;
      float wide = 68.0F;
      canvas.slip(2.0F, wide, 11.0F, this.overSlip && !this.typing);
      canvas.magnifier(4.0F, -9.0F);
      float room = wide - 11.0F - 3.0F;
      String shown = this.query;

      while (!shown.isEmpty() && font.width(shown) > room) {
         shown = shown.substring(1);
      }

      float textY = -9.0F;
      canvas.text(shown, 13.0F, textY);
      if (this.typing && (this.time - this.typingFrom) % 1.0F < 0.5F) {
         canvas.rect(13.0F + font.width(shown), textY - 1.0F, 1.0F, 9.0F, 1.9F, -11914216);
      }
   }

   private void drawTabs(RecipeBook.Sheet canvas) {
      if (this.searching()) {
         this.drawSlip(canvas);
      } else {
         int shown = this.tabsShown();
         int chosenSlot = -1;

         for (int i = 0; i < shown && this.tabFirst + i < this.tabs.size(); i++) {
            RecipeBook.Tab one = this.tabs.get(this.tabFirst + i);
            if (Objects.equals(one.kind(), this.tab)) {
               chosenSlot = i;
            } else {
               canvas.tab(this.tabsX() + i * this.tabPitch(), false, one == this.hoveredTab, one.icon(), 0.0F, false);
            }
         }

         if (chosenSlot >= 0) {
            RecipeBook.Tab one = this.tabs.get(this.tabFirst + chosenSlot);
            canvas.tab(this.tabsX() + chosenSlot * this.tabPitch(), true, one == this.hoveredTab, one.icon(), 0.0F, false);
         }

         if (this.tabsScroll()) {
            canvas.arrowTab(2.0F, false, this.tabsBeyond(-1), this.overTabArrow < 0, 0.0F);
            canvas.arrowTab(this.arrowOnX(), true, this.tabsBeyond(1), this.overTabArrow > 0, this.arrowNudge());
         }
      }
   }

   private void drawList(RecipeBook.Sheet canvas, RecipeBook.Leaf leaf, boolean live) {
      List<RecipeBook.Entry> list = leaf.list();
      int first = leaf.page() * 12;
      RecipeBook.Entry pointed = this.hovered != null ? this.hovered : this.previewed;

      for (int i = first; i < Math.min(list.size(), first + 12); i++) {
         RecipeBook.Entry entry = list.get(i);
         int x = 7 + (i - first) % 3 * 18;
         int y = 5 + (i - first) / 3 * 18;
         canvas.rect(x, y, 17.0F, 17.0F, 0.3F, entry.isReady() ? 1893771324 : 509230104);
         canvas.item(entry.dish(), x + 0.5F, y + 0.5F, 16.0F, !entry.isReady());
         if (entry == this.picked || entry == pointed) {
            canvas.frame(x, y, 17.0F);
         }
      }

      int leafPages = Math.max(1, (list.size() + 12 - 1) / 12);
      if (leafPages > 1) {
         Font font = Minecraft.getInstance().font;
         String number = leaf.page() + 1 + "/" + leafPages;
         float wide = font.width(number) - 1.0F;
         float scale = Math.min(1.0F, 27.0F / wide);
         float high = (9.0F - 2.0F) * scale;
         canvas.text(number, 33.5F - wide * scale / 2.0F, 81.0F + (11.0F - high) / 2.0F, scale);
         int under = live ? this.footSide() : 0;
         canvas.arrow(7.0F, 81.0F, false, under < 0);
         canvas.arrow(48.0F, 81.0F, true, under > 0);
      }
   }

   private void drawDish(RecipeBook.Sheet canvas, RecipeBook.Entry entry, boolean live) {
      Font font = Minecraft.getInstance().font;
      float middle = 38.5F;
      List<RecipeBook.Drawn> laid = new ArrayList<>();
      canvas.item(entry.dish(), middle - 10.0F, 3.0F, 20.0F);
      laid.add(new RecipeBook.Drawn(middle - 10.0F, 3.0F, 20.0F, entry.dish(), -1));
      if (live && this.overDish) {
         canvas.frame(middle - 10.0F - 0.5F, 2.5F, 21.0F);
      }

      float line = 25.0F;
      if (this.nameFor != entry) {
         this.nameFor = entry;
         this.nameLines = font.split(entry.dish().getHoverName(), Math.round(2.0F * (72.0F - middle) - 6.0F));
      }

      List<FormattedCharSequence> name = this.nameLines;

      for (FormattedCharSequence text : name.subList(0, Math.min(2, name.size()))) {
         canvas.text(text, middle - font.width(text) / 2.0F, line);
         line += 9.0F;
      }

      if (entry.page().stars()) {
         this.drawStars(canvas, entry, middle, line);
         line += 9.0F;
      }

      float rowWide = 53.0F;
      canvas.rect(middle - rowWide / 2.0F, line + 0.5F, rowWide, 0.6F, 0.3F, 1079655448);
      int count = entry.ingredients().size();
      long second = Util.getMillis() / 1000L;
      float top = line + 3.0F;
      float footMiddle = 86.5F;
      float bottom = footMiddle - 6.0F;
      int rows = (count + 2) / 3;
      int overFoot = Math.max(0, Mth.floor((bottom - top + 18.0F - 17.0F) / 18.0F));
      boolean withFoot = rows <= overFoot || overFoot >= 2;
      int shown = withFoot ? Math.min(rows, overFoot) : Math.max(1, Math.min(rows, Mth.floor((93.0F - top + 18.0F - 17.0F) / 18.0F)));
      if (!Objects.equals(this.rowsFor, entry.page().key())) {
         if (this.picked != null && Objects.equals(this.rowsFor, this.picked.page().key())) {
            this.pickedRowFor = this.rowsFor;
            this.pickedRow = this.firstRow;
         }

         this.rowsFor = entry.page().key();
         this.firstRow = Objects.equals(this.pickedRowFor, this.rowsFor) ? this.pickedRow : 0;
      }

      this.firstRow = Clamp.clamp(this.firstRow, 0, rows - shown);
      if (shown < rows) {
         float high = shown * 18 - 1;
         float gripHigh = Math.max(6.0F, high * shown / rows);
         float gripTop = top + (high - gripHigh) * this.firstRow / (rows - shown);
         RecipeBook.Bar shownBar = new RecipeBook.Bar(rows, shown, this.firstRow, top, high, gripTop, gripHigh);
         if (live) {
            this.bar = shownBar;
         }

         canvas.rect(66.5F, top, 2.0F, high, 0.3F, 677002264);
         boolean lit = live && (this.gripHeld >= 0.0F || this.cursorX >= 72.0F && shownBar.onGrip(this.cursorX - 72.0F, this.cursorY));
         canvas.rect(66.5F, gripTop, 2.0F, gripHigh, 0.35000002F, lit ? -7710165 : -1601545685);
      } else if (live) {
         this.bar = null;
      }

      for (int i = this.firstRow * 3; i < Math.min(count, (this.firstRow + shown) * 3); i++) {
         int inRow = Math.min(3, count - i / 3 * 3);
         float x = middle - (inRow * 18 - 1) / 2.0F + i % 3 * 18;
         float y = top + (i / 3 - this.firstRow) * 18;
         ItemStack[] choices = RecipeParts.items(entry.ingredients().get(i));
         if (choices.length > 0) {
            canvas.rect(x, y, 17.0F, 17.0F, 0.3F, entry.found()[i] ? 1893771324 : 509230104);
            boolean pointed = live && this.hoveredDrawn != null && this.hoveredDrawn.ingredient() == i && this.drawnOf == entry;
            ItemStack choice = pointed ? this.drawnShown : choices[(int)(second % choices.length)];
            canvas.item(choice, x + 0.5F, y + 0.5F, 16.0F, !entry.found()[i]);
            if (pointed && this.drawnTarget != null) {
               canvas.frame(x, y, 17.0F);
            }

            laid.add(new RecipeBook.Drawn(x, y, 17.0F, choice, i));
         }
      }

      if (withFoot) {
         List<ItemStack> foot = entry.page().foot();
         FormattedCharSequence note = entry.page().note() == null ? null : entry.page().note().getVisualOrderText();
         float noteWide = note == null ? 0.0F : font.width(note) + 1.0F;
         float wide = foot.isEmpty() ? noteWide : (foot.size() - 1) * 15.0F + 12.0F + noteWide;
         float x = middle - wide / 2.0F;

         for (ItemStack small : foot) {
            canvas.item(small, x, bottom, 12.0F);
            laid.add(new RecipeBook.Drawn(x, bottom, 12.0F, small, -1));
            x += 15.0F;
         }

         if (note != null) {
            float noteX = foot.isEmpty() ? x : x - 15.0F + 12.0F + 1.0F;
            canvas.text(note, noteX, footMiddle - 9.0F / 2.0F + 1.0F);
         }
      }

      if (live) {
         this.drawn.clear();
         this.drawn.addAll(laid);
         this.drawnFor = entry;
      }
   }

   private void drawStars(RecipeBook.Sheet canvas, RecipeBook.Entry entry, float middle, float line) {
      Font font = Minecraft.getInstance().font;
      int open = PotLogic.openStars(entry.made());
      FormattedCharSequence bonus = Component.translatable("handson_delight.book.bonus", new Object[]{PotLogic.bonusPercent(open)}).getVisualOrderText();
      int size = 5;
      float starsWide = 3 * size + 2;
      float left = middle - (starsWide + 3.0F + font.width(bonus)) / 2.0F;

      for (int star = 0; star < 3; star++) {
         float x = left + star * (size + 1);
         int earning = star == open ? Math.round(PotLogic.nextStar(entry.made()) * size) : 0;

         for (int row = 0; row < size; row++) {
            int color = star < open ? -3110370 : (row >= size - earning ? -1865381346 : 811219992);

            for (int column = 0; column < size; column++) {
               if (PotBehavior.STAR[row].charAt(column) == '#') {
                  canvas.rect(x + column, line + 1.0F + row, 1.0F, 1.0F, 0.3F, color);
               }
            }
         }
      }

      canvas.text(bonus, left + starsWide + 3.0F, line);
   }

   private record Bar(int rows, int shown, int first, float top, float high, float gripTop, float gripHigh) {
      boolean onGrip(float x, float y) {
         return this.onTrack(x, y) && y >= this.gripTop - 1.0F && y < this.gripTop + this.gripHigh + 1.0F;
      }

      boolean onTrack(float x, float y) {
         return x >= 64.5F && x < 70.5F && y >= this.top && y < this.top + this.high;
      }

      int rowAt(float y) {
         float room = this.high - this.gripHigh;
         return room <= 0.0F ? 0 : Math.round((y - this.top) / room * (this.rows - this.shown));
      }
   }

   private record Drawn(float x, float y, float size, ItemStack stack, int ingredient) {
      boolean contains(float pointX, float pointY) {
         return pointX >= this.x && pointX < this.x + this.size && pointY >= this.y && pointY < this.y + this.size;
      }

      boolean sameSpot(RecipeBook.Drawn other) {
         return other.ingredient == this.ingredient && other.x == this.x && other.y == this.y;
      }
   }

   private record Entry(RecipeBook.Page page, boolean[] found, int missing, int made) {
      ItemStack dish() {
         return this.page.dish();
      }

      List<Ingredient> ingredients() {
         return this.page.ingredients();
      }

      boolean isReady() {
         return this.missing == 0;
      }
   }

   private record Ground(float u, float v, boolean mirrored, int tint) {
      static final RecipeBook.Ground PAGE = new RecipeBook.Ground(0.0F, 0.0F, false, 16777215);
      static final RecipeBook.Ground MIRRORED_PAGE = new RecipeBook.Ground(72.0F, 0.0F, true, 16777215);

      float u(float x) {
         return this.mirrored ? this.u - x : this.u + x;
      }

      int laid(int argb) {
         float alpha = (argb >>> 24) / 255.0F;
         int laid = -16777216;

         for (int shift = 16; shift >= 0; shift -= 8) {
            float shape = (argb >> shift & 0xFF) * (13620694 >> shift & 0xFF) / 65025.0F;
            float paper = (16182997 >> shift & 0xFF) / 255.0F;
            float tone = (this.tint >> shift & 0xFF) / 255.0F * (1.0F - alpha) + alpha * shape / paper;
            laid |= Math.min(255, Math.round(tone * 255.0F)) << shift;
         }

         return laid;
      }
   }

   private static final class Handoff {
      private final Vec3 where;
      private final float open;
      private final boolean wanted;
      private final float time;
      private final long since = Util.getMillis();
      private boolean taken;

      private Handoff(Vec3 where, float open, boolean wanted, float time) {
         this.where = where;
         this.open = open;
         this.wanted = wanted;
         this.time = time;
      }

      private boolean isStale() {
         return (float)(Util.getMillis() - this.since) > 1000.0F;
      }
   }

   private record Hold(int cornerX, int cornerY, float grabX, float grabY, float size, float x, float y) {
      boolean bySize() {
         return this.cornerX != 0;
      }
   }

   private record Leaf(List<RecipeBook.Entry> list, int page) {
   }

   record Page(Object key, ItemStack dish, List<Ingredient> ingredients, List<ItemStack> foot, Component note, boolean stars, String kind) {
      Page(Object key, ItemStack dish, List<Ingredient> ingredients, List<ItemStack> foot, Component note, boolean stars) {
         this(key, dish, ingredients, foot, note, stars, null);
      }
   }

   private final class Sheet {
      private final PoseStack poseStack;
      private final SceneBuffers buffers;
      private final TextureAtlasSprite white;
      private RecipeBook.Ground ground = RecipeBook.Ground.PAGE;

      Sheet(PoseStack poseStack, SceneBuffers buffers) {
         this.poseStack = poseStack;
         this.buffers = buffers;
         this.white = SceneDraw.blockSprite(RecipeBook.WHITE);
      }

      void paper(boolean mirrored) {
         VertexConsumer consumer = this.buffers.getBuffer(RenderTypes.text(RecipeBook.PAPER));
         this.quad(consumer, 0.0F, 0.0F, 72.0F, 96.0F, 0.0F, -1, mirrored ? 0.5625F : 0.0F, mirrored ? 0.0F : 0.5625F, 0.0F, 0.75F);
         this.ground = mirrored ? RecipeBook.Ground.MIRRORED_PAGE : RecipeBook.Ground.PAGE;
      }

      void rect(float x, float y, float width, float height, float lift, int argb) {
         if (argb >>> 24 == 255) {
            VertexConsumer consumer = this.buffers.getBuffer(RenderTypes.text(TextureAtlas.LOCATION_BLOCKS));
            this.quad(consumer, x, y, x + width, y + height, lift, argb, this.white.getU0(), this.white.getU1(), this.white.getV0(), this.white.getV1());
         } else {
            this.quad(
               this.buffers.getBuffer(RenderTypes.text(RecipeBook.PAPER)),
               x,
               y,
               x + width,
               y + height,
               lift,
               this.ground.laid(argb),
               this.ground.u(x) / 128.0F,
               this.ground.u(x + width) / 128.0F,
               (this.ground.v() + y) / 128.0F,
               (this.ground.v() + y + height) / 128.0F
            );
         }
      }

      private RecipeBook.Ground tabGround(float x, float high, int tint) {
         return new RecipeBook.Ground(8.0F - x, 8.0F + high, false, tint & 16777215);
      }

      void tab(float x, boolean chosen, boolean lit, ItemStack icon, float nod, boolean washed) {
         float high = chosen ? 14.0F : 11.0F;
         int paper = chosen ? -1 : (lit ? -1186608 : -2700884);
         float bottom = chosen ? 1.0F : 0.0F;
         float u0 = 0.0625F;
         float v0 = 0.0625F;
         this.quad(
            this.buffers.getBuffer(RenderTypes.text(RecipeBook.PAPER)),
            x,
            -high,
            x + 16.0F,
            bottom,
            chosen ? 0.05F : 0.0F,
            paper,
            u0,
            u0 + 0.125F,
            v0,
            v0 + (bottom + high) / 128.0F
         );
         RecipeBook.Ground page = this.ground;
         this.ground = this.tabGround(x, high, paper);
         if (washed) {
            this.rect(x + 1.0F, -high + 1.0F, 14.0F, high - 1.0F + bottom, 0.08F, 1893771324);
         }

         this.rect(x + 1.0F, -high, 14.0F, 1.0F, 0.1F, -1873134568);
         this.rect(x, -high + 1.0F, 1.0F, high - 1.0F, 0.1F, -1873134568);
         this.rect(x + 16.0F - 1.0F, -high + 1.0F, 1.0F, high - 1.0F, 0.1F, -1873134568);
         this.ground = page;
         if (!icon.isEmpty()) {
            this.item(icon, x + 2.5F, -high + 2.0F - nod, 11.0F, !chosen && !lit && !washed);
         }
      }

      void slip(float x, float wide, float high, boolean lit) {
         float u0 = 0.0625F;
         float v0 = 0.0625F;
         this.quad(
            this.buffers.getBuffer(RenderTypes.text(RecipeBook.PAPER)),
            x,
            -high,
            x + wide,
            1.0F,
            0.05F,
            lit ? -593694 : -1,
            u0,
            u0 + wide / 128.0F,
            v0,
            v0 + (high + 1.0F) / 128.0F
         );
         RecipeBook.Ground page = this.ground;
         this.ground = this.tabGround(x, high, lit ? -593694 : -1);
         this.rect(x + 1.0F, -high, wide - 2.0F, 1.0F, 0.1F, -1873134568);
         this.rect(x, -high + 1.0F, 1.0F, high - 1.0F, 0.1F, -1873134568);
         this.rect(x + wide - 1.0F, -high + 1.0F, 1.0F, high - 1.0F, 0.1F, -1873134568);
         this.ground = page;
      }

      void magnifier(float x, float y) {
         this.rect(x + 1.0F, y, 3.0F, 1.0F, 1.9F, -11914216);
         this.rect(x + 1.0F, y + 4.0F, 3.0F, 1.0F, 1.9F, -11914216);
         this.rect(x, y + 1.0F, 1.0F, 3.0F, 1.9F, -11914216);
         this.rect(x + 4.0F, y + 1.0F, 1.0F, 3.0F, 1.9F, -11914216);
         this.rect(x + 4.0F, y + 4.0F, 1.0F, 1.0F, 1.9F, -11914216);
         this.rect(x + 5.0F, y + 5.0F, 2.0F, 1.0F, 1.9F, -11914216);
         this.rect(x + 6.0F, y + 6.0F, 1.0F, 1.0F, 1.9F, -11914216);
      }

      void ribbon(boolean lit) {
         float u = (lit ? 88.0F : 80.0F) / 128.0F;
         this.quad(this.buffers.getBuffer(RenderTypes.text(RecipeBook.PAPER)), 62.0F, 0.0F, 68.0F, 13.0F, 1.9F, -1, u, u + 0.046875F, 0.0F, 0.1015625F);
      }

      void frame(float x, float y, float size) {
         this.rect(x, y, size, 1.0F, 1.9F, -7710165);
         this.rect(x, y + size - 1.0F, size, 1.0F, 1.9F, -7710165);
         this.rect(x, y, 1.0F, size, 1.9F, -7710165);
         this.rect(x + size - 1.0F, y, 1.0F, size, 1.9F, -7710165);
      }

      void arrowTab(float x, boolean next, boolean live, boolean over, float nudge) {
         float high = 11.0F;
         int paper = !live ? -3556194 : (over ? -1186608 : -2700884);
         float u0 = 0.0625F;
         float v0 = 0.0625F;
         this.quad(
            this.buffers.getBuffer(RenderTypes.text(RecipeBook.PAPER)), x, -high, x + 9.0F, 0.0F, 0.0F, paper, u0, u0 + 0.0703125F, v0, v0 + high / 128.0F
         );
         RecipeBook.Ground page = this.ground;
         this.ground = this.tabGround(x, high, paper);
         this.rect(x + 1.0F, -high, 7.0F, 1.0F, 0.1F, -1873134568);
         this.rect(x, -high + 1.0F, 1.0F, high - 1.0F, 0.1F, -1873134568);
         this.rect(x + 9.0F - 1.0F, -high + 1.0F, 1.0F, high - 1.0F, 0.1F, -1873134568);
         int colour = !live ? 1347040280 : (over ? -7710165 : -11914216);
         float left = x + 2.5F + (next ? nudge : -nudge);
         float top = -high + (high - 7.0F) / 2.0F;
         int middle = 3;

         for (int row = 0; row < 7; row++) {
            int wide = 4 - Math.abs(row - middle);
            this.rect(next ? left : left + 4.0F - wide, top + row, wide, 1.0F, 0.15F, colour);
         }

         this.ground = page;
      }

      void arrow(float x, float y, boolean next, boolean over) {
         int colour = over ? -7710165 : -11914216;
         int middle = 5;

         for (int row = 0; row < 11; row++) {
            int off = Math.abs(row - middle);
            float from = off <= 1 ? 1.0F : 5.0F;
            float to = 11 - off;
            if (to > from) {
               float left = next ? x + from : x + 12.0F - to;
               this.rect(left, y + row, to - from, 1.0F, 0.3F, colour);
            }
         }
      }

      private void quad(VertexConsumer consumer, float x0, float y0, float x1, float y1, float lift, int argb, float u0, float u1, float v0, float v1) {
         Matrix4f matrix = this.poseStack.last().pose();
         int a = argb >>> 24;
         int r = argb >> 16 & 0xFF;
         int g = argb >> 8 & 0xFF;
         int b = argb & 0xFF;
         consumer.addVertex(matrix, x0, y0, lift).setColor(r, g, b, a).setUv(u0, v0).setLight(RecipeBook.this.shade);
         consumer.addVertex(matrix, x0, y1, lift).setColor(r, g, b, a).setUv(u0, v1).setLight(RecipeBook.this.shade);
         consumer.addVertex(matrix, x1, y1, lift).setColor(r, g, b, a).setUv(u1, v1).setLight(RecipeBook.this.shade);
         consumer.addVertex(matrix, x1, y0, lift).setColor(r, g, b, a).setUv(u1, v0).setLight(RecipeBook.this.shade);
      }

      void item(ItemStack stack, float x, float y, float size) {
         this.item(stack, x, y, size, false);
      }

      void item(ItemStack stack, float x, float y, float size, boolean faded) {
         this.poseStack.pushPose();
         this.poseStack.translate(x + size / 2.0F, y + size / 2.0F, 1.2F);
         boolean blockLight = SceneDraw.itemState(stack, ItemDisplayContext.GUI, RecipeBook.this.station.level(), 0).usesBlockLight();
         Matrix3f facing = new Matrix3f(this.poseStack.last().normal());
         this.poseStack.scale(size, -size, blockLight ? 0.5F : 8.0F);
         this.poseStack.last().normal().set(facing);
         SceneBuffers lit = IconLight.of(this.buffers, facing, blockLight);
         SceneDraw.item(
            stack,
            ItemDisplayContext.GUI,
            RecipeBook.this.shade,
            OverlayTexture.NO_OVERLAY,
            this.poseStack,
            faded ? StationsClient.tinted(lit, -4806765) : lit,
            RecipeBook.this.station.level(),
            0
         );
         this.poseStack.popPose();
      }

      void text(String text, float x, float y) {
         this.text(Component.literal(text).getVisualOrderText(), x, y);
      }

      void text(String text, float x, float y, float scale) {
         PoseStack at = new PoseStack();
         at.last().pose().set(this.poseStack.last().pose()).translate(x, y, 1.2F).scale(scale, scale, 1.0F);
         this.buffers
            .submits()
            .submitText(at, 0.0F, 0.0F, Component.literal(text).getVisualOrderText(), false, DisplayMode.NORMAL, RecipeBook.this.shade, -11914216, 0, 0);
      }

      void text(FormattedCharSequence text, float x, float y) {
         PoseStack at = new PoseStack();
         at.last().pose().set(this.poseStack.last().pose()).translate(0.0F, 0.0F, 1.2F);
         this.buffers.submits().submitText(at, x, y, text, false, DisplayMode.NORMAL, RecipeBook.this.shade, -11914216, 0, 0);
      }
   }

   interface Source {
      List<RecipeBook.Page> pages(StationView var1);

      List<ItemStack> inStation(StationView var1);

      default ItemStack asIngredient(StationView view, ItemStack stack) {
         return stack;
      }

      default void picked(StationView view, RecipeBook.Page page) {
      }

      default Object current(StationView view) {
         return null;
      }

      default List<RecipeBook.Tab> tabs(StationView view) {
         return List.of();
      }

      default String memory() {
         return "";
      }

      default boolean fits(StationView view, Object key) {
         Object current = this.current(view);
         return current == null || current.equals(key);
      }
   }

   record Tab(String kind, ItemStack icon, Component name) {
   }
}
