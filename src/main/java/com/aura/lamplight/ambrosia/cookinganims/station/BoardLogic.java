package com.aura.lamplight.ambrosia.cookinganims.station;

import com.aura.lamplight.ambrosia.stations.api.state.SlotRef;
import com.aura.lamplight.ambrosia.stations.api.state.SlotStorage;
import com.aura.lamplight.ambrosia.stations.api.state.StationState;
import com.aura.lamplight.ambrosia.stations.api.station.StationContext;
import com.aura.lamplight.ambrosia.stations.api.station.StationLogic;
import com.aura.lamplight.ambrosia.cookinganims.Clamp;
import com.aura.lamplight.ambrosia.cookinganims.CookingAnimsConfig;
import com.aura.lamplight.ambrosia.cookinganims.ItemNbt;
import com.aura.lamplight.ambrosia.cookinganims.assembly.Assembling;
import com.aura.lamplight.ambrosia.cookinganims.assembly.AssemblyRecipes;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import com.aura.lamplight.ambrosia.cookinganims.delight.CuttingBoardRecipe;

public final class BoardLogic implements StationLogic {
   private static final int CHOP_GAP = 3;
   private static final float SPOT_FROM = 0.2F;
   private static final float SPOT_TO = 0.8F;
   private static final float SPOT_JITTER = 0.2F;
   private final KitchenBoard board;
   private final KitchenStump stump;
   private int marks;
   private final float[] spots = new float[3];
   private final float[] angles = new float[3];
   private Cutting.Plan plan = new Cutting.Plan(1, Cutting.Style.ACROSS);
   private ItemStack cutting = ItemStack.EMPTY;
   private long lastChop = -3L;
   private Identifier picked;
   private final Map<Identifier, Identifier> ownCuts = new HashMap<>();
   public static final float MOST_LEAN = 0.61086524F;

   public BoardLogic(StationContext station) {
      this.board = (KitchenBoard)station.blockEntity();
      this.stump = KitchenStump.of(this.board);
      station.state().bindSlots("board", new SlotStorage() {
         public int size() {
            return 1;
         }

         public ItemStack get(int index) {
            return BoardLogic.this.board.cookinganims$stored();
         }

         public void set(int index, ItemStack stack) {
            BoardLogic.this.setOnBoard(stack);
         }
      });
      final BoardLayers layers = this.board;
      station.state().bindSlots("layers", new SlotStorage() {
         public int size() {
            return 9;
         }

         public ItemStack get(int index) {
            return (ItemStack)layers.cookinganims$layers().get(index);
         }

         public void set(int index, ItemStack stack) {
            layers.cookinganims$layers().set(index, stack);
            layers.cookinganims$layersChanged();
         }
      });
      this.restart(station);
   }

   public static List<ItemStack> layers(StationState state) {
      List<ItemStack> layers = new ArrayList<>();

      for (ItemStack layer : state.getItems("layers")) {
         if (!layer.isEmpty()) {
            layers.add(layer);
         }
      }

      return layers;
   }

   public boolean mayPlace(StationContext station, Player player, SlotRef slot, ItemStack stack) {
      return false;
   }

   public boolean mayTake(StationContext station, Player player, SlotRef slot) {
      return slot.group().equals("board");
   }

   public void tick(StationContext station) {
      if (!station.level().isClientSide()) {
         ItemStack onBoard = this.board.cookinganims$stored();
         if (!ItemStack.isSameItemSameComponents(onBoard, this.cutting)) {
            this.cutting = onBoard.copyWithCount(1);
            this.restart(station);
         }

         this.publish(station);
      }
   }

   public void onOpen(StationContext station, Player player) {
      CompoundTag book = new CompoundTag();
      book.put("book", AssemblyRecipes.book());
      station.effect(CuttingBoardStation.EFFECT_BOOK, "surface", book);
   }

   public void onClose(StationContext station, Player player) {
      if (station.users().isEmpty()) {
         this.restart(station);
         this.picked = null;
      }

      this.publish(station);
   }

