package com.aura.lamplight.ambrosia.cookinganims;

import com.aura.lamplight.ambrosia.cookinganims.platform.Platform;
import java.io.IOException;
import java.io.StringReader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

public final class CookingAnimsConfig {
   private static final String FILE = "lamplight_cooking.properties";
   private static final float SHORTEST_TIME = 0.1F;
   private static final float LONGEST_TIME = 10.0F;
   public static final int MOST_AT_ONCE = 16;
   private static final String HEADER = String.join(
      "\n",
      "Hands-On Delight. Restart the game or the server after a change.",
      "cooking_pot, cutting_board, skillet, stove: the station of that block. Off, the block works as in Farmer's Delight.",
      "keg: the kegs of Brewin' and Chewin' and Hearth and Harvest as stations, when those mods are there. Off, each keg",
      "  keeps its own menu.",
      "oven, vat: Cultural Delights' oven and vat as stations, when that mod is there, Cooking for Blockheads' oven,",
      "  which keeps its own baking time (its config's ovenCookTimeMultiplier), and Extra Delight's oven, which keeps its",
      "  recipes' times. Off, they keep their own menus.",
      "melting_pot: Extra Delight's melting pot as a station, when that mod is there. Off, it keeps its own menu. It",
      "  keeps its own melting times.",
      "kettle: the kettles of Farmer's Respite and Youkai's Feasts as stations, when those mods are there. Off, each",
      "  kettle is used as before.",
      "grill, basin: Barbeque's Delight's grill and ingredients basin as stations, when that mod is there. Off, they are",
      "  used as before.",
      "cuisine_board: Youkai's Feasts' cuisine board as a station, when that mod is there. Off, it is used as before.",
      "chopping_block: Sable Trees' chopping block (a tree's stump) as a station, when that mod is there. Off, it is used",
      "  as before.",
      "youkai_pots: Youkai's Feasts' small iron pot, short iron pot and stockpot as stations, when that mod is there.",
      "  Off, they are used as before. They keep their own cooking times.",
      "youkai_steamer: Youkai's Feasts' steamer (its pot, racks and lid) as a station, when that mod is there. Off, it is",
      "  used as before. It keeps its own steaming times.",
      "youkai_tank: Youkai's Feasts' fermentation tank as a station, when that mod is there. Off, it is used as before.",
      "  It keeps its own fermenting times.",
      "mixing_bowl: Extra Delight's mixing bowl as a station, when that mod is there. Off, it keeps its own menu.",
      "ed_vat: Extra Delight's vat as a station, when that mod is there. Off, it keeps its own menu. It keeps its own",
      "  aging times. On, it also ages with no containers in it and keeps what it made to be drawn into them.",
      "cask: Hearth and Harvest's cask as a station, when that mod is there. Off, it keeps its own menu. It keeps its own",
      "  aging times (faster in the dark).",
      "youkai_hints: Youkai's Feasts' squares on the right of the screen while one of its blocks is looked at (what it",
      "  takes next, what lies in it and its progress). Off by default.",
      "remove_crafting_recipes: Farmer's Delight's food crafts (sandwiches, salads, rolls, pies, feasts) are made on the",
      "  cutting board only, not in a crafting grid.",
      "  Machines (Create, AE2, Refined Storage) craft them either way.",
      "stirring_required: food a cook puts into the pot waits for the spoon while the cook is at it. Off, it also cooks",
      "  unstirred, Farmer's Delight's way; stirring still cooks the whole pot at once and earns stars.",
      "recipe_book: the recipe book beside the stations. Each player's own: read on their client.",
      "Those are true or false. The cooking times are numbers from 0.1 to 10:",
      "cooking_pot_time: how long food takes in the pot, as a multiple of the usual time: 1.0 as it is, 2.0 twice as",
      "  long, 0.5 half. Every way the pot cooks follows it: stirred, left alone, fed by a hopper or Farmer's Delight's",
      "  menu (Miner's Delight's copper pot too).",
      "skillet_time, stove_time: the same for food fried in the skillet and grilled on the stove at the station.",
      "  Food put in with Farmer's Delight's own right click (sneaking, a player without this mod) keeps its time.",
      "kettle_time: the same for drinks brewed in Farmer's Respite's kettle, however they got into it.",
      "  Youkai's Feasts' kettle keeps its own times.",
      "The recipe book shows the times as they are on the server.",
      "cooking_pot_batch: how many servings a stirred pot cooks at once, a number from 1 to 16. 16 as it is: the whole",
      "  pot together. Lower, the pot is stirred once for each batch of that many, so there is more stirring to do.",
      "cutting_board_batch: how many of a stack the last cut on the board goes through, a number from 1 to 16. 16 as it",
      "  is. 1: every item of a stack is cut on its own."
   );
   private static boolean cookingPot = true;
   private static boolean cuttingBoard = true;
   private static boolean skillet = true;
   private static boolean stove = true;
   private static boolean keg = true;
   private static boolean oven = true;
   private static boolean vat = true;
   private static boolean meltingPot = true;
   private static boolean grill = true;
   private static boolean basin = true;
   private static boolean kettle = true;
   private static boolean cuisineBoard = true;
   private static boolean choppingBlock = true;
   private static boolean youkaiPots = true;
   private static boolean youkaiSteamer = true;
   private static boolean youkaiTank = true;
   private static boolean youkaiHints = false;
   private static boolean mixingBowl = true;
   private static boolean edVat = true;
   private static boolean cask = true;
   private static boolean removeCraftingRecipes = false;
   private static boolean stirringRequired = true;
   private static boolean recipeBook = true;
   private static float cookingPotTime = 1.0F;
   private static float skilletTime = 1.0F;
   private static float stoveTime = 1.0F;
   private static float kettleTime = 1.0F;
   private static int cookingPotBatch = 16;
   private static int cuttingBoardBatch = 16;

