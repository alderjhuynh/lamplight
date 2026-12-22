package com.aura.lamplight.ambrosia.cookinganims.station;

import com.aura.lamplight.ambrosia.stations.api.state.SlotRef;
import com.aura.lamplight.ambrosia.stations.api.state.SlotStorage;
import com.aura.lamplight.ambrosia.stations.api.state.StationState;
import com.aura.lamplight.ambrosia.stations.api.state.TankContents;
import com.aura.lamplight.ambrosia.stations.api.station.StationContext;
import com.aura.lamplight.ambrosia.stations.api.station.StationLogic;
import com.aura.lamplight.ambrosia.cookinganims.Clamp;
import com.aura.lamplight.ambrosia.cookinganims.CookingAnimsConfig;
import com.aura.lamplight.ambrosia.cookinganims.CookingAnims;
import com.aura.lamplight.ambrosia.cookinganims.KitchenTags;
import com.aura.lamplight.ambrosia.cookinganims.RecipeParts;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import com.aura.lamplight.ambrosia.cookinganims.delight.CookingPotRecipe;

public final class PotLogic implements StationLogic {
   private static final int BROTH_BASE = 58;
   private static final int BROTH_PER_STACK = 6;
   private static final int SOUP_BASE = 74;
   private static final int SOUP_PER_SERVING = 5;
   private static final int STIR_TICKS = 40;
   private static final float PACE = 1.5F;
   private static final int SLOWEST_BATCH = 16;
   private static final int SPOON_FREE = 10;
   private static final int SECOND_STAR = 8;
   private static final int THIRD_STAR = 32;
   private final KitchenPot pot;
   private final ScrollPot scrolls;
   private final PotCooking cooking;
   private boolean unsorted;
   private UUID cook;
   private long stirredAt = -4611686018427387904L;
   private final ItemStack[] resultFor;
   private ItemStack resultMade = ItemStack.EMPTY;
   private CookingPotRecipe recipeMade;
   private Identifier resultSchool;
   private String resultBase;
   private Identifier wanted;

   public PotLogic(StationContext station) {
      this.pot = (KitchenPot)station.blockEntity();
      this.cooking = this.pot.cookinganims$cooking();
      this.resultFor = new ItemStack[this.pot.cookinganims$slots()];
      StationState state = station.state();
      state.bindSlots("ingredients", storage(this.pot, 0, this.pot.cookinganims$slots()));
      state.bindSlots("meal", storage(this.pot, this.pot.cookinganims$slots(), 1));
      state.bindSlots("served", storage(this.pot, this.pot.cookinganims$slots() + 2, 1));
      this.scrolls = ScrollPot.of(this.pot.cookinganims$blockEntity());
      if (this.scrolls != null) {
         state.bindSlots("scroll", new SlotStorage() {
            public int size() {
               return 1;
            }

            public ItemStack get(int index) {
               return PotLogic.this.scrolls.cookinganims$scroll();
            }

            public void set(int index, ItemStack stack) {
               PotLogic.this.scrolls.cookinganims$setScroll(stack);
            }
         });
      }
   }

   private static SlotStorage storage(final KitchenPot pot, final int start, final int count) {
      return new SlotStorage() {
         public int size() {
            return count;
         }

         public ItemStack get(int index) {
            return pot.cookinganims$getItem(start + index);
         }

         public void set(int index, ItemStack stack) {
            pot.cookinganims$setItem(start + index, stack);
         }
      };
   }

   public void onOpen(StationContext station, Player player) {
      this.cooking.attend(station.level().getGameTime());
      if (!this.isStirring(station)) {
         this.cook = player.getUUID();
      }

      this.refresh(station);
   }

   private boolean isStirring(StationContext station) {
      return station.level().getGameTime() - this.stirredAt < 10L;
   }

   private Player cook(StationContext station) {
      return this.cook == null ? null : station.level().getPlayerByUUID(this.cook);
   }

   public void onSlotChanged(StationContext station, SlotRef slot) {
      this.unsorted = true;
      if (slot.group().equals("ingredients") && !station.level().isClientSide()) {
         this.cooking.feedByHand();
      }
   }