   public void onCustomAction(StationContext station, Player player, String action, CompoundTag data) {
      switch (action) {
         case "place":
            this.place(
               station, player, data.getBooleanOr("one", false), data.contains("from") ? data.getIntOr("from", 0) : -1, data.getBooleanOr("by_use", false)
            );
            break;
         case "carve":
            this.carve(station, player);
            break;
         case "chop":
            this.chop(station, player, data.getIntOr("mark", 0), data.getFloatOr("at", 0.0F), data.contains("at_x") ? data.getFloatOr("at_x", 0.0F) : Float.NaN);
            break;
         case "take":
            this.take(station, player);
            break;
         case "assemble":
            this.assemble(station, player);
            break;
         case "pick":
            if (data.contains("cut")) {
               Identifier id = Identifier.tryParse(data.getStringOr("cut", ""));
               Cutting.all(station.level())
                  .stream()
                  .filter(recipe -> id != null && id.equals(Cutting.id(station.level(), recipe)))
                  .findFirst()
                  .ifPresent(recipe -> this.pickCut(station, player, recipe, data.getBooleanOr("all", false)));
            } else {
               Identifier dish = Identifier.tryParse(data.getStringOr("dish", ""));
               this.pick(station, player, dish, data.getBooleanOr("all", false));
            }
      }

      this.publish(station);
   }

   private void place(StationContext station, Player player, boolean one, int from, boolean byUse) {
      if (from < 36) {
         ItemStack carried = from >= 0 ? player.getInventory().getItem(from) : player.inventoryMenu.getCarried();
         if (!carried.isEmpty()) {
            if (this.stump != null) {
               this.placeOnStump(station, player, carried, one, from, byUse);
            } else {
               StationState state = station.state();
               List<ItemStack> layers = layers(state);
               ItemStack onBoard = this.board.cookinganims$stored();
               if (!Cutting.isTool(station.level(), carried, onBoard, AssemblyRecipes.all())) {
                  boolean cuttable = !Cutting.recipesFor(station.level(), carried).isEmpty();
                  if (layers.isEmpty()
                     && !onBoard.isEmpty()
                     && !ItemStack.isSameItemSameComponents(onBoard, carried)
                     && placement(List.of(onBoard.copyWithCount(1)), carried) >= 0) {
                     layers = this.startDish(station, player, onBoard);
                     onBoard = ItemStack.EMPTY;
                  } else if (layers.isEmpty()
                     && !onBoard.isEmpty()
                     && !ItemStack.isSameItemSameComponents(onBoard, carried)
                     && this.isDone(station.level())
                     && (cuttable || AssemblyRecipes.isIngredient(carried))) {
                     this.clear(station, player, onBoard);
                     onBoard = ItemStack.EMPTY;
                  }

                  if (!layers.isEmpty() || onBoard.isEmpty() && !cuttable && AssemblyRecipes.isIngredient(carried)) {
                     int at = layers.size() >= 9 ? -1 : placement(layers, carried);
                     int base = at < 0 && layers.size() < 9 ? rebased(layers, carried) : -1;
                     if (base > 0) {
                        ItemStack moved = layers.get(base);

                        for (int i = base; i > 0; i--) {
                           state.setItem(SlotRef.of("layers", i), layers.get(i - 1));
                        }

                        state.setItem(SlotRef.of("layers", 0), moved);
                        layers = layers(state);
                        at = layers.size();
                     }

                     if (at < 0) {
                        refuse(station, byUse ? ItemStack.EMPTY : carried, byUse);
                     } else {
                        int batch = layers.isEmpty() ? 16 : layers.get(0).getCount();
                        putLayer(state, layers, at, carried.split(one ? 1 : Math.min(carried.getCount(), batch)));
                        putBack(player, from, carried);
                        CompoundTag where = new CompoundTag();
                        where.putInt("at", at);
                        station.effect(CuttingBoardStation.EFFECT_PLACED, "surface", where);
                        this.finishIfWanted(station, player, layers(state));
                     }
                  } else {
                     boolean fits = onBoard.isEmpty() ? cuttable : ItemStack.isSameItemSameComponents(onBoard, carried) && !this.board.cookinganims$isCarving();
                     int room = Math.min(carried.getMaxStackSize(), this.board.cookinganims$maxStack()) - onBoard.getCount();
                     int moved = Math.min(one ? 1 : carried.getCount(), room);
                     if (fits && moved > 0) {
                        ItemStack put = onBoard.isEmpty() ? carried.copyWithCount(moved) : onBoard.copyWithCount(onBoard.getCount() + moved);
                        carried.shrink(moved);
                        putBack(player, from, carried);
                        this.setOnBoard(put);
                        if (onBoard.isEmpty()) {
                           this.cutting = put.copyWithCount(1);
                           this.restart(station);
                        }

                        station.effect(CuttingBoardStation.EFFECT_PLACED, "surface", new CompoundTag());
                     } else {
                        refuse(station, byUse ? ItemStack.EMPTY : carried, byUse);
                     }
                  }
               }
            }
         }
      }
   }