   private CookingAnimsConfig() {
   }

   static void load() {
      Path path = Platform.INSTANCE.configDir().resolve("lamplight_cooking.properties");
      Properties values = new Properties();
      boolean unread = false;
      if (Files.exists(path)) {
         try {
            values.load(new StringReader(new String(Files.readAllBytes(path), StandardCharsets.UTF_8)));
         } catch (IOException | IllegalArgumentException exception) {
            CookingAnims.LOGGER.warn("Could not read {}, using the defaults", path, exception);
            unread = true;
         }
      }

      cookingPot = read(values, "cooking_pot", cookingPot);
      cuttingBoard = read(values, "cutting_board", cuttingBoard);
      skillet = read(values, "skillet", skillet);
      stove = read(values, "stove", stove);
      keg = read(values, "keg", keg);
      oven = read(values, "oven", oven);
      vat = read(values, "vat", vat);
      meltingPot = read(values, "melting_pot", meltingPot);
      grill = read(values, "grill", grill);
      basin = read(values, "basin", basin);
      kettle = read(values, "kettle", kettle);
      cuisineBoard = read(values, "cuisine_board", cuisineBoard);
      choppingBlock = read(values, "chopping_block", choppingBlock);
      youkaiPots = read(values, "youkai_pots", youkaiPots);
      youkaiSteamer = read(values, "youkai_steamer", youkaiSteamer);
      youkaiTank = read(values, "youkai_tank", youkaiTank);
      youkaiHints = read(values, "youkai_hints", youkaiHints);
      mixingBowl = read(values, "mixing_bowl", mixingBowl);
      edVat = read(values, "ed_vat", edVat);
      cask = read(values, "cask", cask);
      removeCraftingRecipes = read(values, "remove_crafting_recipes", removeCraftingRecipes);
      stirringRequired = read(values, "stirring_required", stirringRequired);
      recipeBook = read(values, "recipe_book", recipeBook);
      cookingPotTime = readTime(values, "cooking_pot_time", cookingPotTime);
      skilletTime = readTime(values, "skillet_time", skilletTime);
      stoveTime = readTime(values, "stove_time", stoveTime);
      kettleTime = readTime(values, "kettle_time", kettleTime);
      cookingPotBatch = readBatch(values, "cooking_pot_batch", cookingPotBatch);
      cuttingBoardBatch = readBatch(values, "cutting_board_batch", cuttingBoardBatch);
      if (!unread) {
         try {
            Files.createDirectories(path.getParent());

            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
               values.store(writer, HEADER);
            }
         } catch (IOException exception) {
            CookingAnims.LOGGER.warn("Could not write {}", path, exception);
         }
      }
   }

   private static boolean read(Properties values, String key, boolean fallback) {
      String value = values.getProperty(key, String.valueOf(fallback)).trim().toLowerCase(Locale.ROOT);

      boolean read = switch (value) {
         case "true", "yes", "on", "1" -> true;
         case "false", "no", "off", "0" -> false;
         default -> fallback;
      };
      values.setProperty(key, String.valueOf(read));
      return read;
   }

   private static float readTime(Properties values, String key, float fallback) {
      float read = fallback;

      try {
         float value = Float.parseFloat(values.getProperty(key, String.valueOf(fallback)).trim().replace(',', '.'));
         if (Float.isFinite(value)) {
            read = Clamp.clamp(value, 0.1F, 10.0F);
         }
      } catch (NumberFormatException exception) {
         CookingAnims.LOGGER.warn("{} in {} is no number, using {}", new Object[]{key, "lamplight_cooking.properties", fallback});
      }

      values.setProperty(key, String.valueOf(read));
      return read;
   }

   private static int readBatch(Properties values, String key, int fallback) {
      int read = fallback;

      try {
         read = Clamp.clamp(Integer.parseInt(values.getProperty(key, String.valueOf(fallback)).trim()), 1, 16);
      } catch (NumberFormatException exception) {
         CookingAnims.LOGGER.warn("{} in {} is no whole number, using {}", new Object[]{key, "lamplight_cooking.properties", fallback});
      }

      values.setProperty(key, String.valueOf(read));
      return read;
   }

   public static boolean cookingPot() {
      return cookingPot;
   }

   public static boolean cuttingBoard() {
      return cuttingBoard;
   }

   public static boolean skillet() {
      return skillet;
   }

   public static void setSkillet(boolean on) {
      skillet = on;
   }

   public static boolean stove() {
      return stove;
   }

   public static boolean oven() {
      return oven;
   }

   public static boolean keg() {
      return keg;
   }

   public static boolean vat() {
      return vat;
   }

   public static boolean mixingBowl() {
      return mixingBowl;
   }

   public static boolean edVat() {
      return edVat;
   }

   public static boolean meltingPot() {
      return meltingPot;
   }

   public static boolean grill() {
      return grill;
   }

   public static boolean basin() {
      return basin;
   }

   public static boolean kettle() {
      return kettle;
   }

   public static boolean cuisineBoard() {
      return cuisineBoard;
   }

   public static boolean choppingBlock() {
      return choppingBlock;
   }

   public static boolean youkaiPots() {
      return youkaiPots;
   }

   public static boolean youkaiSteamer() {
      return youkaiSteamer;
   }

   public static boolean youkaiTank() {
      return youkaiTank;
   }

   public static boolean cask() {
      return cask;
   }

   public static boolean youkaiHints() {
      return youkaiHints;
   }

   public static float kettleTime() {
      return kettle ? kettleTime : 1.0F;
   }

   public static boolean removeCraftingRecipes() {
      return removeCraftingRecipes && cuttingBoard;
   }

   public static boolean stirringRequired() {
      return stirringRequired && cookingPot;
   }

   public static float cookingPotTime() {
      return cookingPot ? cookingPotTime : 1.0F;
   }

   public static float skilletTime() {
      return skillet ? skilletTime : 1.0F;
   }

   public static float stoveTime() {
      return stove ? stoveTime : 1.0F;
   }

   public static void setCookingTimes(float pot, float skillet, float stove) {
      cookingPotTime = pot;
      skilletTime = skillet;
      stoveTime = stove;
   }

   public static int cookingPotBatch() {
      return cookingPotBatch;
   }

   public static int cuttingBoardBatch() {
      return cuttingBoardBatch;
   }

   public static void setBatches(int pot, int board) {
      cookingPotBatch = pot;
      cuttingBoardBatch = board;
   }

   public static void setKettleTime(float times) {
      kettleTime = times;
   }

   public static int scaled(int ticks, float times) {
      return Math.max(1, Math.round(ticks * times));
   }

   public static boolean recipeBook() {
      return recipeBook;
   }
}