   public void tick(StationContext station) {
      if (!station.level().isClientSide()) {
         this.cooking.attend(station.level().getGameTime());
      }

      if (this.wanted != null && PotRecipes.kinds(this.pot).isEmpty()) {
         this.wanted = null;
      }

      if (this.unsorted && !station.level().isClientSide()) {
         this.unsorted = false;
         this.shareOut(station);
      }

      if (!station.level().isClientSide()) {
         this.giveBackSaved(station);
         this.giveBackLeftovers(station);
      }

      this.refresh(station);
   }

   private void giveBackLeftovers(StationContext station) {
      List<ItemStack> leftovers = this.cooking.takeLeftovers();
      if (!leftovers.isEmpty()) {
         Player to = null;

         for (Player user : station.users()) {
            if (to == null || user.getUUID().equals(this.cook)) {
               to = user;
            }
         }

         for (ItemStack leftover : leftovers) {
            if (to == null) {
               Containers.dropItemStack(station.level(), station.pos().getX() + 0.5, station.pos().getY() + 1.0, station.pos().getZ() + 0.5, leftover);
            } else if (!to.getInventory().add(leftover)) {
               to.drop(leftover, false);
            }
         }
      }
   }

   private void giveBackSaved(StationContext station) {
      int saved = this.cooking.takeSaved();
      Player cook = saved <= 0 ? null : station.users().stream().filter(user -> user.getUUID().equals(this.cook)).findFirst().orElse(null);
      if (cook != null) {
         for (int i = 0; i < this.pot.cookinganims$slots(); i++) {
            ItemStack stack = this.pot.cookinganims$getItem(i);
            if (!stack.isEmpty()) {
               ItemStack back = stack.copyWithCount(Math.min(saved, stack.getCount()));
               this.pot.cookinganims$setItem(i, stack.copyWithCount(stack.getCount() - back.getCount()));
               if (!cook.getInventory().add(back)) {
                  cook.drop(back, false);
               }
            }
         }
      }
   }

   private void shareOut(StationContext station) {
      List<ItemStack> kinds = PotRecipes.kinds(this.pot);
      List<ItemStack> inPot = new ArrayList<>();

      for (int i = 0; i < this.pot.cookinganims$slots(); i++) {
         inPot.add(this.pot.cookinganims$getItem(i));
      }

      Identifier found = this.pot.cookinganims$findRecipe(station.level(), inPot).map(holder -> holder.id().identifier()).orElse(null);
      PotRecipes.Choice choice = this.choose(station, kinds, found, !station.users().isEmpty());
      if (choice != null) {
         List<ItemStack> rest = lay(this.pot, kinds, choice.parts());
         if (!rest.isEmpty()) {
            this.handBack(station, rest);
         }
      }
   }

   private PotRecipes.Choice choose(StationContext station, List<ItemStack> kinds, Identifier found, boolean overflow) {
      List<RecipeHolder<CookingPotRecipe>> recipes = this.pot.cookinganims$recipes(station.level());
      PotRecipes.Choice choice;
      if (this.scrolls == null) {
         choice = PotRecipes.choose(recipes, kinds, this.pot.cookinganims$slots(), this.wanted, found, overflow);
      } else {
         Identifier school = this.scrolls.cookinganims$school();
         List<RecipeHolder<CookingPotRecipe>> allowed = recipes.stream()
            .filter(
               recipe -> this.scrolls.cookinganims$schoolFor((CookingPotRecipe)recipe.value()) == null
                  || this.scrolls.cookinganims$schoolFor((CookingPotRecipe)recipe.value()).equals(school)
            )
            .toList();
         List<RecipeHolder<CookingPotRecipe>> own = allowed.stream()
            .filter(recipe -> this.scrolls.cookinganims$isOwnRecipe((CookingPotRecipe)recipe.value()))
            .toList();
         List<RecipeHolder<CookingPotRecipe>> others = allowed.stream()
            .filter(recipe -> !this.scrolls.cookinganims$isOwnRecipe((CookingPotRecipe)recipe.value()))
            .toList();
         choice = PotRecipes.choose(own, kinds, this.pot.cookinganims$slots(), this.wanted, found, false);
         if (choice == null) {
            choice = PotRecipes.choose(others, kinds, this.pot.cookinganims$slots(), this.wanted, found, false);
         }

         if (choice == null && overflow) {
            choice = PotRecipes.choose(own, kinds, this.pot.cookinganims$slots(), this.wanted, found, true);
         }

         if (choice == null && overflow) {
            choice = PotRecipes.choose(others, kinds, this.pot.cookinganims$slots(), this.wanted, found, true);
         }
      }

      return choice;
   }