   private void placeOnStump(StationContext station, Player player, ItemStack carried, boolean one, int from, boolean byUse) {
      Level level = station.level();
      if (!Cutting.isTool(level, carried) && !ChoppingBlockStation.isAxe(carried)) {
         if (this.stump.cookinganims$refuses(carried)) {
            refuse(station, byUse ? ItemStack.EMPTY : carried, byUse);
            this.stump.cookinganims$tellDirty(player);
         } else {
            ItemStack onBoard = this.board.cookinganims$stored();
            boolean log = ChoppingBlockStation.splits(level, carried);
            boolean cuttable = log || !Cutting.recipesFor(level, carried).isEmpty();
            if (cuttable && !onBoard.isEmpty() && !ItemStack.isSameItemSameComponents(onBoard, carried) && this.isDone(level)) {
               this.clear(station, player, onBoard);
               onBoard = ItemStack.EMPTY;
            }

            boolean fits = cuttable && (onBoard.isEmpty() || ItemStack.isSameItemSameComponents(onBoard, carried));
            int room = (log ? 1 : Math.min(carried.getMaxStackSize(), this.board.cookinganims$maxStack())) - onBoard.getCount();
            int moved = Math.min(one ? 1 : carried.getCount(), room);
            if (fits && moved > 0) {
               ItemStack put = onBoard.isEmpty() ? carried.copyWithCount(moved) : onBoard.copyWithCount(onBoard.getCount() + moved);
               carried.shrink(moved);
               putBack(player, from, carried);
               this.setOnBoard(put);
               if (onBoard.isEmpty()) {
                  this.cutting = put.copyWithCount(1);
                  this.restart(station);
               }

               station.effect(CuttingBoardStation.EFFECT_PLACED, "surface", new CompoundTag());
            } else {
               refuse(station, byUse ? ItemStack.EMPTY : carried, byUse);
            }
         }
      }
   }

   private boolean isDone(Level level) {
      ItemStack onBoard = this.board.cookinganims$stored();
      return !onBoard.isEmpty()
         && (
            this.board.cookinganims$isCarving()
               || Cutting.recipesFor(level, onBoard).isEmpty() && (this.stump == null || !ChoppingBlockStation.splits(level, onBoard))
         );
   }

   private void clear(StationContext station, Player player, ItemStack onBoard) {
      boolean carved = this.board.cookinganims$isCarving();
      this.setOnBoard(ItemStack.EMPTY);
      this.cutting = ItemStack.EMPTY;
      this.restart(station);
      taken(station, onBoard, -1, carved);
      give(player, onBoard);
   }

   private void carve(StationContext station, Player player) {
      ItemStack carried = player.inventoryMenu.getCarried();
      if (!carried.isEmpty() && Cutting.canStick(carried) && layers(station.state()).isEmpty() && this.board.cookinganims$stored().isEmpty()) {
         if (!this.board.cookinganims$carve(carried.copyWithCount(1))) {
            refuse(station, carried, false);
         } else {
            carried.shrink(1);
            player.inventoryMenu.setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
            this.cutting = this.board.cookinganims$stored().copyWithCount(1);
            this.restart(station);
            station.effect(CuttingBoardStation.EFFECT_CARVED, "surface", new CompoundTag());
         }
      } else {
         refuse(station, carried, false);
      }
   }

   private List<ItemStack> startDish(StationContext station, Player player, ItemStack onBoard) {
      ItemStack base = onBoard.copyWithCount(Math.min(onBoard.getCount(), 16));
      ItemStack rest = onBoard.copyWithCount(onBoard.getCount() - base.getCount());
      this.setOnBoard(ItemStack.EMPTY);
      this.cutting = ItemStack.EMPTY;
      this.restart(station);
      station.state().setItem(SlotRef.of("layers", 0), base);
      if (!rest.isEmpty()) {
         give(player, rest);
      }

      return List.of(base);
   }

