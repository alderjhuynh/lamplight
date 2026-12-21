package com.aura.lamplight.ambrosia.stations.api.client.book;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.aura.lamplight.ambrosia.stations.api.client.StationsClient;
import com.aura.lamplight.ambrosia.stations.api.client.NodePainter;
import com.aura.lamplight.ambrosia.stations.api.client.NodeView;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.api.client.StationBehavior;
import com.aura.lamplight.ambrosia.stations.api.client.StationView;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.scene.Transform;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.book.BookMath;
import com.aura.lamplight.ambrosia.stations.impl.client.book.BookMemory;
import com.aura.lamplight.ambrosia.stations.impl.client.book.BookModel;
import com.aura.lamplight.ambrosia.stations.impl.client.book.IconLight;
import com.aura.lamplight.ambrosia.stations.impl.client.book.SceneText;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneDraw;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.util.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class Book implements NodePainter {
   private static final Identifier WHITE = Identifier.fromNamespaceAndPath("lamplight", "block/white");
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
   private static final float OPEN_TIME = 0.3F;
   private static final float OPEN_FROM = 0.98F;
   private static final float APPEAR_FROM = 0.25F;
   private static final float SPECK = 0.08F;
   private static final float FLIP_TIME = 0.4F;
   private static final float GROWN = 0.14F;
   private static final float GROW_TIME = 0.1F;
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
   private static final int LINES_PER_PAGE = 8;
   private static final float LINE_PITCH = 9.0F;
   private static final float LINE_LEFT = 4.0F;
   private static final float LINE_RIGHT = 65.0F;
   private static final float LINE_ICON = 7.0F;
   private static final float LINE_TEXT = 0.55F;
   private static final int FAINT = -6650778;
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
   private static final int WELL_READY = 1614641221;
   private static final int WELL_PICKED = -7710165;
   private static final int FADED = 1442840575;
   private static final int UNKNOWN = -16777216;
   private static final int RULE = 1079655448;
   private static final float PAPER_SIZE = 128.0F;
   private static final float PAPER_U1 = 0.5625F;
   private static final float PAPER_V1 = 0.75F;
   private static final float RIBBON_U = 80.0F;
   private static final float RIBBON_LIT_U = 88.0F;
   private static final float TAB_PAPER_U = 8.0F;
   private static final float TAB_PAPER_V = 8.0F;
   private static final float REFRESH_TIME = 0.25F;
   private static final float CLOSED_SIZE = 0.62F;
   private static final float CLOSED_TURN = (float) (Math.PI / 2);
   private static final float CLOSED_SHIFT = 0.1875F;
   private static final float TABS_X = 2.0F;
   private static final float TAB_WIDE = 13.0F;
   private static final float TAB_PITCH = 14.0F;
   private static final float TAB_HIGH = 14.0F;
   private static final float TAB_DROP = 3.0F;
   private static final float TAB_ICON = 11.0F;
   private static final int TABS_FULL = 5;
   private static final float TAB_WIDE_NARROW = 11.0F;
   private static final float TAB_ICON_NARROW = 9.0F;
   private static final int TAB_EDGE = -1873134568;
   private static final float FILTER_X = 6.0F;
   private static final float SEARCH_X = 21.0F;
   private static final float SLIP_HIGH = 11.0F;
   private static final float SLIP_TEXT_X = 11.0F;
   private static final int QUERY_MOST = 50;
   private static final float CARET_BLINK = 0.5F;
   private static final float NOD_TIME = 0.8F;
   private static final float NOD_HEIGHT = 2.0F;
   private static final int FRESH = -4901077;
   private static final int CARD = 375012376;
   private static final float TAB_MARGIN = 1.0F;
   private static final int RIBBON_X = 62;
   private static final int RIBBON_WIDTH = 6;
   private static final int RIBBON_HEIGHT = 13;
   private static final int FOLD = 677002264;
   private static final int FOLD_WIDTH = 5;
   private static final float SPREAD_REACH = 4.0F;
   private static final float RIGHT_MIDDLE = 38.5F;
   private static final float FOOT_SIZE = 12.0F;
   private static final float FOOT_PITCH = 15.0F;
   private static final float DISH_SIZE = 16.0F;
   private static final float DISH_Y = 2.0F;
   private static final float NAME_Y = 20.0F;
   private static final float LONG_NAME_SCALE = 0.72F;
   private static final int LONG_NAME_LINES = 3;
   private static final float INGREDIENTS_GAP = 3.0F;
   private static final int RECENT_MOST = 24;
   private static final float RIBBON_REACH = 2.0F;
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
   private static final String[] PLACE_KEYS = new String[]{"book.size", "book.x", "book.y"};
   private static float[] kept;
   private BookModel model;
   private float shownSize;
   private float shownX;
   private float shownY;
   private Vector3f pointer;
   private Book.Hold hold;
   private float held;
   private float riseX;
   private float riseY;
   private final Vector3f moved = new Vector3f();
   private List<Book.Entry> entries = List.of();
   private boolean wanted;
   private float open;
   private float flip = 1.0F;
   private int flipWay = 1;
   private float flipTime = 0.4F;
   private float lastTurn = -10.0F;
   private long lastTurnSound;
   private Book.Leaf flipFrom;
   private int leafing;
   private float leafSince;
   private int leafDone;
   private int page;
   private Book.Entry picked;
   private Book.Entry hovered;
   private Book.Entry previewed;
   private Book.Spot hoveredSpot;
   private ItemStack spotShown = ItemStack.EMPTY;
   private Book.Entry spotFor;
   private BookPage spotTarget;
   private boolean overDish;
   private Object growFor;
   private float grow;
   private Map<Object, BookPage> allPages = Map.of();
   private Map<Item, List<BookPage>> makes = Map.of();
   private int readFrom;
   private List<BookPage> readPages;
   private Component tip;
   private String query = "";
   private boolean typing;
   private float typingFrom;
   private boolean overSearch;
   private boolean overSlip;
   private float switchNodFrom = -10.0F;
   private boolean emptiedBySwitch;
   private static final Map<String, Integer> PAGES = new HashMap<>();
   private static final Map<String, Object> PICKS = new HashMap<>();
   private Object hoverPlace;
   private Object hoverKey;
   private Object openPlace;
   private int pageBeforeOpen;
   private boolean overFilter;
   private final Set<Object> fresh = new HashSet<>();
   private Set<String> newKinds = Set.of();
   private float nodFrom = -10.0F;
   private List<BookTab> tabs = List.of();
   private String tab;
   private String chosenTab;
   private boolean tabRemembered;
   private BookTab hoveredTab;
   private float refresh;
   private float reach;
   private float time;
   private int shade = 15728880;
   private Book.Entry nameFor;
   private float nameScale = 1.0F;
   private List<FormattedCharSequence> nameLines = List.of();
   private float cursorX = -1.0F;
   private float cursorY = -1.0F;
   private Component pageTip;
   private ItemStack pageTipItem = ItemStack.EMPTY;
   private Object pageIcon;
   private Component drawingTip;
   private ItemStack drawingTipItem = ItemStack.EMPTY;
   private Object drawingIcon;
   private Object drawingLink;
   private Object pageLink;
   private ItemStack tipItem = ItemStack.EMPTY;
   private StationView station;
   private static Book.Handoff handoff;
   private Book.Handoff leaving;
   private Vector3f arrivingFrom;
   private float arrivingLeft = 1.0F;
   private boolean arrivingHeld;
   private final BookSource source;
   private final BookStyle style;
   private Book.Rest rest;
   private boolean restRead;
   private float lie;
   private boolean wasVisible;
   private static final float LIE_TIME = 0.22F;
   private static final float LIE_OVERLAP = 0.3F;
   private static Book worked;
   private boolean pointerHeld;

   private boolean keptOpen() {
      String kept = BookMemory.get(this.source.memory() + ".open");
      return this.source.openByDefault() ? !"false".equals(kept) : "true".equals(kept);
   }

   private void keepOpen(boolean value) {
      String kept = this.source.openByDefault() ? (value ? null : "false") : (value ? "true" : null);
      BookMemory.put(this.source.memory() + ".open", kept);
   }

   private boolean shown() {
      return this.source.shown();
   }

   public Book(BookSource source) {
      this(source, BookStyle.DEFAULT);
   }

   public Book(BookSource source, BookStyle style) {
      this.source = Objects.requireNonNull(source, "source");
      this.style = Objects.requireNonNull(style, "style");
      float[] place = this.placeKept();
      this.shownSize = place[0];
      this.shownX = place[1];
      this.shownY = place[2];
   }

   private float[] placeKept() {
      return this.style.movable() ? kept() : new float[]{1.0F, 0.0F, 0.0F};
   }

   private static float[] kept() {
      if (kept == null) {
         kept = new float[]{Clamp.clamp(number(PLACE_KEYS[0], 1.0F), 0.75F, 1.6F), number(PLACE_KEYS[1], 0.0F), number(PLACE_KEYS[2], 0.0F)};
      }

      return kept;
   }

   private static float number(String key, float fallback) {
      String value = BookMemory.get(key);
      if (value == null) {
         return fallback;
      }

      try {
         float number = Float.parseFloat(value);
         return Float.isFinite(number) ? number : fallback;
      } catch (NumberFormatException exception) {
         return fallback;
      }
   }

   private static void keep(float size, float x, float y) {
      float[] place = kept();
      place[0] = size;
      place[1] = x;
      place[2] = y;
      boolean usual = Math.abs(size - 1.0F) < 0.005F && Math.abs(x) < 0.005F && Math.abs(y) < 0.005F;

      for (int i = 0; i < PLACE_KEYS.length; i++) {
         BookMemory.put(PLACE_KEYS[i], usual ? null : Float.toString(place[i]));
      }
   }

   public static boolean typing() {
      Book book = worked;
      return book != null && book.typing && book.wanted && book.station != null && isWorkedAt(book.station);
   }

   public static ItemStack hoveredStack() {
      Book book = worked;
      if (book == null || !book.wanted || book.station == null || !isWorkedAt(book.station)) {
         return ItemStack.EMPTY;
      }

      if (book.hoveredSpot != null) {
         return book.spotShown;
      }

      if (book.hovered != null) {
         return book.hovered.dish();
      }

      Book.Entry shown = book.rightShown();
      return book.overDish && shown != null ? shown.dish() : ItemStack.EMPTY;
   }

   private Book.Entry rightShown() {
      return this.hovered != null ? this.hovered : (this.previewed != null ? this.previewed : this.picked);
   }

   public boolean isOpen() {
      return this.wanted;
   }

   public void opened(StationView view) {
      if (!this.wanted && this.keptOpen() && this.shown()) {
         this.toggle(view);
      }
   }

   public void toggle(StationView view) {
      this.station = view;
      this.wanted = !this.wanted;
      if (this.wanted) {
         this.opening();
         this.read(view, true);
         this.restore(view);
      } else {
         this.openPlace = null;
         this.leafing = 0;
         this.endSearch();
         this.sound(SoundEvents.BOOK_PUT, 1.0F, 0.5F);
      }
   }

   private String memoryKey() {
      return this.source.memory() + "/" + (this.tab == null ? "" : this.tab);
   }

   private void rememberPage() {
      if (this.openPlace == null && !this.searching()) {
         PAGES.put(this.memoryKey(), this.page);
      }
   }

   private void restore(StationView view) {
      this.previewed = null;
      Object current = this.source.current(view);
      Book.Entry now = current == null ? null : this.listedVariant(current);
      if (now != null) {
         this.picked = now;
         this.page = this.placeIndex(now) / this.perPage();
      } else {
         Object keptPick = PICKS.get(this.memoryKey());
         Book.Entry pick = keptPick == null ? null : this.listedVariant(keptPick);
         this.picked = pick != null ? pick : (this.entries.isEmpty() ? null : this.entries.get(0));
         Integer keptPage = PAGES.get(this.memoryKey());
         this.page = Clamp.clamp(keptPage != null ? keptPage : (pick != null ? this.placeIndex(pick) / this.perPage() : 0), 0, this.pages() - 1);
      }
   }

   private Book.Entry listedVariant(Object key) {
      for (Book.Entry place : this.entries) {
         for (Book.Entry variant : place.variants()) {
            if (variant.page().key().equals(key)) {
               return variant;
            }
         }
      }

      return null;
   }

   private void sound(SoundEvent sound, float pitch, float volume) {
      float loud = volume * (float)Clamp.clamp(this.style.volume().getAsDouble(), 0.0, 1.0);
      if (loud > 0.0F) {
         Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, loud));
      }
   }

   private void opening() {
      this.openPlace = null;
      this.fresh.clear();
      this.nodFrom = this.time;
   }

   private int placeIndex(Book.Entry variant) {
      for (int i = 0; i < this.entries.size(); i++) {
         if (this.entries.get(i).variants().contains(variant)) {
            return i;
         }
      }

      return 0;
   }

   public void shut(StationView view) {
      if (this.hold != null) {
         this.letGo();
      }

      this.endSearch();
      Optional<NodeView> node = view.node(this.style.node());
      if (StationsClient.goingOver() < 1.0F && node.isPresent() && node.get().isVisible()) {
         this.passOn(node.get());
      } else {
         this.arrivingFrom = null;
         this.arrivingHeld = false;
         this.wanted = false;
      }
   }

   private static float appear(StationView view) {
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

      this.leaving = new Book.Handoff(node.worldPosition(), this.open, this.wanted, this.time);
      handoff = this.leaving;
   }

   private void arrive(StationView view, NodeView node, Book.Handoff passing) {
      handoff = null;
      passing.taken = true;
      this.station = view;
      this.arrivingHeld = false;
      this.wanted = passing.wanted;
      this.open = passing.open;
      this.time = passing.time;
      if (this.wanted) {
         this.opening();
         this.read(view, true);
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

   private static boolean isWorkedAt(StationView view) {
      return StationsClient.focusedStation().map(focused -> focused.pos().equals(view.pos())).orElse(false);
   }

   private void turnSound() {
      this.turnSound(false);
   }

   private void turnSound(boolean quick) {
      long now = Util.getMillis();
      if (!quick || now - this.lastTurnSound >= 80L) {
         this.lastTurnSound = now;
         this.sound(SoundEvents.BOOK_PAGE_TURN, 1.0F, quick ? 0.35F : 0.6F);
      }
   }

   private void read(StationView view, boolean resort) {
      List<BookPage> all = this.source.pages(view);
      List<ItemStack> pool = this.pool(view);
      boolean filtering = this.source.hasFilter() && this.source.filtering();
      if (!this.tabRemembered) {
         this.tabRemembered = true;
         this.chosenTab = BookMemory.get(this.source.memory() + ".tab");
      }

      int from = this.signature(pool, filtering) * 31 + this.query.hashCode();
      if (resort || all != this.readPages || from != this.readFrom) {
         this.readPages = all;
         this.readFrom = from;
         List<String> recent = this.recent();
         Map<Object, BookPage> byKey = new HashMap<>();
         Map<Item, List<BookPage>> making = new HashMap<>();
         Set<String> kinds = new HashSet<>();
         boolean anyRecent = false;

         for (BookPage page : all) {
            byKey.put(page.key(), page);
            making.computeIfAbsent(page.result().getItem(), item -> new ArrayList<>()).add(page);
            if (page.kind() != null) {
               kinds.add(page.kind());
            }

            anyRecent |= recent.contains(page.key().toString());
         }

         boolean hasRecent = anyRecent;
         List<BookTab> offered = this.source
            .tabs(view)
            .stream()
            .filter(it -> it.kind() == null || ("#recent".equals(it.kind()) ? hasRecent : kinds.contains(it.kind())))
            .toList();
         this.tabs = offered.size() > 2 ? offered : List.of();
         this.tab = this.tabs.stream().anyMatch(it -> Objects.equals(it.kind(), this.chosenTab)) ? this.chosenTab : null;
         boolean searched = !this.query.isBlank();
         boolean lately = !searched && "#recent".equals(this.tab);
         Map<Object, List<Book.Entry>> places = new LinkedHashMap<>();
         Set<String> unseen = new HashSet<>();
         Set<Object> newKeys = new HashSet<>();
         int inTab = 0;

         for (BookPage page : all) {
            if (this.source.isNew(page)) {
               unseen.add("");
               newKeys.add(page.key());
               if (page.kind() != null) {
                  unseen.add(page.kind());
               }
            }

            if (searched
               ? BookMath.matches(this.query, page.result().getHoverName().getString(), page.key().toString())
               : (lately ? recent.contains(page.key().toString()) : this.tab == null || this.tab.equals(page.kind()))) {
               inTab++;
               Book.Entry entry = entry(page, pool);
               if (!filtering || entry.isReady()) {
                  places.computeIfAbsent(lately ? page.key() : page.place(), key -> new ArrayList<>()).add(entry);
               }
            }
         }

         if (!unseen.equals(this.newKinds)) {
            if (!unseen.isEmpty() && !this.newKinds.containsAll(unseen)) {
               this.nodFrom = this.time;
            }

            this.newKinds = unseen;
         }

         List<Book.Entry> found = new ArrayList<>();
         Comparator<Book.Entry> byName = Comparator.comparing(Book.Entry::name);

         for (List<Book.Entry> variants : places.values()) {
            variants.sort(Comparator.comparingInt(Book.Entry::missing).thenComparing(byName));
            List<Book.Entry> shared = List.copyOf(variants);

            for (Book.Entry variant : shared) {
               variant.variants = shared;
            }

            found.add(shared.get(0));
         }

         if (lately) {
            found.sort(Comparator.comparingInt(entry -> recent.indexOf(entry.page().key().toString())));
         } else {
            Comparator<Book.Entry> bands = Comparator.comparingInt(entry -> this.band(entry, newKeys));
            found.sort(this.source.sorted() ? bands.thenComparing(byName) : bands);
         }

         if (!resort && this.cursorX >= 0.0F && !this.entries.isEmpty()) {
            Map<Object, Integer> before = new HashMap<>();

            for (int i = 0; i < this.entries.size(); i++) {
               before.putIfAbsent(this.entries.get(i).page().place(), i);
            }

            found.sort(Comparator.comparingInt(entry -> before.getOrDefault(entry.page().place(), Integer.MAX_VALUE)));
         }

         this.entries = found;
         this.allPages = byKey;
         this.makes = making;
         if (this.picked != null) {
            Object kept = this.picked.page().key();
            Book.Entry listed = this.listedVariant(kept);
            BookPage page = byKey.get(kept);
            this.picked = listed != null ? listed : (page != null ? entry(page, pool) : null);
         }

         if (this.source.followsCurrent() && (this.picked == null || this.listedVariant(this.picked.page().key()) == null)) {
            Object current = this.source.current(view);
            Book.Entry now = current == null ? null : this.listedVariant(current);
            if (now != null) {
               this.picked = now;
            }
         }

         if (this.previewed != null) {
            this.previewed = this.listedVariant(this.previewed.page().key());
         }

         if (this.openPlace != null && this.opened() == null) {
            this.closePlace();
         }

         this.page = Math.min(this.page, this.pages() - 1);
         boolean emptied = filtering && found.isEmpty() && inTab > 0;
         if (emptied && !this.emptiedBySwitch) {
            this.switchNodFrom = this.time;
         }

         this.emptiedBySwitch = emptied;
      }
   }

   private int band(Book.Entry place, Set<Object> newKeys) {
      for (Book.Entry variant : place.variants()) {
         if (newKeys.contains(variant.page().key()) || this.fresh.contains(variant.page().key())) {
            return 0;
         }
      }

      return place.anyReady() ? 1 : 2;
   }

   private int signature(List<ItemStack> pool, boolean filtering) {
      int signature = Boolean.hashCode(filtering) * 31 + Objects.hashCode(this.chosenTab);

      for (ItemStack stack : pool) {
         signature = signature * 31 + System.identityHashCode(stack.getItem());
         signature = signature * 31 + stack.getCount();
         signature = signature * 31 + stack.getComponentsPatch().hashCode();
      }

      return signature;
   }

   private List<String> recent() {
      String kept = BookMemory.get(this.source.memory() + ".recent");
      return kept != null && !kept.isEmpty() ? List.of(kept.split(",")) : List.of();
   }

   private void made(BookPage page) {
      List<String> recent = new ArrayList<>(this.recent());
      String key = page.key().toString();
      recent.remove(key);
      recent.add(0, key);

      while (recent.size() > 24) {
         recent.remove(recent.size() - 1);
      }

      BookMemory.put(this.source.memory() + ".recent", String.join(",", recent));
      this.readPages = null;
   }

   private Book.Entry opened() {
      if (this.openPlace == null) {
         return null;
      }

      for (Book.Entry entry : this.entries) {
         if (entry.page().place().equals(this.openPlace)) {
            return entry;
         }
      }

      return null;
   }

   private List<Book.Entry> listed() {
      Book.Entry place = this.opened();
      return place == null ? this.entries : place.variants();
   }

   private void openPlace(Book.Entry place) {
      this.flipFrom = this.leafNow();
      this.openPlace = place.page().place();
      this.pageBeforeOpen = this.page;
      this.page = 0;
      this.startFlip(1, false);
   }

   private void closePlace() {
      if (this.openPlace != null) {
         this.flipFrom = this.leafNow();
         this.openPlace = null;
         this.page = Math.min(this.pageBeforeOpen, this.pages() - 1);
         this.startFlip(-1, false);
      }
   }

   private Book.Leaf leafNow() {
      return new Book.Leaf(this.listed(), this.page, this.opened() != null);
   }

   private void startFlip(int way, boolean quick) {
      this.flip = 0.0F;
      this.flipWay = way > 0 ? 1 : -1;
      this.flipTime = quick ? 0.16F : 0.4F;
      this.previewed = null;
      this.turnSound(quick);
   }

   private Book.Entry shownAt(Book.Entry place) {
      List<Book.Entry> variants = place.variants();
      if (variants.size() == 1) {
         return place;
      }

      if (place.page().place().equals(this.hoverPlace)) {
         for (Book.Entry variant : variants) {
            if (variant.page().key().equals(this.hoverKey)) {
               return variant;
            }
         }
      }

      int ready = (int)variants.stream().filter(Book.Entry::isReady).count();
      int choices = ready > 0 ? ready : variants.size();
      return variants.get((int)(Util.getMillis() / 1500L % choices));
   }

   private List<ItemStack> pool(StationView view) {
      List<ItemStack> pool = new ArrayList<>();
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null) {
         for (int i = 0; i < 36; i++) {
            pool.add(player.getInventory().getItem(i));
         }

         pool.add(player.containerMenu.getCarried());
      }

      pool.addAll(this.source.inStation(view));
      pool.removeIf(ItemStack::isEmpty);
      return pool;
   }

   private static Book.Entry entry(BookPage page, List<ItemStack> pool) {
      int[] left = pool.stream().mapToInt(ItemStack::getCount).toArray();
      List<Ingredient> ingredients = page.ingredients();
      boolean[] found = new boolean[ingredients.size()];
      int missing = 0;

      for (int i = 0; i < found.length; i++) {
         if (ingredients.get(i).isEmpty()) {
            found[i] = true;
         } else {
            for (int stack = 0; stack < left.length && !found[i]; stack++) {
               if (left[stack] > 0 && ingredients.get(i).test(pool.get(stack))) {
                  left[stack]--;
                  found[i] = true;
               }
            }

            missing += found[i] ? 0 : 1;
         }
      }

      return new Book.Entry(page, found, missing);
   }

   private int pages() {
      return Math.max(1, (this.listed().size() + this.perPage() - 1) / this.perPage());
   }

   public void frame(StationView view, float dt) {
      this.station = view;
      if (isWorkedAt(view)) {
         worked = this;
      }

      NodeView node = view.node(this.style.node()).orElse(null);
      if (node != null) {
         if (!this.shown()) {
            node.setVisible(false);
         } else {
            Book.Handoff passing = handoff;
            if (this.leaving != null) {
               if (this.leaving.taken || this.leaving.isStale()) {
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

            float flight = StationsClient.goingOver();
            if (this.arrivingFrom != null && !this.arrivingHeld && this.leaving == null && flight < 1.0F && !isWorkedAt(view)) {
               this.passOn(node);
            }

            if (this.arrivingFrom != null && !this.arrivingHeld && (flight >= 1.0F || !isWorkedAt(view))) {
               this.arrivingFrom = null;
            }

            float appear = appear(view);
            if (!this.restRead) {
               this.restRead = true;
               this.rest = readRest(node);
            }

            node.setVisible((view.isFocused() || this.leaving != null || this.arrivingFrom != null || isWorkedAt(view)) && appear > 0.08F);
            if (node.isVisible() && !this.wasVisible && this.rest != null) {
               this.lie = 1.0F;
            }

            this.wasVisible = node.isVisible();
            if (!node.isVisible() && this.leaving == null) {
               this.open = 0.0F;
            }

            this.time += dt;
            boolean opening = node.isVisible() && this.wanted && appear >= 0.98F && (this.rest == null || this.lie <= 0.3F);
            if (this.rest != null) {
               float down = !this.wanted && this.open <= 0.3F ? 1.0F : 0.0F;
               this.lie = Clamp.clamp(this.lie + Math.signum(down - this.lie) * dt / 0.22F, 0.0F, 1.0F);
            }

            if (opening && this.open <= 0.0F) {
               this.turnSound();
            }

            this.open = Clamp.clamp(this.open + (opening ? dt : -dt) / 0.3F, 0.0F, 1.0F);
            this.flip = Math.min(1.0F, this.flip + dt / this.flipTime);
            float eased = this.eased();
            this.reach = Mth.lerp(Math.min(1.0F, dt * 12.0F), this.reach, node.isHovered() && !this.wanted ? 1.0F : 0.0F);
            float lying = this.lie * this.lie * (3.0F - 2.0F * this.lie);
            float hanging = 1.0F - lying;
            this.place(view, node, dt, appear >= 1.0F && this.arrivingFrom == null && lying <= 0.0F);
            float hangScale = Mth.lerp(eased, 0.62F * (1.0F + 0.08F * this.reach), 1.0F) * this.drawnSize();
            float lieScale = this.rest == null ? hangScale : this.rest.scale() * (1.0F + 0.15F * this.reach);
            node.scaleTo(Mth.lerp(lying, hangScale, lieScale) * appear, 0.0F);
            float bob = Mth.sin(this.time * 1.3F) * 0.14F * hanging;
            Vector3f shift = onScene(node, this.shownX, this.shownY).mul(hanging);
            Quaternionf turn = this.facing(view, node, shift);
            if (this.arrivingFrom != null) {
               float left = this.arrivingHeld ? 1.0F : 1.0F - flight;
               this.arrivingLeft = left;
               this.moved.set(this.arrivingFrom).mul(left).add(shift.x * (1.0F - left), shift.y * (1.0F - left) + bob, shift.z * (1.0F - left));
            } else if (this.rest != null) {
               this.moved.set(this.rest.offset()).mul(lying).add(shift.x, shift.y + bob, shift.z);
            } else {
               this.moved.set(shift.x, shift.y + bob, shift.z);
            }

            node.moveTo(this.moved.x, this.moved.y, this.moved.z, 0.0F);
            float swayX = Mth.sin(this.time * 0.9F) * 1.2F;
            float swayY = Mth.cos(this.time * 0.7F) * 1.5F;
            turn.mul(Transform.toQuaternion(new Vector3f(swayX - this.riseY * 5.0F, swayY, this.riseX * 5.0F), new Quaternionf()));
            Vector3f angles = turn.getEulerAnglesYXZ(new Vector3f()).mul(180.0F / (float)Math.PI);
            if (this.rest != null) {
               node.rotateTo(
                  Mth.lerp(lying, angles.x, this.rest.turn().x),
                  Mth.lerp(lying, angles.y, this.rest.turn().y),
                  Mth.lerp(lying, angles.z, this.rest.turn().z),
                  0.0F
               );
            } else {
               node.rotateTo(angles.x, angles.y, angles.z, 0.0F);
            }

            this.refresh -= dt;
            if (this.refresh <= 0.0F && this.wanted) {
               this.refresh = 0.25F;
               this.read(view, false);
            }

            this.follow(view, node);
            Object pointing = this.pointedIcon();
            if (!Objects.equals(pointing, this.growFor)) {
               this.growFor = pointing;
               this.grow = 0.0F;
            }

            this.grow = Math.min(1.0F, this.grow + dt / 0.1F);
            this.leaf();
            if (this.wanted && this.open >= 1.0F && this.flip >= 1.0F) {
               this.seeShown();
            }

            Component wantedTip = (Component)(this.hoveredTab != null
               ? this.hoveredTab.name()
               : (
                  this.overFilter
                     ? Component.translatable(this.source.filtering() ? "gui.recipebook.toggleRecipes.craftable" : "gui.recipebook.toggleRecipes.all")
                     : (
                        this.overSearch
                           ? Component.translatable("gui.recipebook.search_hint")
                           : (this.hoveredSpot != null && !this.spotShown.isEmpty() ? this.spotShown.getHoverName() : this.pageTip)
                     )
               ));
            if (!Objects.equals(wantedTip, this.tip)) {
               this.tip = wantedTip;
               node.setTooltip(this.tip);
            }

            ItemStack wantedItem = this.hoveredTab == null && !this.overFilter && !this.overSearch && this.hoveredSpot == null
               ? this.pageTipItem
               : ItemStack.EMPTY;
            if (wantedItem != this.tipItem) {
               this.tipItem = wantedItem;
               node.setTooltipItem(this.tipItem);
            }
         }
      }
   }

   private Object pointedIcon() {
      if (this.hovered != null) {
         return this.openPlace != null ? "k:" + this.hovered.page().key() : "p:" + this.hovered.page().place();
      } else if (this.hoveredSpot != null) {
         return "s:" + this.hoveredSpot.index();
      } else {
         return this.overDish ? "d" : this.pageIcon;
      }
   }

   private float growth(Object icon) {
      if (!icon.equals(this.growFor)) {
         return 1.0F;
      }

      float t = this.grow * this.grow * (3.0F - 2.0F * this.grow);
      return 1.0F + 0.14F * t;
   }

   private void leaf() {
      if (this.leafing != 0) {
         if (this.pointerHeld && this.wanted && !(this.open < 1.0F) && this.footSide() == this.leafing) {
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

   private boolean searching() {
      return this.typing || !this.query.isEmpty();
   }

   private void setTyping(boolean value) {
      if (this.typing != value) {
         this.typing = value;
         StationsClient.textInput(value);
      }
   }

   private void endSearch() {
      this.setTyping(false);
      this.query = "";
   }

   private void setQuery(StationView view, String text) {
      if (!text.equals(this.query)) {
         this.query = text;
         this.openPlace = null;
         this.previewed = null;
         this.read(view, true);
         this.page = 0;
      }
   }

   public boolean key(StationView view, int keyCode, int modifiers) {
      if (this.wanted && !(this.open < 1.0F)) {
         boolean control = (modifiers & 2) != 0;
         if (!this.typing) {
            return this.pageKey(keyCode);
         }

         if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER || keyCode == InputConstants.KEY_ESCAPE) {
            this.setTyping(false);
            if (this.query.isBlank()) {
               this.stopSearch(view);
            }
         } else if (keyCode == InputConstants.KEY_BACKSPACE && !this.query.isEmpty()) {
            this.setQuery(view, control ? "" : this.query.substring(0, this.query.length() - 1));
         } else if (keyCode == InputConstants.KEY_V && control) {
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

   public boolean typed(StationView view, char character) {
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
         case InputConstants.KEY_HOME:
            this.turn(-this.page, false);
            break;
         case InputConstants.KEY_PAGEUP:
            this.turn(-1, false);
            break;
         default:
            return false;
         case InputConstants.KEY_END:
            this.turn(this.pages() - 1 - this.page, false);
            break;
         case InputConstants.KEY_PAGEDOWN:
            this.turn(1, false);
      }

      return true;
   }

   private void stopSearch(StationView view) {
      this.setTyping(false);
      this.query = "";
      this.openPlace = null;
      this.read(view, true);
      this.restore(view);
   }

   public boolean scroll(double amount) {
      if (this.wanted && !(this.open < 1.0F) && amount != 0.0) {
         this.turn(amount > 0.0 ? -1 : 1, false);
         return true;
      } else {
         return this.wanted;
      }
   }

   private static Book.Rest readRest(NodeView node) {
      JsonObject extra = node.extra();
      if (extra != null && extra.has("rest")) {
         JsonObject at = extra.getAsJsonObject("rest");
         return new Book.Rest(vector(at, "offset"), vector(at, "turn"), at.has("scale") ? at.get("scale").getAsFloat() : 0.62F);
      } else {
         return null;
      }
   }

   private static Vector3f vector(JsonObject from, String key) {
      if (!from.has(key)) {
         return new Vector3f();
      }

      JsonArray values = from.getAsJsonArray(key);
      return new Vector3f(values.get(0).getAsFloat(), values.get(1).getAsFloat(), values.get(2).getAsFloat());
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

   private void place(StationView view, NodeView node, float dt, boolean settled) {
      node.setPointedAt(true);
      this.pointerHeld = view.isPointerHeld();
      this.pointer = view.pointerOn(this.style.node(), 0.0F).orElse(null);
      boolean taking = this.hold != null;
      if (!taking || this.pointerHeld && node.isVisible() && this.wanted && !(this.open < 1.0F)) {
         if (taking && this.pointer != null) {
            this.follow(this.hold, settled ? onScreen(view, node, this.home(node)) : null);
         }
      } else {
         this.letGo();
      }

      float[] place = this.placeKept();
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
         : (this.style.movable() && this.onNothing() && node.isHovered() ? this.corner(this.riseX == 0.0F && this.riseY == 0.0F ? 0.0F : 0.15F) : null);
      this.riseX = Mth.lerp(step, this.riseX, corner == null ? 0.0F : corner[0]);
      this.riseY = Mth.lerp(step, this.riseY, corner == null ? 0.0F : corner[1]);
      if (Math.abs(this.riseX) < 0.002F && Math.abs(this.riseY) < 0.002F) {
         this.riseX = 0.0F;
         this.riseY = 0.0F;
      }
   }

   private void follow(Book.Hold taken, float[] screen) {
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

   private int footSide() {
      if (!this.source.spreads()) {
         if (this.pages() > 1 && !(this.cursorY < 78.0F) && !(this.cursorY >= 96.0F) && !(this.cursorX < 0.0F) && !(this.cursorX >= 72.0F)) {
            return this.cursorX < 33.5F ? -1 : 1;
         } else {
            return 0;
         }
      } else {
         if (this.cursorY < 78.0F || this.cursorY >= 96.0F) {
            return 0;
         }

         if (this.page > 0 && this.cursorX >= 0.0F && this.cursorX < 23.0F) {
            return -1;
         }

         float on = 121.0F;
         return this.page < this.pages() - 1 && this.cursorX >= on && this.cursorX < 144.0F ? 1 : 0;
      }
   }

   private boolean onNothing() {
      return this.wanted
         && this.open >= 1.0F
         && this.flip >= 1.0F
         && this.openPlace == null
         && this.hovered == null
         && this.hoveredTab == null
         && !this.overFilter
         && !this.onRibbon()
         && this.footSide() == 0
         && this.hoveredSpot == null
         && !this.overDish
         && !this.overSearch
         && !this.overSlip
         && this.pageLink == null;
   }

   private void take(int button) {
      if (this.pointer != null) {
         float[] place = kept();
         if (button != 1) {
            if (button == 0) {
               int[] corner = this.corner(0.15F);
               this.hold = new Book.Hold(
                  corner == null ? 0 : corner[0], corner == null ? 0 : corner[1], this.pointer.x, this.pointer.z, this.shownSize, this.shownX, this.shownY
               );
               place[0] = this.shownSize;
               place[1] = this.shownX;
               place[2] = this.shownY;
               this.sound(SoundEvents.BOOK_PAGE_TURN, 1.3F, 0.35F);
            }
         } else {
            if (place[0] != 1.0F || place[1] != 0.0F || place[2] != 0.0F) {
               keep(1.0F, 0.0F, 0.0F);
               this.sound(SoundEvents.BOOK_PUT, 1.1F, 0.4F);
            }
         }
      }
   }

   private void letGo() {
      this.hold = null;
      float[] place = kept();
      keep(place[0], place[1], place[2]);
      this.sound(SoundEvents.BOOK_PUT, 1.25F, 0.3F);
   }

   private void follow(StationView view, NodeView node) {
      this.cursorX = -1.0F;
      this.cursorY = -1.0F;
      this.hovered = null;
      this.hoveredTab = null;
      this.overFilter = false;
      this.overSearch = false;
      this.overSlip = false;
      this.followHover(null);
      Book.Spot wasSpot = this.hoveredSpot;
      Book.Entry wasSpotFor = this.spotFor;
      this.hoveredSpot = null;
      this.overDish = false;
      this.followCursor(view);
      if (this.hovered != null) {
         this.previewed = this.hovered;
      } else if (this.cursorX < 0.0F || !this.style.keepPointed() && (this.cursorX >= 72.0F || this.cursorY < 0.0F)) {
         this.previewed = null;
      }

      Book.Entry under = this.hovered;
      Book.Entry right = this.rightShown();
      if ((this.source.spreads() ? this.cursorX < 0.0F : this.cursorX < 72.0F) || this.cursorY < 0.0F) {
         this.pageTip = null;
         this.pageTipItem = ItemStack.EMPTY;
         this.pageIcon = null;
         this.pageLink = null;
      }

      if (!this.source.spreads() && right != null && this.source.drawer(right.page()) == null && this.cursorX >= 72.0F && this.cursorY >= 0.0F) {
         float x = this.cursorX - 72.0F;
         this.overDish = x >= 30.5F && x < 46.5F && this.cursorY >= 2.0F && this.cursorY < 18.0F;

         for (Book.Spot spot : this.layout(right)) {
            if (spot.contains(x, this.cursorY)) {
               this.hoveredSpot = spot;
            }
         }
      }

      this.source.hovered(view, under != null ? under.page() : (this.overDish && right != null ? right.page() : null));
      if (this.hoveredSpot == null) {
         this.spotFor = null;
         this.spotTarget = null;
      } else if (wasSpot == null || wasSpot.index() != this.hoveredSpot.index() || wasSpotFor != right) {
         this.spotFor = right;
         this.spotShown = choice(right, this.hoveredSpot.index());
         this.spotTarget = this.target(right, this.hoveredSpot.index(), this.spotShown);
      }
   }

   private void followCursor(StationView view) {
      if (!(this.open < 1.0F)) {
         float tilt = this.pageTilt();
         float fold = this.foldHeight();
         float height = fold;
         Vector3f point = null;

         for (int step = 0; step < 4; step++) {
            Optional<Vector3f> cursor = view.pointerOn(this.style.node(), height);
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
         boolean onSlip = this.searching() && overRow && x >= 2.0F && x < 71.0F && y >= -11.0F;
         boolean overTabs = !this.searching() && !this.tabs.isEmpty() && overRow;
         boolean onSearch = this.style.search() && x >= 93.0F && x < 106.0F && y >= -14.0F && y < 0.0F;
         boolean onFilter = this.source.hasFilter() && x >= 78.0F && x < 91.0F && y >= -14.0F && y < 0.0F;
         boolean nearRibbon = x >= 132.0F && x < 142.0F && y >= -2.0F && y < 0.0F;
         if (x >= 0.0F && x < 144.0F && (y >= 0.0F || overTabs || onFilter || nearRibbon || onSlip || onSearch) && y < 96.0F) {
            this.cursorX = x;
            this.cursorY = y;
            this.followHover(this.flip >= 0.6F && y >= 0.0F ? this.entryAt(x, y) : null);
            this.hoveredTab = overTabs ? this.tabAt(x) : null;
            this.overFilter = onFilter;
            this.overSearch = onSearch;
            this.overSlip = onSlip;
         }
      }
   }

   private static ItemStack choice(Book.Entry entry, int index) {
      ItemStack[] choices = SceneText.items(entry.ingredients().get(index));
      return choices.length == 0 ? ItemStack.EMPTY : choices[(int)(Util.getMillis() / 1000L % choices.length)];
   }

   private BookPage target(Book.Entry entry, int index, ItemStack shown) {
      List<BookPage> making = shown.isEmpty() ? null : this.makes.get(shown.getItem());
      if (making == null) {
         for (ItemStack choice : SceneText.items(entry.ingredients().get(index))) {
            making = this.makes.get(choice.getItem());
            if (making != null) {
               break;
            }
         }
      }

      if (making == null) {
         return null;
      }

      BookPage first = null;

      for (BookPage page : making) {
         if (!page.key().equals(entry.page().key())) {
            first = first == null ? page : first;
         }
      }

      return first;
   }

   private BookPage readyTarget(StationView view, BookPage target) {
      List<BookPage> making = this.makes.getOrDefault(target.result().getItem(), List.of());
      List<ItemStack> pool = this.pool(view);

      for (BookPage page : making) {
         if (!page.key().equals(target.key()) && entry(page, pool).isReady()) {
            return page;
         }
      }

      return target;
   }

   private List<Book.Spot> layout(Book.Entry entry) {
      List<Book.Spot> laid = new ArrayList<>();
      int count = entry.ingredients().size();
      float top = this.ingredientsTop(entry);

      for (int i = 0; i < count; i++) {
         if (SceneText.items(entry.ingredients().get(i)).length != 0) {
            int inRow = Math.min(3, count - i / 3 * 3);
            float x = 38.5F - (inRow * 18 - 1) / 2.0F + i % 3 * 18;
            laid.add(new Book.Spot(x, top + i / 3 * 18, i));
         }
      }

      return laid;
   }

   private float ruleY(Book.Entry entry) {
      List<FormattedCharSequence> name = this.nameLines(entry);
      return 20.0F + Math.min(this.nameScale < 1.0F ? 3 : 2, name.size()) * 9 * this.nameScale;
   }

   private float ingredientsTop(Book.Entry entry) {
      return this.ruleY(entry) + 3.0F;
   }

   private List<FormattedCharSequence> nameLines(Book.Entry entry) {
      if (this.nameFor != entry) {
         this.nameFor = entry;
         Font font = Minecraft.getInstance().font;
         float wide = 61.0F;
         this.nameScale = 1.0F;
         this.nameLines = font.split(entry.dish().getHoverName(), Math.round(wide));
         if (this.nameLines.size() > 2) {
            this.nameScale = 0.72F;
            this.nameLines = font.split(entry.dish().getHoverName(), Math.round(wide / 0.72F));
         }
      }

      return this.nameLines;
   }

   private void followHover(Book.Entry under) {
      if (under != null && this.openPlace == null) {
         if (!under.page().place().equals(this.hoverPlace)) {
            this.hoverPlace = null;
            this.hoverKey = this.shownAt(under).page().key();
            this.hoverPlace = under.page().place();
         }

         this.hovered = this.shownAt(under);
      } else {
         this.hoverPlace = null;
         this.hovered = under;
      }
   }

   private void seeShown() {
      List<Book.Entry> list = this.listed();
      int first = this.page * this.perPage();

      for (int i = first; i < Math.min(list.size(), first + this.perPage()); i++) {
         for (Book.Entry variant : this.openPlace == null ? list.get(i).variants() : List.of(list.get(i))) {
            if (this.source.isNew(variant.page())) {
               this.fresh.add(variant.page().key());
               this.source.seen(variant.page());
               this.readPages = null;
            }
         }
      }
   }

   private boolean isFresh(Book.Entry place, boolean card) {
      if (this.fresh.isEmpty()) {
         return false;
      }

      List<Book.Entry> variants = card ? List.of(place) : place.variants();
      return variants.stream().anyMatch(variant -> this.fresh.contains(variant.page().key()));
   }

   private boolean lines() {
      return this.openPlace == null && this.source.listedAsLines();
   }

   private int perPage() {
      return this.source.spreads() ? 1 : (this.lines() ? 8 : 12);
   }

   private Book.Entry entryAt(float x, float y) {
      if (this.source.spreads()) {
         return null;
      } else if (this.lines()) {
         int row = Mth.floor((y - 5.0F) / 9.0F);
         int index = this.page * 8 + row;
         List<Book.Entry> list = this.listed();
         return x >= 3.0F && x < 66.0F && row >= 0 && row < 8 && index < list.size() ? list.get(index) : null;
      } else {
         int column = Mth.floor((x - 7.0F) / 18.0F);
         int row = Mth.floor((y - 5.0F) / 18.0F);
         int index = this.page * 12 + row * 3 + column;
         List<Book.Entry> list = this.listed();
         return column >= 0 && column < 3 && row >= 0 && row < 4 && index < list.size() ? list.get(index) : null;
      }
   }

   private BookTab tabAt(float x) {
      float pitch = this.tabPitch();
      int index = Math.min(Mth.floor((x - 2.0F) / pitch), this.tabs.size() - 1);
      float into = x - 2.0F - index * pitch;
      return index >= 0 && into < this.tabWide() ? this.tabs.get(index) : null;
   }

   private float tabWide() {
      return this.tabs.size() > 5 ? 11.0F : 13.0F;
   }

   private float tabIcon() {
      return this.tabs.size() > 5 ? 9.0F : 11.0F;
   }

   private float tabPitch() {
      return this.tabs.size() < 2 ? 14.0F : Math.min(14.0F, (69.0F - this.tabWide()) / (this.tabs.size() - 1));
   }

   private boolean onRibbon() {
      return this.cursorX >= 132.0F && this.cursorX < 142.0F && this.cursorY >= -2.0F && this.cursorY < 16.0F;
   }

   public void click(StationView view, int button) {
      int foot = this.footSide();
      if (this.typing && !this.overSlip && !this.overSearch) {
         this.setTyping(false);
         if (this.query.isBlank()) {
            this.stopSearch(view);
         }
      }

      if (this.overSearch && this.wanted) {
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
      } else if (this.style.movable() && this.onNothing()) {
         this.take(button);
      } else if (!this.wanted || this.onRibbon()) {
         this.toggle(view);
         this.keepOpen(this.wanted);
      } else if (this.overFilter) {
         this.flipFrom = this.leafNow();
         this.openPlace = null;
         this.source.setFiltering(!this.source.filtering());
         this.read(view, true);
         this.page = 0;
         this.rememberPage();
         this.startFlip(1, false);
      } else if (button == 1) {
         if (this.openPlace == null && this.hovered != null && this.hovered.variants().size() > 1) {
            this.openPlace(this.hovered);
         } else {
            this.closePlace();
         }
      } else if (this.hoveredTab != null) {
         if (!Objects.equals(this.tab, this.hoveredTab.kind())) {
            this.rememberPage();
            this.openPlace = null;
            this.chosenTab = this.hoveredTab.kind();
            BookMemory.put(this.source.memory() + ".tab", this.chosenTab);
            this.flip = 1.0F;
            this.read(view, true);
            this.restore(view);
            this.turnSound();
         }
      } else if (this.pageLink != null) {
         Book.Entry linked = this.listedVariant(this.pageLink);
         if (linked != null) {
            this.goTo(view, linked.page());
         }
      } else if (this.hoveredSpot != null) {
         if (this.spotTarget != null) {
            this.goTo(view, this.readyTarget(view, this.spotTarget));
         }
      } else if (this.overDish) {
         Book.Entry shown = this.rightShown();
         if (shown != null) {
            this.lay(view, shown);
         }
      } else if (this.hovered != null) {
         if (this.openPlace == null && this.hovered.variants().size() > 1 && readyCount(this.hovered) != 1) {
            this.openPlace(this.hovered);
         } else {
            this.lay(view, this.hovered);
         }
      } else if (foot != 0) {
         int before = this.page;
         this.turn(foot, !this.source.spreads());
         boolean wrapped = foot > 0 ? this.page < before : this.page > before;
         this.leafing = wrapped ? 0 : foot;
         this.leafSince = this.time;
         this.leafDone = 1;
      } else {
         this.closePlace();
      }
   }

   private static int readyCount(Book.Entry place) {
      int ready = 0;

      for (Book.Entry variant : place.variants()) {
         ready += variant.isReady() ? 1 : 0;
      }

      return ready;
   }

   private void lay(StationView view, Book.Entry entry) {
      this.picked = entry;
      this.previewed = null;
      PICKS.put(this.memoryKey(), entry.page().key());
      this.source.picked(view, entry.page(), Minecraft.getInstance().hasShiftDown());
      this.made(entry.page());
      this.closePlace();
   }

   private void goTo(StationView view, BookPage target) {
      if (this.openPlace != null) {
         this.closePlace();
      }

      Book.Entry listed = this.listedVariant(target.key());
      if (listed == null && this.tab != null) {
         this.rememberPage();
         this.chosenTab = null;
         this.read(view, true);
         listed = this.listedVariant(target.key());
      }

      if (listed != null) {
         this.picked = listed;
         int at = this.placeIndex(listed) / this.perPage();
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
      PICKS.put(this.memoryKey(), target.key());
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

   public StationBehavior behavior() {
      final Book book = this;
      return new StationBehavior() {
         @Override
         public void onSceneReady(StationView view) {
            view.node(Book.this.style.node()).ifPresent(node -> node.setPainter(book));
         }

         @Override
         public void onOpen(StationView view) {
            book.opened(view);
         }

         @Override
         public void onClose(StationView view) {
            book.shut(view);
         }

         @Override
         public void frame(StationView view, float deltaSeconds) {
            book.frame(view, deltaSeconds);
         }

         @Override
         public void onEvent(StationView view, SceneEvent event) {
            if (event instanceof SceneEvent.Click click && Book.this.style.node().equals(click.node())) {
               book.click(view, click.button());
            }
         }

         @Override
         public boolean onItemClick(StationView view, String node, ItemStack stack, int button, boolean shift) {
            if (!Book.this.style.node().equals(node)) {
               return false;
            }

            book.click(view, button);
            return true;
         }

         @Override
         public boolean onScroll(StationView view, String node, double amount) {
            return Book.this.style.node().equals(node) && book.scroll(amount);
         }

         @Override
         public boolean onKey(StationView view, int keyCode, int scanCode, int modifiers) {
            return book.key(view, keyCode, modifiers);
         }

         @Override
         public boolean onChar(StationView view, char character, int modifiers) {
            return book.typed(view, character);
         }
      };
   }

   @Override
   public boolean smooth() {
      return true;
   }

   @Override
   public void paint(PoseStack poseStack, SceneBuffers buffers, int light) {
      int least = this.style.leastLight();
      this.shade = LightCoordsUtil.pack(Math.max(LightCoordsUtil.block(light), least), Math.max(LightCoordsUtil.sky(light), least));
      if (this.model == null) {
         this.model = BookModel.bake();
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
      this.model.render(poseStack, buffers.getBuffer(RenderTypes.entityCutoutCull(this.style.cover())), this.shade, OverlayTexture.NO_OVERLAY);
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
      Book.Leaf now = this.leafNow();
      if (this.flip >= 1.0F) {
         this.side(poseStack, buffers, true, tilt, height, now, true);
         this.side(poseStack, buffers, false, -tilt, height, now, true);
      } else {
         Book.Leaf from = this.flipFrom == null ? now : this.flipFrom;
         float over = this.flip * this.flip * (3.0F - 2.0F * this.flip);
         boolean forward = this.flipWay > 0;
         this.side(poseStack, buffers, true, tilt, height, forward ? from : now, true);
         boolean spreads = this.source.spreads();
         this.side(poseStack, buffers, false, -tilt, height, spreads && !forward ? from : now, true);
         float right = -tilt;
         float left = tilt - (float) Math.PI;
         float turn = forward ? Mth.lerp(over, right, left) : Mth.lerp(over, left, right);
         float lifted = height + 0.13F;
         if (turn > (float) (-Math.PI / 2)) {
            this.side(poseStack, buffers, false, turn, lifted, spreads && forward ? from : now, false);
         } else {
            this.side(poseStack, buffers, true, turn + (float) Math.PI, lifted, forward ? now : from, false);
         }
      }
   }

   private void side(PoseStack poseStack, SceneBuffers buffers, boolean left, float turn, float height, Book.Leaf leaf, boolean resting) {
      poseStack.pushPose();
      poseStack.translate(0.0F, height, 0.0F);
      poseStack.mulPose(new Quaternionf().rotationZ(turn));
      Matrix4f sheet = new Matrix4f(
         -0.060000002F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.060000002F, 0.0F, 0.0F, 0.060000002F, 0.0F, 0.0F, left ? 4.32F : 0.0F, 0.0F, 2.88F, 1.0F
      );
      poseStack.last().pose().mul(sheet);
      Book.Sheet canvas = new Book.Sheet(poseStack, buffers);
      canvas.paper(left);
      canvas.rect(left ? 67.0F : 0.0F, 0.0F, 5.0F, 96.0F, 0.1F, 677002264);
      canvas.rect(left ? 70.0F : 0.0F, 0.0F, 2.0F, 96.0F, 0.15F, 677002264);
      boolean live = resting && (this.flip >= 1.0F || !left || leaf.page() == this.page && leaf.card() == (this.opened() != null));
      if (this.source.spreads()) {
         live = resting && this.flip >= 1.0F;
      }

      if (left) {
         if (resting) {
            this.drawTabs(canvas);
         }

         if (this.source.spreads()) {
            this.drawSpreadSide(canvas, leaf, true, live);
         } else {
            this.drawList(canvas, leaf, live);
         }
      } else if (this.source.spreads()) {
         this.drawSpreadSide(canvas, leaf, false, live);
         if (resting) {
            canvas.ribbon(this.onRibbon());
         }
      } else {
         if (resting && this.source.hasFilter()) {
            float since = this.time - this.switchNodFrom;
            float nod = since >= 0.0F && since < 0.8F ? Math.abs(Mth.sin(since / 0.8F * (float) (Math.PI * 2))) * 2.0F : 0.0F;
            canvas.tab(6.0F, 13.0F, 11.0F, this.source.filtering(), this.overFilter, this.source.filterIcon(), nod, this.source.filtering(), false);
         }

         if (resting && this.style.search()) {
            canvas.tab(21.0F, 13.0F, 11.0F, this.searching(), this.overSearch, ItemStack.EMPTY, 0.0F, false, false);
            canvas.magnifier(24.0F, -(this.searching() ? 14.0F : 11.0F) + 3.0F);
         }

         Book.Entry shown = this.rightShown();
         BookPageDrawer drawer = shown == null ? null : this.source.drawer(shown.page());
         if (drawer != null) {
            Book.Page drawn = new Book.Page(canvas, resting, false, true);
            drawer.draw(drawn, shown.page());
            if (resting) {
               this.pageTip = this.drawingTip;
               this.pageTipItem = this.drawingTipItem;
               this.pageIcon = this.drawingIcon;
               this.pageLink = this.drawingLink;
            }
         } else if (shown != null) {
            if (resting) {
               this.pageTip = null;
               this.pageTipItem = ItemStack.EMPTY;
               this.pageIcon = null;
               this.pageLink = null;
            }

            this.drawDish(canvas, shown, resting);
         }

         if (resting) {
            canvas.ribbon(this.onRibbon());
         }
      }

      poseStack.popPose();
   }

   private void drawSpreadSide(Book.Sheet canvas, Book.Leaf leaf, boolean left, boolean live) {
      List<Book.Entry> list = leaf.list();
      Book.Entry entry = leaf.page() >= 0 && leaf.page() < list.size() ? list.get(leaf.page()) : null;
      if (live && left) {
         this.drawingTip = null;
         this.drawingTipItem = ItemStack.EMPTY;
         this.drawingIcon = null;
         this.drawingLink = null;
      }

      BookPageDrawer drawer = entry == null ? null : (left ? this.source.leftDrawer(entry.page()) : this.source.drawer(entry.page()));
      if (drawer != null) {
         drawer.draw(new Book.Page(canvas, live, left, false), entry.page());
      }

      if (live && !left) {
         this.pageTip = this.drawingTip;
         this.pageTipItem = this.drawingTipItem;
         this.pageIcon = this.drawingIcon;
         this.pageLink = this.drawingLink;
      }

      int under = live ? this.footSide() : 0;
      if (left && leaf.page() > 0) {
         canvas.arrow(7.0F, 81.0F, false, under < 0);
      } else if (!left && leaf.page() < list.size() - 1) {
         canvas.arrow(53.0F, 81.0F, true, under > 0);
      }
   }

   private void drawSlip(Book.Sheet canvas) {
      Font font = Minecraft.getInstance().font;
      float wide = 69.0F;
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

   private void drawTabs(Book.Sheet canvas) {
      if (this.searching()) {
         this.drawSlip(canvas);
      } else {
         float since = this.time - this.nodFrom;
         float nod = since >= 0.0F && since < 0.8F ? Math.abs(Mth.sin(since / 0.8F * (float) (Math.PI * 2))) * 2.0F : 0.0F;

         for (int i = 0; i < this.tabs.size(); i++) {
            BookTab shown = this.tabs.get(i);
            boolean unseen = !"#recent".equals(shown.kind()) && this.newKinds.contains(shown.kind() == null ? "" : shown.kind());
            canvas.tab(
               2.0F + i * this.tabPitch(),
               this.tabWide(),
               this.tabIcon(),
               Objects.equals(shown.kind(), this.tab),
               shown == this.hoveredTab,
               shown.icon(),
               unseen ? nod : 0.0F,
               false,
               unseen
            );
         }
      }
   }

   private void drawList(Book.Sheet canvas, Book.Leaf leaf, boolean live) {
      List<Book.Entry> list = leaf.list();
      int first = leaf.page() * this.perPage();
      int count = Math.max(0, Math.min(list.size(), first + this.perPage()) - first);
      boolean card = leaf.card();
      if (this.lines() && !card) {
         this.drawLines(canvas, list, first, count, live);
         this.drawListFoot(canvas, leaf, live);
      } else {
         if (card && count > 0) {
            float wide = Math.min(count, 3) * 18 - 1 + 4.0F;
            float high = (count + 3 - 1) / 3 * 18 - 1 + 4.0F;
            canvas.rect(5.0F, 3.0F, wide, high, 0.15F, 375012376);
            canvas.outline(5.0F, 3.0F, wide, high, 0.15F, 1079655448);
         }

         Book.Entry pointed = this.hovered != null ? this.hovered : this.previewed;

         for (int i = first; i < first + count; i++) {
            Book.Entry place = list.get(i);
            Book.Entry shown = card ? place : this.shownAt(place);
            boolean marks = this.source.marksReady();
            boolean ready = marks && (card ? place.isReady() : place.anyReady());
            int x = 7 + (i - first) % 3 * 18;
            int y = 5 + (i - first) / 3 * 18;
            if (!card && place.variants().size() > 1) {
               canvas.rect(x + 1.5F, y + 1.5F, 17.0F, 17.0F, 0.15F, ready ? 1614641221 : 509230104);
            }

            canvas.rect(x, y, 17.0F, 17.0F, 0.3F, ready ? 1614641221 : 509230104);
            float grown = live ? this.growth(card ? "k:" + place.page().key() : "p:" + place.page().place()) : 1.0F;
            if (!this.source.known(shown.page())) {
               canvas.item(shown.dish(), x + 0.5F, y + 0.5F, 16.0F, -16777216, grown);
            } else {
               canvas.item(shown.dish(), x + 0.5F, y + 0.5F, 16.0F, marks && !shown.isReady(), grown);
            }

            boolean here = card
               ? place == this.picked || place == pointed
               : this.picked != null && place.variants().contains(this.picked) || pointed != null && place.variants().contains(pointed);
            if (here) {
               canvas.frame(x, y, 17.0F);
            }

            if (this.isFresh(place, card)) {
               canvas.rect(x + 1.0F, y + 2.0F, 3.0F, 1.0F, 1.9F, -4901077);
               canvas.rect(x + 2.0F, y + 1.0F, 1.0F, 3.0F, 1.9F, -4901077);
            }
         }

         this.drawListFoot(canvas, leaf, live);
      }
   }

   private void drawLines(Book.Sheet canvas, List<Book.Entry> list, int first, int count, boolean live) {
      Font font = Minecraft.getInstance().font;
      Book.Entry pointed = this.hovered != null ? this.hovered : this.previewed;

      for (int i = first; i < first + count; i++) {
         Book.Entry place = list.get(i);
         Book.Entry shown = this.shownAt(place);
         float y = 5.0F + (i - first) * 9.0F;
         boolean here = this.picked != null && place.variants().contains(this.picked) || pointed != null && place.variants().contains(pointed);
         if (here) {
            canvas.rect(3.0F, y, 63.0F, 9.0F, 0.3F, 509230104);
         }

         boolean known = this.source.known(shown.page());
         float grown = live ? this.growth("p:" + place.page().place()) : 1.0F;
         float iconY = y + 1.0F;
         canvas.item(shown.dish(), 4.0F, iconY, 7.0F, known ? 0 : -16777216, grown);
         Component note = shown.page().note();
         float noteWide = note == null ? 0.0F : font.width(note) * 0.55F;
         float textX = 13.0F;
         float textY = y + (9.0F - (9.0F - 2.0F) * 0.55F) / 2.0F;
         if (note != null) {
            canvas.text(note.getVisualOrderText(), 65.0F - noteWide, textY, 0.55F);
         }

         int room = (int)((65.0F - textX - (note == null ? 0.0F : noteWide + 2.0F)) / 0.55F);
         MutableComponent name = shown.dish().getHoverName().copy();
         if (!known) {
            name = Component.empty().append(name).withStyle(style -> style.withColor(10126438));
         }

         FormattedText cut = name;
         if (font.width(name) > room) {
            cut = FormattedText.composite(new FormattedText[]{font.substrByWidth(name, room - font.width("…")), FormattedText.of("…")});
         }

         canvas.text(Language.getInstance().getVisualOrder(cut), textX, textY, 0.55F);
         if (this.isFresh(place, false)) {
            canvas.rect(3.0F, y + 1.0F, 3.0F, 1.0F, 1.9F, -4901077);
            canvas.rect(4.0F, y, 1.0F, 3.0F, 1.9F, -4901077);
         }
      }
   }

   private void drawListFoot(Book.Sheet canvas, Book.Leaf leaf, boolean live) {
      List<Book.Entry> list = leaf.list();
      int leafPages = Math.max(1, (list.size() + this.perPage() - 1) / this.perPage());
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

   private void drawDish(Book.Sheet canvas, Book.Entry entry, boolean live) {
      Font font = Minecraft.getInstance().font;
      float middle = 38.5F;
      canvas.item(entry.dish(), middle - 8.0F, 2.0F, 16.0F, false, live ? this.growth("d") : 1.0F);
      if (live && this.overDish) {
         canvas.frame(middle - 8.0F - 0.5F, 1.5F, 17.0F);
      }

      if (entry.dish().getCount() > 1) {
         String made = String.valueOf(entry.dish().getCount());
         canvas.text(made, middle + 8.0F - font.width(made) + 2.0F, 18.0F - 9.0F + 2.0F);
      }

      float line = 20.0F;
      List<FormattedCharSequence> name = this.nameLines(entry);

      for (FormattedCharSequence text : name.subList(0, Math.min(this.nameScale < 1.0F ? 3 : 2, name.size()))) {
         canvas.text(text, middle - font.width(text) * this.nameScale / 2.0F, line, this.nameScale);
         line += 9.0F * this.nameScale;
      }

      canvas.rect(middle - 26.5F, this.ruleY(entry) + 0.5F, 53.0F, 0.6F, 0.3F, 1079655448);

      for (Book.Spot spot : this.layout(entry)) {
         int i = spot.index();
         boolean pointed = live && this.hoveredSpot != null && this.hoveredSpot.index() == i && this.spotFor == entry;
         ItemStack stack = pointed ? this.spotShown : choice(entry, i);
         canvas.rect(spot.x(), spot.y(), 17.0F, 17.0F, 0.3F, entry.found()[i] ? 1614641221 : 509230104);
         canvas.item(stack, spot.x() + 0.5F, spot.y() + 0.5F, 16.0F, !entry.found()[i], pointed ? this.growth("s:" + i) : 1.0F);
         if (pointed && this.spotTarget != null) {
            canvas.frame(spot.x(), spot.y(), 17.0F);
         }
      }

      int count = entry.ingredients().size();
      float footMiddle = 86.5F;
      float bottom = footMiddle - 6.0F;
      int rows = (count + 2) / 3;
      if (this.ingredientsTop(entry) + rows * 18 - 1.0F <= bottom) {
         List<ItemStack> foot = entry.page().foot();
         Component noted = entry.page().note();
         FormattedCharSequence note = noted == null ? null : noted.getVisualOrderText();
         float noteWide = note == null ? 0.0F : font.width(note) + 1.0F;
         float wide = foot.isEmpty() ? noteWide : (foot.size() - 1) * 15.0F + 12.0F + noteWide;
         float x = middle - wide / 2.0F;

         for (ItemStack small : foot) {
            canvas.item(small, x, bottom, 12.0F);
            x += 15.0F;
         }

         if (note != null) {
            float noteX = foot.isEmpty() ? x : x - 15.0F + 12.0F + 1.0F;
            canvas.text(note, noteX, footMiddle - 9.0F / 2.0F + 1.0F);
         }
      }
   }

   private static final class Entry {
      private final BookPage page;
      private final boolean[] found;
      private final int missing;
      private final String name;
      private List<Book.Entry> variants = List.of(this);

      private Entry(BookPage page, boolean[] found, int missing) {
         this.page = page;
         this.found = found;
         this.missing = missing;
         this.name = page.result().getHoverName().getString();
      }

      String name() {
         return this.name;
      }

      BookPage page() {
         return this.page;
      }

      boolean[] found() {
         return this.found;
      }

      int missing() {
         return this.missing;
      }

      List<Book.Entry> variants() {
         return this.variants;
      }

      ItemStack dish() {
         return this.page.result();
      }

      List<Ingredient> ingredients() {
         return this.page.ingredients();
      }

      boolean isReady() {
         return this.missing == 0;
      }

      boolean anyReady() {
         return this.variants.get(0).isReady();
      }

      int leastMissing() {
         return this.variants.get(0).missing();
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

   private record Leaf(List<Book.Entry> list, int page, boolean card) {
   }

   private final class Page implements PageCanvas {
      private static final float LAYER_STEP = 0.15F;
      private final Book.Sheet sheet;
      private final boolean live;
      private final boolean leftSide;
      private int icons;

      Page(Book.Sheet sheet, boolean live, boolean leftSide, boolean reset) {
         this.sheet = sheet;
         this.live = live;
         this.leftSide = leftSide;
         if (live && reset) {
            Book.this.drawingTip = null;
            Book.this.drawingTipItem = ItemStack.EMPTY;
            Book.this.drawingIcon = null;
            Book.this.drawingLink = null;
         }
      }

      @Override
      public float width() {
         return 72.0F;
      }

      @Override
      public float height() {
         return 96.0F;
      }

      @Override
      public float left() {
         return this.leftSide ? 0.0F : 5.0F;
      }

      @Override
      public float middle() {
         return this.leftSide ? 33.5F : 38.5F;
      }

      @Override
      public boolean leftPage() {
         return this.leftSide;
      }

      @Override
      public boolean live() {
         return this.live;
      }

      @Override
      public float time() {
         return Book.this.time;
      }

      @Override
      public int ink() {
         return -11914216;
      }

      @Override
      public void rect(float x, float y, float width, float height, int argb, int layer) {
         this.sheet.rect(x, y, width, height, 0.3F + Clamp.clamp(layer, 0, 3) * 0.15F, argb);
      }

      @Override
      public void outline(float x, float y, float width, float height, int argb, int layer) {
         this.sheet.outline(x, y, width, height, 0.3F + Clamp.clamp(layer, 0, 3) * 0.15F, argb);
      }

      @Override
      public void item(ItemStack stack, float x, float y, float size) {
         Object key = (this.leftSide ? "cl:" : "c:") + this.icons++;
         boolean under = this.hovered(x, y, size, size);
         if (under) {
            Book.this.drawingIcon = key;
         }

         this.sheet.item(stack, x, y, size, 0, under ? Book.this.growth(key) : 1.0F);
      }

      @Override
      public void image(
         Identifier texture,
         int textureWidth,
         int textureHeight,
         float u,
         float v,
         float uWidth,
         float vHeight,
         float x,
         float y,
         float width,
         float height,
         int argb,
         int layer
      ) {
         this.sheet
            .image(
               texture,
               x,
               y,
               width,
               height,
               u / textureWidth,
               (u + uWidth) / textureWidth,
               v / textureHeight,
               (v + vHeight) / textureHeight,
               0.3F + Clamp.clamp(layer, 0, 3) * 0.15F + 0.075F,
               argb
            );
      }

      @Override
      public void link(float x, float y, float width, float height, Object pageKey) {
         if (pageKey != null && this.hovered(x, y, width, height)) {
            Book.this.drawingLink = pageKey;
         }
      }

      @Override
      public void silhouette(ItemStack stack, float x, float y, float size, int argb) {
         this.icons++;
         this.sheet.item(stack, x, y, size, argb | 0xFF000000, 1.0F);
      }

      @Override
      public float text(Component text, float x, float y, float scale) {
         this.sheet.text(text.getVisualOrderText(), x, y, scale);
         return this.measure(text, scale);
      }

      @Override
      public float centred(Component text, float y, float scale) {
         float room = 63.0F;
         float wide = this.measure(text, scale);
         float drawn = wide > room ? scale * room / wide : scale;
         this.sheet.text(text.getVisualOrderText(), this.middle() - this.measure(text, drawn) / 2.0F, y, drawn);
         return drawn;
      }

      @Override
      public float wrapped(Component text, float x, float y, float width, float scale, int maxLines) {
         Font font = Minecraft.getInstance().font;
         int room = Math.max(1, (int)(width / scale));
         List<FormattedText> lines = font.getSplitter().splitLines(text, room, Style.EMPTY);
         int shown = Math.min(lines.size(), Math.max(1, maxLines));
         float line = 9.0F * scale;

         for (int i = 0; i < shown; i++) {
            FormattedText part = lines.get(i);
            if (i == shown - 1 && lines.size() > shown) {
               part = FormattedText.composite(new FormattedText[]{font.substrByWidth(part, room - font.width("…")), FormattedText.of("…")});
            }

            this.sheet.text(Language.getInstance().getVisualOrder(part), x, y + i * line, scale);
         }

         return shown * line;
      }

      @Override
      public float measure(Component text, float scale) {
         return Minecraft.getInstance().font.width(text) * scale;
      }

      @Override
      public boolean hovered(float x, float y, float width, float height) {
         if (this.live
            && !(Book.this.cursorY < 0.0F)
            && (this.leftSide ? !(Book.this.cursorX < 0.0F) && !(Book.this.cursorX >= 72.0F) : !(Book.this.cursorX < 72.0F))) {
            float at = this.leftSide ? Book.this.cursorX : Book.this.cursorX - 72.0F;
            return at >= x && at < x + width && Book.this.cursorY >= y && Book.this.cursorY < y + height;
         } else {
            return false;
         }
      }

      @Override
      public void tooltip(float x, float y, float width, float height, List<Component> lines) {
         if (!lines.isEmpty() && this.hovered(x, y, width, height)) {
            MutableComponent joined = lines.get(0).copy();

            for (Component line : lines.subList(1, lines.size())) {
               joined.append("\n").append(line);
            }

            Book.this.drawingTip = joined;
            Book.this.drawingTipItem = ItemStack.EMPTY;
         }
      }

      @Override
      public void tooltip(float x, float y, float width, float height, ItemStack stack) {
         if (!stack.isEmpty() && this.hovered(x, y, width, height)) {
            Book.this.drawingTipItem = stack;
            Book.this.drawingTip = null;
         }
      }
   }

   private record Rest(Vector3f offset, Vector3f turn, float scale) {
   }

   private final class Sheet {
      private final PoseStack poseStack;
      private final SceneBuffers buffers;
      private final TextureAtlasSprite white;

      Sheet(PoseStack poseStack, SceneBuffers buffers) {
         this.poseStack = poseStack;
         this.buffers = buffers;
         this.white = SceneDraw.blockSprite(Book.WHITE);
      }

      void paper(boolean mirrored) {
         VertexConsumer consumer = this.buffers.getBuffer(RenderTypes.text(Book.this.style.paper()));
         this.quad(consumer, 0.0F, 0.0F, 72.0F, 96.0F, 0.0F, -1, mirrored ? 0.5625F : 0.0F, mirrored ? 0.0F : 0.5625F, 0.0F, 0.75F);
      }

      void rect(float x, float y, float width, float height, float lift, int argb) {
         VertexConsumer consumer = this.buffers.getBuffer(RenderTypes.text(TextureAtlas.LOCATION_BLOCKS));
         this.quad(consumer, x, y, x + width, y + height, lift, argb, this.white.getU0(), this.white.getU1(), this.white.getV0(), this.white.getV1());
      }

      void tab(float x, float wide, float iconSize, boolean chosen, boolean lit, ItemStack icon, float nod, boolean washed, boolean marked) {
         float high = chosen ? 14.0F : 11.0F;
         int paper = chosen ? -1 : (lit ? -1186608 : -2700884);
         float bottom = chosen ? 1.0F : 0.0F;
         float u0 = 0.0625F;
         float v0 = 0.0625F;
         this.quad(
            this.buffers.getBuffer(RenderTypes.text(Book.this.style.paper())),
            x,
            -high,
            x + wide,
            bottom,
            chosen ? 0.05F : 0.0F,
            paper,
            u0,
            u0 + wide / 128.0F,
            v0,
            v0 + (bottom + high) / 128.0F
         );
         if (washed) {
            this.rect(x + 1.0F, -high + 1.0F, wide - 2.0F, high - 1.0F + bottom, 0.08F, 1614641221);
         }

         this.rect(x + 1.0F, -high, wide - 2.0F, 1.0F, 0.1F, -1873134568);
         this.rect(x, -high + 1.0F, 1.0F, high - 1.0F, 0.1F, -1873134568);
         this.rect(x + wide - 1.0F, -high + 1.0F, 1.0F, high - 1.0F, 0.1F, -1873134568);
         if (!icon.isEmpty()) {
            this.item(icon, x + (wide - iconSize) / 2.0F, -high + 2.0F - nod, iconSize, !chosen && !lit && !washed);
         }

         if (marked) {
            this.rect(x + wide - 4.0F, -high - nod + 2.0F, 3.0F, 1.0F, 1.9F, -4901077);
            this.rect(x + wide - 3.0F, -high - nod + 1.0F, 1.0F, 3.0F, 1.9F, -4901077);
         }
      }

      void slip(float x, float wide, float high, boolean lit) {
         float u0 = 0.0625F;
         float v0 = 0.0625F;
         this.quad(
            this.buffers.getBuffer(RenderTypes.text(Book.this.style.paper())),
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
         this.rect(x + 1.0F, -high, wide - 2.0F, 1.0F, 0.1F, -1873134568);
         this.rect(x, -high + 1.0F, 1.0F, high - 1.0F, 0.1F, -1873134568);
         this.rect(x + wide - 1.0F, -high + 1.0F, 1.0F, high - 1.0F, 0.1F, -1873134568);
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

      void outline(float x, float y, float width, float height, float lift, int argb) {
         this.rect(x, y, width, 1.0F, lift, argb);
         this.rect(x, y + height - 1.0F, width, 1.0F, lift, argb);
         this.rect(x, y + 1.0F, 1.0F, height - 2.0F, lift, argb);
         this.rect(x + width - 1.0F, y + 1.0F, 1.0F, height - 2.0F, lift, argb);
      }

      void image(Identifier texture, float x, float y, float width, float height, float u0, float u1, float v0, float v1, float lift, int argb) {
         this.quad(this.buffers.getBuffer(RenderTypes.text(texture)), x, y, x + width, y + height, lift, argb, u0, u1, v0, v1);
      }

      void ribbon(boolean lit) {
         float u = (lit ? 88.0F : 80.0F) / 128.0F;
         this.quad(this.buffers.getBuffer(RenderTypes.text(Book.this.style.paper())), 62.0F, 0.0F, 68.0F, 13.0F, 1.9F, -1, u, u + 0.046875F, 0.0F, 0.1015625F);
      }

      void frame(float x, float y, float size) {
         this.rect(x, y, size, 1.0F, 1.9F, -7710165);
         this.rect(x, y + size - 1.0F, size, 1.0F, 1.9F, -7710165);
         this.rect(x, y, 1.0F, size, 1.9F, -7710165);
         this.rect(x + size - 1.0F, y, 1.0F, size, 1.9F, -7710165);
      }

      void arrow(float x, float y, boolean next, boolean over) {
         int colour = over ? -7710165 : -11914216;
         int middle = 5;

         for (int row = 0; row < 11; row++) {
            int off = Math.abs(row - middle);
            float from = 5.0F;
            float to = 11 - off;
            if (off <= 1) {
               from = 1.0F;
            }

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
         consumer.addVertex(matrix, x0, y0, lift).setColor(r, g, b, a).setUv(u0, v0).setLight(Book.this.shade);
         consumer.addVertex(matrix, x0, y1, lift).setColor(r, g, b, a).setUv(u0, v1).setLight(Book.this.shade);
         consumer.addVertex(matrix, x1, y1, lift).setColor(r, g, b, a).setUv(u1, v1).setLight(Book.this.shade);
         consumer.addVertex(matrix, x1, y0, lift).setColor(r, g, b, a).setUv(u1, v0).setLight(Book.this.shade);
      }

      void item(ItemStack stack, float x, float y, float size) {
         this.item(stack, x, y, size, false, 1.0F);
      }

      void item(ItemStack stack, float x, float y, float size, boolean faded) {
         this.item(stack, x, y, size, faded, 1.0F);
      }

      void item(ItemStack stack, float x, float y, float size, boolean faded, float grown) {
         this.item(stack, x, y, size, faded ? 1442840575 : 0, grown);
      }

      void item(ItemStack stack, float x, float y, float size, int tint, float grown) {
         if (!stack.isEmpty()) {
            this.poseStack.pushPose();
            this.poseStack.translate(x + size / 2.0F, y + size / 2.0F, 1.2F + (grown - 1.0F) * 2.0F);
            boolean blockLight = SceneDraw.isGui3d(stack, ItemDisplayContext.GUI, Book.this.station.level(), 0);
            Matrix3f facing = new Matrix3f(this.poseStack.last().normal());
            float drawn = size * grown;
            this.poseStack.scale(drawn, -drawn, blockLight ? 0.5F : 8.0F);
            this.poseStack.last().normal().set(facing);
            SceneBuffers lit = IconLight.of(this.buffers, facing, blockLight);
            SceneDraw.item(
               stack,
               ItemDisplayContext.GUI,
               Book.this.shade,
               OverlayTexture.NO_OVERLAY,
               this.poseStack,
               tint != 0 ? StationsClient.tinted(lit, tint) : lit,
               Book.this.station.level(),
               0
            );
            this.poseStack.popPose();
         }
      }

      void text(String text, float x, float y) {
         this.text(Component.literal(text).getVisualOrderText(), x, y);
      }

      void text(String text, float x, float y, float scale) {
         Matrix4f matrix = new Matrix4f(this.poseStack.last().pose()).translate(x, y, 1.2F).scale(scale, scale, 1.0F);
         SceneText.drawInBatch(
            Component.literal(text).getVisualOrderText(), 0.0F, 0.0F, -11914216, false, matrix, this.buffers, DisplayMode.NORMAL, 0, Book.this.shade
         );
      }

      void text(FormattedCharSequence text, float x, float y) {
         Matrix4f matrix = new Matrix4f(this.poseStack.last().pose()).translate(0.0F, 0.0F, 1.2F);
         SceneText.drawInBatch(text, x, y, -11914216, false, matrix, this.buffers, DisplayMode.NORMAL, 0, Book.this.shade);
      }

      void text(FormattedCharSequence text, float x, float y, float scale) {
         Matrix4f matrix = new Matrix4f(this.poseStack.last().pose()).translate(x, y, 1.2F).scale(scale, scale, 1.0F);
         SceneText.drawInBatch(text, 0.0F, 0.0F, -11914216, false, matrix, this.buffers, DisplayMode.NORMAL, 0, Book.this.shade);
      }
   }

   private record Spot(float x, float y, int index) {
      boolean contains(float pointX, float pointY) {
         return pointX >= this.x && pointX < this.x + 17.0F && pointY >= this.y && pointY < this.y + 17.0F;
      }
   }
}