   private void offer(StationContext station, Player player, boolean one) {
      List<ItemStack> inPot = new ArrayList<>();

      for (int i = 0; i < this.pot.cookinganims$slots(); i++) {
         inPot.add(this.pot.cookinganims$getItem(i));
      }

      Identifier found = this.pot.cookinganims$findRecipe(station.level(), inPot).map(holder -> holder.id().identifier()).orElse(null);
      if (StationRecipes.offerCarried(station, this, player, "ingredients", storage(this.pot, 0, this.pot.cookinganims$slots()), one, kinds -> {
         PotRecipes.Choice choice = this.choose(station, kinds, found, true);
         return choice == null ? null : choice.parts();
      })) {
         this.cooking.feedByHand();
         this.unsorted = true;
      }
   }

   private void handBack(StationContext station, List<ItemStack> rest) {
      Player to = null;

      for (Player user : station.users()) {
         if (to == null || user.getUUID().equals(this.cook)) {
            to = user;
         }
      }

      for (ItemStack kind : rest) {
         for (int count = kind.getCount(); count > 0; count -= kind.getMaxStackSize()) {
            ItemStack stack = kind.copyWithCount(Math.min(count, kind.getMaxStackSize()));
            if (!to.getInventory().add(stack)) {
               to.drop(stack, false);
            }
         }
      }
   }

   private static List<ItemStack> lay(KitchenPot pot, List<ItemStack> kinds, int[] parts) {
      return StationRecipes.lay(storage(pot, 0, pot.cookinganims$slots()), kinds, parts);
   }

   public boolean mayTake(StationContext station, Player player, SlotRef slot) {
      return !slot.equals(CookingPotStation.MEAL_SLOT);
   }

   public boolean mayPlace(StationContext station, Player player, SlotRef slot, ItemStack stack) {
      if (this.scrolls != null && (slot.group().equals("scroll") || this.scrolls.cookinganims$isScroll(stack))) {
         return slot.group().equals("scroll") && this.scrolls.cookinganims$isScroll(stack);
      }

      boolean serves = this.pot.cookinganims$servesIn(stack);

      for (RecipeHolder<CookingPotRecipe> holder : this.pot.cookinganims$recipes(station.level())) {
         CookingPotRecipe recipe = (CookingPotRecipe)holder.value();
         if (RecipeParts.ingredients(recipe).stream().anyMatch(ingredient -> ingredient.test(stack))) {
            return true;
         }

         serves |= ItemStack.isSameItem(RecipeParts.container(recipe), stack);
      }

      return !serves;
   }

   public static boolean takesAnything(CookingPotRecipe recipe) {
      return RecipeParts.ingredients(recipe).stream().allMatch(Ingredient::isEmpty);
   }

   public static boolean offered(List<CookingPotRecipe> recipes, ItemStack stack) {
      boolean anything = false;

      for (CookingPotRecipe recipe : recipes) {
         if (ItemStack.isSameItem(RecipeParts.container(recipe), stack)
            || RecipeParts.ingredients(recipe).stream().anyMatch(ingredient -> ingredient.test(stack))) {
            return true;
         }

         anything |= takesAnything(recipe);
      }

      return anything;
   }

   public static ItemStack cooked(KitchenPot pot, CookingPotRecipe recipe) {
      return pot.cookinganims$cooked(recipe);
   }