   private static int placement(List<ItemStack> layers, ItemStack item) {
      ItemStack one = item.copyWithCount(1);
      if (AssemblyRecipes.goesUnder(layers, one)) {
         return 0;
      }

      List<ItemStack> next = new ArrayList<>(layers);
      next.add(one);
      return AssemblyRecipes.fits(next) ? layers.size() : -1;
   }

   private static int rebased(List<ItemStack> layers, ItemStack item) {
      ItemStack one = item.copyWithCount(1);

      for (int base = 1; base < layers.size(); base++) {
         List<ItemStack> next = new ArrayList<>(layers.size() + 1);
         next.add(layers.get(base).copyWithCount(1));

         for (int i = 0; i < layers.size(); i++) {
            if (i != base) {
               next.add(layers.get(i).copyWithCount(1));
            }
         }

         next.add(one);
         if (AssemblyRecipes.fits(next)) {
            return base;
         }
      }

      return -1;
   }

   private static void putLayer(StationState state, List<ItemStack> layers, int at, ItemStack put) {
      for (int i = layers.size(); i > at; i--) {
         state.setItem(SlotRef.of("layers", i), layers.get(i - 1));
      }

      state.setItem(SlotRef.of("layers", at), put);
   }

   private void finishIfWanted(StationContext station, Player player, List<ItemStack> layers) {
      Optional<AssemblyRecipes.Assembly> dish = Assembling.dishOf(layers, station.level(), this.picked);
      if (dish.isPresent() && (dish.get().id().equals(this.picked) || !AssemblyRecipes.canGrow(layers))) {
         this.assemble(station, player);
      }
   }

   private void pick(StationContext station, Player player, Identifier id, boolean all) {
      Optional<AssemblyRecipes.Assembly> dish = AssemblyRecipes.all().stream().filter(assembly -> assembly.id().equals(id)).findFirst();
      if (!dish.isEmpty() && this.stump == null) {
         this.picked = id;
         this.fill(station, player, dish.get(), all);
         this.finishIfWanted(station, player, layers(station.state()));
      }
   }

   private void pickCut(StationContext station, Player player, CuttingBoardRecipe recipe, boolean all) {
      Ingredient food = recipe.getInput();
      if (this.board.cookinganims$stored().isEmpty() && layers(station.state()).isEmpty()) {
         Inventory inventory = player.getInventory();

         for (int slot = 0; slot < 36; slot++) {
            if (food.test(inventory.getItem(slot))) {
               this.place(station, player, !all, slot, false);
               break;
            }
         }
      }

      ItemStack onBoard = this.board.cookinganims$stored();
      if (!onBoard.isEmpty() && !this.board.cookinganims$isCarving() && food.test(onBoard) && layers(station.state()).isEmpty()) {
         Identifier id = Cutting.id(station.level(), recipe);
         if (!id.equals(this.cuts().put(BuiltInRegistries.ITEM.getKey(onBoard.getItem()), id))) {
            this.board.cookinganims$cutsChanged();
            this.restart(station);
         }
      }
   }

   private Map<Identifier, Identifier> cuts() {
      Map<Identifier, Identifier> saved = this.board.cookinganims$cuts();
      return saved != null ? saved : this.ownCuts;
   }

   private Identifier chosenCut(ItemStack item) {
      return item.isEmpty() ? null : this.cuts().get(BuiltInRegistries.ITEM.getKey(item.getItem()));
   }

