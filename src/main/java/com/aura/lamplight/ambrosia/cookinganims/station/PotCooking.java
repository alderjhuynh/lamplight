package com.aura.lamplight.ambrosia.cookinganims.station;

import com.aura.lamplight.ambrosia.cookinganims.Clamp;
import com.aura.lamplight.ambrosia.cookinganims.CookingAnimsConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import com.aura.lamplight.ambrosia.cookinganims.delight.CookingPotRecipe;

public final class PotCooking {
   private static final String BY_HAND = "lamplight:by_hand";
   private static final String BONUS = "lamplight:bonus";
   private static final int AWAY = 40;
   private static final int HERE = 2;
   private final KitchenPot pot;
   private final StirSkill skill = new StirSkill();
   private long stirredUntil;
   private int grade;
   private int bonus;
   private int batch;
   private float saved;
   private float pace;
   private boolean serving;
   private RecipeHolder<CookingPotRecipe> cooking;
   private ItemStack made = ItemStack.EMPTY;
   private int mealBefore;
   private boolean byHand;
   private long attendedAt = -4611686018427387904L;
   private int fed;
   private boolean handFed;
   private int setsSaved;
   private long savedAt;
   private float bonusCarried;
   private final List<ItemStack> leftovers = new ArrayList<>();
   private boolean throwingOut;

   public PotCooking(KitchenPot pot) {
      this.pot = pot;
   }

   public void stir(long until) {
      this.stirredUntil = until;
   }

   public boolean isStirred(long gameTime) {
      return gameTime < this.stirredUntil;
   }

   public StirSkill skill() {
      return this.skill;
   }

   public int grade() {
      return this.grade;
   }

   public int bonus() {
      return this.bonus;
   }

   public int takeSaved() {
      int taken = this.level() != null && this.level().getGameTime() - this.savedAt <= 2L ? this.setsSaved : 0;
      this.setsSaved = 0;
      return taken;
   }

   public void attend(long gameTime) {
      this.attendedAt = gameTime;
   }

   public void feedByHand() {
      this.handFed = true;
   }

   private Level level() {
      return this.pot.cookinganims$blockEntity().getLevel();
   }

   private boolean attended() {
      return this.level() != null && this.level().getGameTime() - this.attendedAt <= 40L;
   }

   private boolean here() {
      return this.level() != null && this.level().getGameTime() - this.attendedAt <= 2L;
   }

   public void watchFood(long gameTime) {
      int count = 0;

      for (int slot = 0; slot < this.pot.cookinganims$slots(); slot++) {
         count += this.pot.cookinganims$getItem(slot).getCount();
      }

      if (this.fed >= 0 && count > this.fed) {
         this.byHand = this.handFed;
      }

      this.handFed = false;
      this.fed = count;
      this.throwOutForgotten(gameTime);
   }

   public boolean keepLeftover(ItemStack remainder) {
      if (!this.throwingOut && this.here()) {
         this.leftovers.add(remainder.copy());
         return true;
      } else {
         return false;
      }
   }

   private void throwOutForgotten(long gameTime) {
      if (!this.leftovers.isEmpty() && gameTime - this.attendedAt > 2L) {
         this.throwingOut = true;

         try {
            this.leftovers.forEach(this.pot::cookinganims$throwOut);
         } finally {
            this.throwingOut = false;
         }

         this.leftovers.clear();
      }
   }

   public List<ItemStack> takeLeftovers() {
      List<ItemStack> taken = List.copyOf(this.leftovers);
      this.leftovers.clear();
      return taken;
   }

   public void save(ValueOutput tag) {
      if (this.byHand) {
         tag.putBoolean("lamplight:by_hand", true);
      }

      if (this.bonusCarried > 0.0F) {
         tag.putFloat("lamplight:bonus", this.bonusCarried);
      }
   }

   public void load(ValueInput tag) {
      this.byHand = tag.getBooleanOr("lamplight:by_hand", false);
      this.bonusCarried = tag.getFloatOr("lamplight:bonus", 0.0F);
      this.fed = -1;
   }