   private static int servingsLeft(KitchenPot pot, CookingPotRecipe recipe) {
      List<ItemStack> stacks = new ArrayList<>();
      int left = Integer.MAX_VALUE;

      for (int i = 0; i < pot.cookinganims$slots(); i++) {
         ItemStack stack = pot.cookinganims$getItem(i);
         if (!stack.isEmpty()) {
            stacks.add(stack);
            left = Math.min(left, stack.getCount());
         }
      }

      if (stacks.isEmpty()) {
         return 0;
      }

      while (left > 0 && !makes(RecipeParts.ingredients(recipe), stacks, left)) {
         left--;
      }

      return left;
   }

   static boolean makes(List<Ingredient> ingredients, List<ItemStack> stacks, int times) {
      int[] room = new int[stacks.size()];

      for (int i = 0; i < room.length; i++) {
         room[i] = stacks.get(i).getCount();
      }

      int[][] taken = new int[ingredients.size()][stacks.size()];

      for (int ingredient = 0; ingredient < ingredients.size(); ingredient++) {
         if (!ingredients.get(ingredient).isEmpty()) {
            for (int n = 0; n < times; n++) {
               if (!take(ingredient, ingredients, stacks, room, taken, new boolean[ingredients.size()])) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   private static boolean take(int ingredient, List<Ingredient> ingredients, List<ItemStack> stacks, int[] room, int[][] taken, boolean[] seen) {
      seen[ingredient] = true;

      for (int stack = 0; stack < stacks.size(); stack++) {
         if (ingredients.get(ingredient).test(stacks.get(stack)) && room[stack] > 0) {
            room[stack]--;
            taken[ingredient][stack]++;
            return true;
         }
      }

      for (int stack = 0; stack < stacks.size(); stack++) {
         if (ingredients.get(ingredient).test(stacks.get(stack))) {
            for (int other = 0; other < ingredients.size(); other++) {
               if (!seen[other] && taken[other][stack] > 0 && take(other, ingredients, stacks, room, taken, seen)) {
                  taken[other][stack]--;
                  taken[ingredient][stack]++;
                  return true;
               }
            }
         }
      }

      return false;
   }

   public static int batch(KitchenPot pot, CookingPotRecipe recipe) {
      return batch(pot, recipe, cooked(pot, recipe));
   }

   public static int batch(KitchenPot pot, CookingPotRecipe recipe, ItemStack result) {
      ItemStack meal = pot.cookinganims$meal();
      if (!result.isEmpty() && (meal.isEmpty() || ItemStack.isSameItemSameComponents(meal, result))) {
         int room = (result.getMaxStackSize() - meal.getCount()) / result.getCount();
         return Math.max(0, Math.min(CookingAnimsConfig.cookingPotBatch(), Math.min(pot.cookinganims$servingsLimit(), Math.min(servingsLeft(pot, recipe), room))));
      } else {
         return 0;
      }
   }

   public static float speed(int batch) {
      return 1.5F / (float)Math.sqrt(Clamp.clamp(batch, 1, 16));
   }

   public static int openStars(Player player, ItemStack dish) {
      return player instanceof ServerPlayer server && !dish.isEmpty() ? openStars(server.getStats().getValue(Stats.ITEM_CRAFTED.get(dish.getItem()))) : 1;
   }

   public static int openStars(int made) {
      return made >= 32 ? 3 : (made >= 8 ? 2 : 1);
   }

   public static float nextStar(int made) {
      return made >= 32 ? 1.0F : (made >= 8 ? (made - 8) / 24.0F : made / 8.0F);
   }

   public static int bonusPercent(int stars) {
      return stars >= 3 ? 50 : (stars == 2 ? 25 : 0);
   }

   public static float bonusRate(int stars) {
      return bonusPercent(stars) / 100.0F;
   }

   public static int bonus(int cooked, int stars, float carried) {
      return Mth.floor(cooked * bonusRate(stars) + carried + 1.0E-4F);
   }

   public static boolean hasFood(KitchenPot pot) {
      for (int slot = 0; slot <= pot.cookinganims$slots(); slot++) {
         if (!pot.cookinganims$getItem(slot).isEmpty()) {
            return true;
         }
      }

      return false;
   }

   public void onTaken(StationContext station, Player player, SlotRef slot, ItemStack stack) {
      if (slot.equals(CookingPotStation.SERVED_SLOT)) {
         this.served(station, player, stack);
      }
   }

   private void served(StationContext station, Player player, ItemStack stack) {
      stack.onCraftedBy(player, stack.getCount());
      this.pot.cookinganims$awardRecipes(player);
   }

   public void onCustomAction(StationContext station, Player player, String action, CompoundTag data) {
      if ("offer".equals(action)) {
         this.offer(station, player, data.getBooleanOr("one", false));
      } else if ("scoop".equals(action)) {
         if (data.getBooleanOr("from_inventory", false)) {
            this.scoopFromInventory(station, player, data.getBooleanOr("all", false));
         } else {
            this.scoop(station, player, data.getBooleanOr("all", false));
         }
      } else if ("fill".equals(action)) {
         Identifier id = Identifier.tryParse(data.getStringOr("dish", ""));
         this.pot
            .cookinganims$recipes(station.level())
            .stream()
            .filter(recipe -> recipe.id().identifier().equals(id))
            .findFirst()
            .ifPresent(recipe -> this.fill(station, player, (RecipeHolder<CookingPotRecipe>)recipe, data.getBooleanOr("all", false) ? 16 : 1));
      } else if ("take_back".equals(action)) {
         this.takeBack(player);
      } else if ("hang".equals(action)) {
         this.hang(player, data.getBooleanOr("from_hand", false));
      } else if ("stir".equals(action)) {
         long now = station.level().getGameTime();
         if (this.isStirring(station) && !player.getUUID().equals(this.cook)) {
            return;
         }

         this.stirredAt = now;
         this.cooking.stir(now + 40L);
         float x = spoon(data.getFloatOr("x", 0.0F));
         float z = spoon(data.getFloatOr("z", 0.0F));
         ItemStack dish = this.result(station);
         this.cook = player.getUUID();
         float at = data.contains("at") && Float.isFinite(data.getFloatOr("at", 0.0F)) ? data.getFloatOr("at", 0.0F) : Float.NaN;
         this.cooking.skill().move(now, at, x, z, this.pot.cookinganims$isHeated() && this.batch(station) > 0, openStars(player, dish));
         station.state().setControl("spoon_x", x);
         station.state().setControl("spoon_z", z);
      }
   }

   private void hang(Player player, boolean fromHand) {
      ItemStack offered = fromHand ? player.getMainHandItem() : player.inventoryMenu.getCarried();
      if (this.scrolls != null && this.scrolls.cookinganims$isScroll(offered)) {
         ItemStack before = this.scrolls.cookinganims$scroll().copy();
         ItemStack rest = offered.copyWithCount(offered.getCount() - 1);
         this.scrolls.cookinganims$setScroll(offered.copyWithCount(1));
         this.unsorted = true;
         ItemStack back = rest.isEmpty() ? before : rest;
         if (fromHand) {
            player.setItemInHand(InteractionHand.MAIN_HAND, back);
         } else {
            player.inventoryMenu.setCarried(back);
         }

         if (!rest.isEmpty() && !before.isEmpty() && !player.getInventory().add(before)) {
            player.drop(before, false);
         }
      }
   }

   private void hangFor(Player player, CookingPotRecipe recipe) {
      Identifier school = this.scrolls == null ? null : this.scrolls.cookinganims$schoolFor(recipe);
      if (school != null && !school.equals(this.scrolls.cookinganims$school())) {
         Inventory inventory = player.getInventory();
         int slot = this.scrolls.scrollSlot(inventory, school);
         if (slot >= 0) {
            ItemStack before = this.scrolls.cookinganims$scroll().copy();
            ItemStack taken = inventory.getItem(slot);
            inventory.setItem(slot, taken.getCount() > 1 ? taken.copyWithCount(taken.getCount() - 1) : before);
            this.scrolls.cookinganims$setScroll(taken.copyWithCount(1));
            if (taken.getCount() > 1 && !before.isEmpty() && !inventory.add(before)) {
               player.drop(before, false);
            }
         }
      }
   }

   private void takeBack(Player player) {
      for (int i = this.pot.cookinganims$slots() - 1; i >= 0; i--) {
         ItemStack stack = this.pot.cookinganims$getItem(i);
         if (!stack.isEmpty() && sinks(stack)) {
            this.pot.cookinganims$setItem(i, ItemStack.EMPTY);

            for (int count = stack.getCount(); count > 0; count -= stack.getMaxStackSize()) {
               ItemStack back = stack.copyWithCount(Math.min(count, stack.getMaxStackSize()));
               if (!player.getInventory().add(back)) {
                  player.drop(back, false);
               }
            }

            return;
         }
      }
   }

   public static boolean sinks(ItemStack stack) {
      return KitchenTags.is(stack, KitchenTags.POURED) || KitchenTags.is(stack, KitchenTags.CRACKED) || KitchenTags.is(stack, KitchenTags.DISSOLVES);
   }

   private static float spoon(float at) {
      return Float.isFinite(at) ? Clamp.clamp(at, -1.0F, 1.0F) : 0.0F;
   }

   private void fill(StationContext station, Player player, RecipeHolder<CookingPotRecipe> recipe, int sets) {
      StationRecipes.Filled filled = StationRecipes.fill(
         player.getInventory(), PotRecipes.ingredients((CookingPotRecipe)recipe.value()), PotRecipes.kinds(this.pot), this.pot.cookinganims$slots(), sets
      );
      if (filled == null) {
         this.switchTo(station, recipe);
      } else {
         this.wanted = recipe.id().identifier();
         this.pot.cookinganims$cookFirst(this.wanted);
         lay(this.pot, filled.kinds(), filled.parts());
         this.hangFor(player, (CookingPotRecipe)recipe.value());
         this.cooking.feedByHand();
      }
   }

   private void switchTo(StationContext station, RecipeHolder<CookingPotRecipe> recipe) {
      List<ItemStack> kinds = PotRecipes.kinds(this.pot);
      if (!kinds.isEmpty() && !recipe.id().identifier().equals(this.wanted)) {
         Identifier before = this.wanted;
         this.wanted = recipe.id().identifier();
         PotRecipes.Choice choice = this.choose(station, kinds, null, false);
         if (choice != null && choice.recipe().id().identifier().equals(this.wanted)) {
            this.pot.cookinganims$cookFirst(this.wanted);
            lay(this.pot, kinds, choice.parts());
         } else {
            this.wanted = before;
         }
      }
   }

   private void scoop(StationContext station, Player player, boolean all) {
      int scooped = 0;

      boolean filled;
      do {
         ItemStack carried = player.inventoryMenu.getCarried();
         ItemStack serving = this.pot.cookinganims$serve(carried);
         filled = !serving.isEmpty();
         if (filled) {
            scooped++;
            this.served(station, player, serving);
            if (carried.isEmpty()) {
               player.inventoryMenu.setCarried(serving);
            } else if (!player.getInventory().add(serving)) {
               player.drop(serving, false);
            }
         }
      } while (all && filled);

      if (scooped > 0) {
         station.effect(CookingPotStation.EFFECT_SCOOPED, "broth", new CompoundTag());
      }
   }

   private void scoopFromInventory(StationContext station, Player player, boolean all) {
      if (player.inventoryMenu.getCarried().isEmpty()) {
         Inventory inventory = player.getInventory();
         int scooped = 0;

         int slot;
         while ((slot = containerSlot(this.pot, inventory)) >= 0) {
            ItemStack serving = this.pot.cookinganims$serve(inventory.getItem(slot));
            if (serving.isEmpty()) {
               break;
            }

            scooped++;
            this.served(station, player, serving);
            if (!inventory.add(serving)) {
               player.drop(serving, false);
            }

            if (!all) {
               break;
            }
         }

         if (scooped > 0) {
            inventory.setChanged();
            station.effect(CookingPotStation.EFFECT_SCOOPED, "broth", new CompoundTag());
         }
      }
   }

   public static int containerSlot(KitchenPot pot, Inventory inventory) {
      if (pot.cookinganims$meal().isEmpty()) {
         return -1;
      }

      if (!inventory.getSelectedItem().isEmpty() && pot.cookinganims$isContainerValid(inventory.getSelectedItem())) {
         return inventory.getSelectedSlot();
      }

      for (int slot = 0; slot < 36; slot++) {
         if (!inventory.getItem(slot).isEmpty() && pot.cookinganims$isContainerValid(inventory.getItem(slot))) {
            return slot;
         }
      }

      return -1;
   }

   private ItemStack result(StationContext station) {
      this.recipe(station);
      return this.resultMade;
   }

   private CookingPotRecipe recipe(StationContext station) {
      ItemStack[] inPot = station.state().getItems("ingredients");
      Identifier school = this.scrolls == null ? null : this.scrolls.cookinganims$school();
      boolean same = Objects.equals(school, this.resultSchool);
      this.resultSchool = school;
      String base = this.pot.cookinganims$baseKey();
      same &= base.equals(this.resultBase);
      this.resultBase = base;

      for (int i = 0; i < this.resultFor.length && same; i++) {
         same = this.resultFor[i] != null && ItemStack.matches(this.resultFor[i], inPot[i]);
      }

      if (!same) {
         for (int i = 0; i < this.resultFor.length; i++) {
            this.resultFor[i] = inPot[i].copy();
         }

         this.recipeMade = this.pot.cookinganims$findRecipe(station.level(), List.of(inPot)).<CookingPotRecipe>map(RecipeHolder::value).orElse(null);
         this.resultMade = this.recipeMade == null ? ItemStack.EMPTY : this.pot.cookinganims$cooked(this.recipeMade);
      }

      return this.recipeMade;
   }

   private int batch(StationContext station) {
      CookingPotRecipe recipe = this.recipe(station);
      return recipe == null ? 0 : batch(this.pot, recipe);
   }

   private void refresh(StationContext station) {
      StationState state = station.state();
      ContainerData data = this.pot.cookinganims$data();
      int time = data.get(0);
      int total = data.get(1);
      ItemStack dish = this.result(station);
      int batch = this.batch(station);
      float speed = speed(batch);
      float progress = batch > 0 && total > 0 ? Math.min(1.0F, (float)time / total) : 0.0F;
      state.setControl("progress", progress);
      state.setControl("heated", this.pot.cookinganims$isHeated() ? 1.0F : 0.0F);
      long now = station.level().getGameTime();
      boolean stirred = this.cooking.isStirred(now);
      state.setControl("stirring", stirred ? 1.0F : 0.0F);
      if (!station.level().isClientSide()) {
         state.setControl("stars", this.cooking.skill().stars(now));
      }

      if (!stirred) {
         state.setControl("spoon_x", 0.0F);
         state.setControl("spoon_z", 0.0F);
      }

      CompoundTag own = state.data().copy();
      if (!station.level().isClientSide()) {
         own.putString("base", this.pot.cookinganims$baseKey());
      }

      own.putInt("cook_left", Mth.ceil(total * (1.0F - progress) / speed / 20.0F) * 20);
      if (!station.level().isClientSide()) {
         own.putInt("grade", this.cooking.grade());
         own.putInt("bonus", this.cooking.bonus());
         if (!dish.isEmpty()) {
            own.putInt("open_stars", openStars(this.cook(station), dish));
         }
      }

      state.setData(own);
      int stacks = 0;

      for (ItemStack stack : state.getItems("ingredients")) {
         stacks += stack.isEmpty() ? 0 : 1;
      }

      int level = 58 + 6 * stacks;
      if (!this.pot.cookinganims$meal().isEmpty()) {
         level = Math.max(level, Math.min(100, 74 + 5 * this.pot.cookinganims$meal().getCount()));
      }

      state.setTank("broth", TankContents.of(CookingAnims.id("broth"), level));
   }
}