   private void fill(StationContext station, Player player, AssemblyRecipes.Assembly dish, boolean all) {
      StationState state = station.state();
      List<ItemStack> layers = layers(state);
      ItemStack onBoard = this.board.cookinganims$stored();
      boolean startsOnBoard = false;
      if (layers.isEmpty() && !onBoard.isEmpty()) {
         if (dish.ingredients().get(dish.base()).test(onBoard)) {
            startsOnBoard = true;
            layers = List.of(onBoard.copyWithCount(Math.min(onBoard.getCount(), 16)));
         } else if (!AssemblyRecipes.isDish(onBoard.getItem()) && !Cutting.recipesFor(station.level(), onBoard).isEmpty()) {
            return;
         }
      }

      int[] taken = layers.isEmpty() ? new int[0] : AssemblyRecipes.assign(dish, layers, false);
      if (taken != null) {
         List<Integer> missing = new ArrayList<>();

         for (int i = 0; i < dish.ingredients().size(); i++) {
            int ingredient = i;
            if (Arrays.stream(taken).noneMatch(used -> used == ingredient)) {
               missing.add(ingredient);
            }
         }

         missing.sort(Comparator.comparing(ingredient -> ingredient != dish.base()));
         if (layers.size() + missing.size() <= 9) {
            if (missing.isEmpty()) {
               if (startsOnBoard) {
                  this.startDish(station, player, onBoard);
               }
            } else {
               int want = layers.isEmpty() ? (all ? 16 : 1) : layers.get(0).getCount();
               Inventory inventory = player.getInventory();
               ItemStack[] left = new ItemStack[36];

               for (int slot = 0; slot < left.length; slot++) {
                  left[slot] = inventory.getItem(slot).copy();
               }

               ItemStack[] kinds = new ItemStack[missing.size()];
               int[] counts = new int[missing.size()];
               List<int[]> removals = new ArrayList<>();

               int sets;
               for (sets = 0; sets < want; sets++) {
                  List<int[]> set = new ArrayList<>();
                  boolean whole = true;

                  for (int m = 0; m < missing.size() && whole; m++) {
                     if (kinds[m] == null || kinds[m].getMaxStackSize() != 1) {
                        if (kinds[m] != null && counts[m] >= kinds[m].getMaxStackSize()) {
                           whole = false;
                           break;
                        }

                        int slot = source(left, dish.ingredients().get(missing.get(m)), kinds[m]);
                        if (slot < 0) {
                           whole = false;
                           break;
                        }

                        if (kinds[m] == null) {
                           kinds[m] = left[slot].copyWithCount(1);
                        }

                        left[slot].shrink(1);
                        set.add(new int[]{slot, m});
                     }
                  }

                  if (!whole) {
                     break;
                  }

                  for (int[] one : set) {
                     counts[one[1]]++;
                  }

                  removals.addAll(set);
               }

               if (sets != 0) {
                  for (int[] removal : removals) {
                     inventory.removeItem(removal[0], 1);
                  }

                  if (startsOnBoard) {
                     this.startDish(station, player, onBoard);
                  } else if (layers.isEmpty() && !onBoard.isEmpty()) {
                     this.clear(station, player, onBoard);
                  }

                  boolean under = !layers.isEmpty() && dish.kind() != AssemblyRecipes.Base.FIRST && missing.get(0) == dish.base();

                  for (int m = 0; m < missing.size(); m++) {
                     ItemStack layer = kinds[m].copyWithCount(counts[m]);
                     if (m == 0 && under) {
                        putLayer(state, layers, 0, layer);
                     } else {
                        state.setItem(SlotRef.of("layers", layers.size() + m), layer);
                     }
                  }

                  CompoundTag where = new CompoundTag();
                  where.putInt("at", layers.size() + missing.size() - 1);
                  station.effect(CuttingBoardStation.EFFECT_PLACED, "surface", where);
               }
            }
         }
      }
   }

   private static int source(ItemStack[] inventory, Ingredient ingredient, ItemStack kind) {
      for (int slot = 0; slot < inventory.length; slot++) {
         ItemStack stack = inventory[slot];
         if (!stack.isEmpty() && ingredient.test(stack) && (kind == null || ItemStack.isSameItemSameComponents(kind, stack))) {
            return slot;
         }
      }

      return -1;
   }