   public boolean beforeCooking(RecipeHolder<CookingPotRecipe> recipe) {
      this.cooking = null;
      if (this.level() != null && !this.serving && this.pot.cookinganims$isOurs()) {
         boolean stirred = this.isStirred(this.level().getGameTime());
         boolean farmersDelightsWay = !stirred && (!this.byHand || !this.attended() || !CookingAnimsConfig.stirringRequired() || this.pot.cookinganims$isInMenu());
         if (farmersDelightsWay) {
            this.keepTimeAt(1.0F);
            this.batch = 0;
            return true;
         }

         ItemStack cooked = this.pot.cookinganims$cooked((CookingPotRecipe)recipe.value());
         int now = PotLogic.batch(this.pot, (CookingPotRecipe)recipe.value(), cooked);
         this.keepTimeAt(PotLogic.speed(now));
         this.batch = now;
         if (!stirred) {
            return false;
         }

         this.saved = this.saved + (PotLogic.speed(now) - 1.0F);
         int whole = (int)this.saved;
         this.saved -= whole;
         this.pot.cookinganims$setCookTime(this.pot.cookinganims$cookTime() + whole);
         this.cooking = recipe;
         this.made = cooked;
         this.mealBefore = this.pot.cookinganims$meal().getCount();
         return true;
      } else {
         return true;
      }
   }

   private void keepTimeAt(float now) {
      int total = this.pot.cookinganims$cookTimeTotal();
      if (this.pace > 0.0F && now != this.pace && total > 0) {
         this.pot.cookinganims$setCookTime(Math.min(total - 1, Math.round(this.pot.cookinganims$cookTime() * now / this.pace)));
      }

      this.pace = now;
   }

   public int timeFor(int recipeTicks) {
      return this.pot.cookinganims$isOurs() ? CookingAnimsConfig.scaled(recipeTicks, CookingAnimsConfig.cookingPotTime()) : recipeTicks;
   }

   public void afterCooking() {
      RecipeHolder<CookingPotRecipe> recipe = this.cooking;
      this.cooking = null;
      if (recipe != null && !this.serving && this.level() != null && this.pot.cookinganims$isOurs()) {
         ItemStack result = this.made;
         this.made = ItemStack.EMPTY;
         ItemStack meal = this.pot.cookinganims$meal();
         if (!result.isEmpty() && ItemStack.isSameItemSameComponents(meal, result) && meal.getCount() > this.mealBefore) {
            this.serveTheBatch(recipe, result, meal);
         }
      }
   }

   private void serveTheBatch(RecipeHolder<CookingPotRecipe> recipe, ItemStack result, ItemStack meal) {
      int room = Math.max(1, (result.getMaxStackSize() - meal.getCount()) / result.getCount() + 1);
      int left = Math.min(room, this.batch);
      this.grade = this.skill.grade(this.level().getGameTime());
      int cooked = 1;
      int servings = Math.min(room, 1 + PotLogic.bonus(1, this.grade, this.bonusCarried));

      for (int size = 2; size <= left; size++) {
         int made = Math.min(room, size + PotLogic.bonus(size, this.grade, this.bonusCarried));
         if (made > servings) {
            cooked = size;
            servings = made;
         }
      }

      this.serving = true;

      try {
         for (int i = 1; i < cooked; i++) {
            this.pot.cookinganims$setCookTime(this.pot.cookinganims$cookTimeTotal() - 1);
            this.pot.cookinganims$cookOnce(recipe);
         }
      } finally {
         this.serving = false;
      }

      if (servings > cooked) {
         ItemStack more = this.pot.cookinganims$meal();
         this.pot.cookinganims$setItem(this.pot.cookinganims$slots(),
               more.copyWithCount(more.getCount() + (servings - cooked) * result.getCount()));
      }

      this.bonus = servings - cooked;
      this.setsSaved = this.here() ? Math.max(0, left - cooked) : 0;
      this.savedAt = this.level().getGameTime();
      float earned = this.bonusCarried + cooked * PotLogic.bonusRate(this.grade) - (servings - cooked);
      this.bonusCarried = Clamp.clamp(earned, 0.0F, 0.999F);
      this.pot.cookinganims$setCookTime(0);
      this.saved = 0.0F;
      this.batch = 0;
   }
}