   private void chop(StationContext station, Player player, int mark, float at, float atX) {
      Level level = station.level();
      ItemStack onBoard = this.board.cookinganims$stored();
      long now = level.getGameTime();
      if (!onBoard.isEmpty() && mark == this.marks && now - this.lastChop >= 3L) {
         this.lastChop = now;
         if (this.stump != null && this.stump.cookinganims$refuses(onBoard)) {
            refuse(station);
            this.stump.cookinganims$tellDirty(player);
         } else if (this.stump != null && ChoppingBlockStation.splits(level, onBoard)) {
            this.blow(station, player, at, atX);
         } else {
            ItemStack tool = player.inventoryMenu.getCarried();
            int toolSlot = -1;
            Identifier chosen = this.chosenCut(onBoard);
            if (Cutting.findWith(level, onBoard, tool, chosen).isEmpty()) {
               toolSlot = tool.isEmpty() ? Cutting.toolSlot(level, onBoard, player.getInventory(), chosen) : -1;
               if (toolSlot < 0) {
                  refuse(station);
                  return;
               }

               tool = player.getInventory().getItem(toolSlot);
            }

            ItemStack knife = tool;
            CompoundTag chopped = new CompoundTag();
            chopped.putFloat("at", Clamp.clamp(at, 0.0F, 16.0F));
            if (!Float.isNaN(atX)) {
               chopped.putFloat("at_x", Clamp.clamp(atX, 0.0F, 16.0F));
            }

            chopped.putFloat("spot", this.spots[mark]);
            chopped.putFloat("angle", this.angles[mark]);
            this.marks++;
            chopped.putString("tool", BuiltInRegistries.ITEM.getKey(tool.getItem()).toString());
            if (this.marks < this.plan.marks()) {
               station.effect(CuttingBoardStation.EFFECT_CHOPPED, "item", chopped);
            } else {
               this.restart(station);
               Cutting.findWith(level, onBoard, knife, chosen).ifPresent(recipe -> this.board.cookinganims$cutWith(Cutting.id(level, recipe)));
               int done = 0;
               List<ItemStack> pieces = new ArrayList<>();

               for (int most = CookingAnimsConfig.cuttingBoardBatch(); done < most && !this.board.cookinganims$stored().isEmpty() && !tool.isEmpty(); done++) {
                  List<ItemStack> results = CaughtDrops.catching(done > 0, () -> this.board.cookinganims$cut(knife, player));
                  if (results == null) {
                     break;
                  }

                  pieces.addAll(results);
               }

               if (toolSlot < 0) {
                  player.inventoryMenu.setCarried(tool.isEmpty() ? ItemStack.EMPTY : tool);
               } else {
                  player.getInventory().setItem(toolSlot, tool.isEmpty() ? ItemStack.EMPTY : tool);
               }

               pieces.forEach(piece -> give(player, piece));
               if (done == 0) {
                  refuse(station);
               } else {
                  chopped.putInt("count", done);
                  chopped.putBoolean("done", true);
                  station.effect(CuttingBoardStation.EFFECT_CHOPPED, "item", chopped);
               }
            }
         }
      } else {
         refuse(station);
      }
   }

   private void blow(StationContext station, Player player, float at, float atX) {
      ItemStack tool = player.inventoryMenu.getCarried();
      int toolSlot = -1;
      if (!ChoppingBlockStation.isAxe(tool)) {
         toolSlot = tool.isEmpty() ? ChoppingBlockStation.axeSlot(player.getInventory()) : -1;
         if (toolSlot < 0) {
            refuse(station);
            return;
         }

         tool = player.getInventory().getItem(toolSlot);
      }

      String axeId = BuiltInRegistries.ITEM.getKey(tool.getItem()).toString();
      CompoundTag struck = new CompoundTag();
      struck.putFloat("at", Clamp.clamp(at, 0.0F, 16.0F));
      if (!Float.isNaN(atX)) {
         struck.putFloat("at_x", Clamp.clamp(atX, 0.0F, 16.0F));
      }

      struck.putFloat("spot", this.spots[this.marks]);
      struck.putFloat("angle", this.angles[this.marks]);
      struck.putString("tool", axeId);
      this.marks++;
      if (this.marks < this.plan.marks()) {
         station.effect(CuttingBoardStation.EFFECT_CHOPPED, "item", struck);
      } else {
         this.split(station, player, tool, toolSlot, struck);
      }
   }

   private void split(StationContext station, Player player, ItemStack axe, int toolSlot, CompoundTag struck) {
      List<ItemStack> planks = CaughtDrops.catching(false, () -> this.stump.cookinganims$split(axe, player));
      if (planks == null) {
         this.restart(station);
         refuse(station);
      } else {
         if (toolSlot < 0) {
            player.inventoryMenu.setCarried(axe.isEmpty() ? ItemStack.EMPTY : axe);
         } else {
            player.getInventory().setItem(toolSlot, axe.isEmpty() ? ItemStack.EMPTY : axe);
         }

         planks.forEach(piece -> give(player, piece.copy()));
         this.cutting = this.board.cookinganims$stored().copyWithCount(1);
         this.restart(station);
         struck.putInt("count", 1);
         struck.putBoolean("done", true);
         station.effect(CuttingBoardStation.EFFECT_CHOPPED, "item", struck);
      }
   }

   private void take(StationContext station, Player player) {
      StationState state = station.state();
      List<ItemStack> layers = layers(state);
      if (!layers.isEmpty()) {
         SlotRef top = SlotRef.of("layers", layers.size() - 1);
         ItemStack taken = state.getItem(top);
         taken(station, taken, layers.size() - 1, false);
         give(player, taken);
         state.setItem(top, ItemStack.EMPTY);
      } else {
         ItemStack onBoard = this.board.cookinganims$stored();
         if (!onBoard.isEmpty()) {
            this.clear(station, player, onBoard);
         }
      }
   }

   private void assemble(StationContext station, Player player) {
      StationState state = station.state();
      List<ItemStack> layers = layers(state);
      Optional<AssemblyRecipes.Assembly> dish = this.stump != null ? Optional.empty() : Assembling.dishOf(layers, station.level(), this.picked);
      Assembling.Made made = dish.<Assembling.Made>map(it -> Assembling.make(it, layers, station.level(), 16)).orElse(null);
      if (made != null && made.rounds() != 0) {
         for (int i = 0; i < 9; i++) {
            state.setItem(SlotRef.of("layers", i), ItemStack.EMPTY);
         }

         made.layers().forEach(left -> give(player, left));
         made.leftovers().forEach(left -> give(player, left));

         for (ItemStack result : made.dishes()) {
            result.onCraftedBy(player, result.getCount());
            ItemStack onBoard = this.board.cookinganims$stored();
            if (onBoard.isEmpty() || ItemStack.isSameItemSameComponents(onBoard, result)) {
               int room = Math.min(result.getMaxStackSize(), this.board.cookinganims$maxStack()) - onBoard.getCount();
               int there = Math.max(0, Math.min(room, result.getCount()));
               if (there > 0) {
                  this.setOnBoard(result.copyWithCount(onBoard.getCount() + there));
                  result.shrink(there);
               }
            }

            give(player, result);
         }

         CompoundTag how = new CompoundTag();
         ListTag from = new ListTag();
         layers.forEach(layer -> from.add(ItemNbt.save(layer.copyWithCount(1), station.level().registryAccess())));
         how.put("layers", from);
         how.putString("finish", dish.get().finish().name());
         how.putBoolean("block", dish.get().isBlock());
         station.effect(CuttingBoardStation.EFFECT_ASSEMBLED, "item", how);
      } else {
         refuse(station);
      }
   }

   private static void refuse(StationContext station) {
      refuse(station, ItemStack.EMPTY, false);
   }

   private static void refuse(StationContext station, ItemStack stack, boolean quiet) {
      if (!quiet) {
         CompoundTag data = new CompoundTag();
         if (!stack.isEmpty()) {
            data.put("stack", ItemNbt.save(stack.copyWithCount(1), station.level().registryAccess()));
         }

         station.effect(CuttingBoardStation.EFFECT_REFUSED, "surface", data);
      }
   }

   private static void taken(StationContext station, ItemStack stack, int layer, boolean carved) {
      CompoundTag data = new CompoundTag();
      data.put("stack", ItemNbt.save(stack, station.level().registryAccess()));
      data.putInt("at", layer);
      if (carved) {
         data.putBoolean("carved", true);
      }

      station.effect(CuttingBoardStation.EFFECT_TAKEN, "surface", data);
   }

   private void restart(StationContext station) {
      this.marks = 0;
      ItemStack onBoard = this.board.cookinganims$stored();
      this.plan = onBoard.isEmpty()
         ? new Cutting.Plan(1, Cutting.Style.ACROSS)
         : (
            this.stump != null && ChoppingBlockStation.splits(station.level(), onBoard)
               ? ChoppingBlockStation.SPLIT_PLAN
               : Cutting.plan(station.level(), onBoard, this.chosenCut(onBoard))
         );
      RandomSource random = station.level().getRandom();
      int count = this.plan.marks();
      float room = 0.6F / count;
      float turn = random.nextFloat() * (float) Math.PI;

      for (int mark = 0; mark < count; mark++) {
         switch (this.plan.style()) {
            case WEDGES:
               this.spots[mark] = 0.5F;
               this.angles[mark] = turn + mark * (float) Math.PI / count;
               break;
            case STRAIGHT:
            case STRIPS:
               float span = this.plan.style() == Cutting.Style.STRIPS ? 0.5F : 1.0F;
               this.spots[mark] = 0.5F + ((mark + 1.0F) / (count + 1.0F) - 0.5F) * span;
               this.angles[mark] = 0.0F;
               break;
            case ACROSS:
               float even = 0.2F + (mark + 0.5F) * room;
               float stray = count == 1 ? 0.15F : room * 0.2F;
               this.spots[mark] = even + Mth.nextFloat(random, -stray, stray);
               this.angles[mark] = Mth.nextFloat(random, -1.0F, 1.0F);
         }
      }

      if (this.plan.style() == Cutting.Style.ACROSS) {
         for (int attempt = 0; attempt < 30 && this.crosses(count); attempt++) {
            for (int mark = 0; mark < count; mark++) {
               this.angles[mark] = Mth.nextFloat(random, -1.0F, 1.0F);
            }
         }

         if (this.crosses(count)) {
            Arrays.fill(this.angles, 0, count, this.angles[0]);
         }

         for (int mark = count - 1; mark > 0; mark--) {
            int other = random.nextInt(mark + 1);
            float spot = this.spots[mark];
            this.spots[mark] = this.spots[other];
            this.spots[other] = spot;
            float angle = this.angles[mark];
            this.angles[mark] = this.angles[other];
            this.angles[other] = angle;
         }
      }
   }

   private boolean crosses(int count) {
      for (int a = 0; a < count; a++) {
         for (int b = a + 1; b < count; b++) {
            if (crossOnTheItem(this.spots[a], this.angles[a] * 0.61086524F, this.spots[b], this.angles[b] * 0.61086524F)) {
               return true;
            }
         }
      }

      return false;
   }

   public static boolean crossOnTheItem(float spotA, float angleA, float spotB, float angleB) {
      float ax = Mth.cos(angleA);
      float az = Mth.sin(angleA);
      float bx = Mth.cos(angleB);
      float bz = Mth.sin(angleB);
      float across = ax * bz - az * bx;
      if (Math.abs(across) < 1.0E-4F) {
         return false;
      }

      float t = (0.0F * bz - (spotB - spotA) * bx) / across;
      float x = 0.5F + t * ax;
      float z = spotA + t * az;
      return x >= 0.0F && x <= 1.0F && z >= 0.0F && z <= 1.0F;
   }

   public Cutting.Plan plan() {
      return this.plan;
   }

   public float[] spots() {
      return (float[])this.spots.clone();
   }

   public float[] angles() {
      return (float[])this.angles.clone();
   }

   private void setOnBoard(ItemStack stack) {
      if (this.board.cookinganims$blockEntity().getLevel() != null && !this.board.cookinganims$blockEntity().getLevel().isClientSide()) {
         this.board.cookinganims$setCarving(false);
      }

      this.board.cookinganims$store(stack);
   }

   private static void putBack(Player player, int from, ItemStack stack) {
      if (from >= 0) {
         player.getInventory().setItem(from, stack.isEmpty() ? ItemStack.EMPTY : stack);
      } else {
         player.inventoryMenu.setCarried(stack.isEmpty() ? ItemStack.EMPTY : stack);
      }
   }

   private static void give(Player player, ItemStack stack) {
      while (!stack.isEmpty()) {
         ItemStack part = stack.split(stack.getMaxStackSize());
         if (!player.getInventory().add(part)) {
            player.drop(part, false);
         }
      }
   }

   private void publish(StationContext station) {
      StationState state = station.state();
      CompoundTag data = new CompoundTag();
      if (this.marks > 0) {
         data.putInt("marks", this.marks);
      }

      if (!this.board.cookinganims$stored().isEmpty() && layers(state).isEmpty()) {
         ListTag where = new ListTag();
         ListTag how = new ListTag();

         for (int mark = 0; mark < this.plan.marks(); mark++) {
            where.add(FloatTag.valueOf(this.spots[mark]));
            how.add(FloatTag.valueOf(this.angles[mark]));
         }

         data.put("spots", where);
         data.put("angles", how);
         Identifier chosen = this.chosenCut(this.board.cookinganims$stored());
         if (chosen != null) {
            data.putString("cut", chosen.toString());
         }
      }

      Assembling.dishOf(layers(state), station.level(), this.picked)
         .ifPresent(dish -> data.putString("dish", BuiltInRegistries.ITEM.getKey(dish.result().getItem()).toString()));
      if (!data.equals(state.data())) {
         state.setData(data);
      }
   }
}
