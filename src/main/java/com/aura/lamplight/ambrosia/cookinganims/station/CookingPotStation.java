package com.aura.lamplight.ambrosia.cookinganims.station;

import com.aura.lamplight.ambrosia.stations.api.Stations;
import com.aura.lamplight.ambrosia.stations.api.state.ControlSpec;
import com.aura.lamplight.ambrosia.stations.api.state.SlotRef;
import com.aura.lamplight.ambrosia.stations.api.state.SlotRules;
import com.aura.lamplight.ambrosia.stations.api.state.StationSchema;
import com.aura.lamplight.ambrosia.stations.api.state.TankSpec;
import com.aura.lamplight.ambrosia.stations.api.state.StationSchema.Builder;
import com.aura.lamplight.ambrosia.stations.api.station.StationType;
import com.aura.lamplight.ambrosia.stations.api.station.StationType.Orientation;
import com.aura.lamplight.ambrosia.cookinganims.CookingAnims;
import com.aura.lamplight.ambrosia.block.CookingPotBlockEntity;
import com.aura.lamplight.ambrosia.block.ModBlocks;
import com.aura.lamplight.ambrosia.block.PotFluid;
import net.minecraft.tags.ItemTags;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class CookingPotStation {
   public static final Identifier ID = CookingAnims.id("cooking_pot");
   public static final Identifier COPPER_ID = CookingAnims.id("copper_pot");
   public static final Identifier MONSTER_ID = CookingAnims.id("monster_pot");
   public static final Identifier ALCHEMIST_ID = CookingAnims.id("alchemist_pot");
   private static final String BRAZILIAN_DELIGHT = "braziliandelight";
   public static final String INGREDIENTS = "ingredients";
   public static final String MEAL = "meal";
   public static final String SERVED = "served";
   public static final String SCROLL = "scroll";
   public static final String BROTH = "broth";
   public static final String PROGRESS = "progress";
   public static final String HEATED = "heated";
   public static final String STIRRING = "stirring";
   public static final String SPOON_X = "spoon_x";
   public static final String SPOON_Z = "spoon_z";
   public static final String STARS = "stars";
   public static final String COOK_LEFT = "cook_left";
   public static final String GRADE = "grade";
   public static final String OPEN_STARS = "open_stars";
   public static final String BONUS = "bonus";
   public static final SlotRef MEAL_SLOT = SlotRef.of("meal", 0);
   public static final SlotRef SERVED_SLOT = SlotRef.of("served", 0);
   public static final SlotRef SCROLL_SLOT = SlotRef.of("scroll", 0);
   public static final String ACTION_SCOOP = "scoop";
   public static final String ACTION_STIR = "stir";
   public static final String ACTION_FILL = "fill";
   public static final String ACTION_TAKE_BACK = "take_back";
   public static final String ACTION_HANG = "hang";
   public static final String FROM_HAND = "from_hand";
   public static final String DISH = "dish";
   public static final int FILL_MOST = 16;
   public static final String SCOOP_ALL = "all";
   public static final String FROM_INVENTORY = "from_inventory";
   public static final String STIR_X = "x";
   public static final String STIR_AT = "at";
   public static final String STIR_Z = "z";
   public static final Identifier EFFECT_SCOOPED = CookingAnims.id("scooped");
   public static final int SLOTS = 6;
   public static final int COPPER_SLOTS = 4;
   public static final StationSchema SCHEMA = schema(6, false);
   public static final StationType TYPE = type(ID, () -> ModBlocks.CAMPFIRE_COOKING_POT, SCHEMA);
   public static final Identifier SOUL_ID = CookingAnims.id("soul_cooking_pot");
   public static final StationType SOUL_TYPE = type(SOUL_ID, () -> ModBlocks.SOUL_CAMPFIRE_COOKING_POT, SCHEMA);

   private CookingPotStation() {
   }

   private static StationSchema schema(int slots, boolean scroll) {
      Builder builder = StationSchema.builder()
         .slots("ingredients", slots, SlotRules.DEFAULT.kept().accepts(stack -> !isDish(stack)))
         .slots("meal", 1, SlotRules.DEFAULT.kept().accepts(stack -> false))
         .slots("served", 1, SlotRules.DEFAULT.kept().accepts(stack -> false));
      if (scroll) {
         builder.slots("scroll", 1, SlotRules.DEFAULT.kept().maxStack(1));
      }

      return builder.tank("broth", TankSpec.of(100))
         .control("progress", ControlSpec.stepped(0.0F, 1.0F, 100, 0.0F).locked())
         .control("heated", ControlSpec.toggle(false).locked())
         .control("stirring", ControlSpec.toggle(false).locked())
         .control("spoon_x", ControlSpec.stepped(-1.0F, 1.0F, 64, 0.0F).locked())
         .control("spoon_z", ControlSpec.stepped(-1.0F, 1.0F, 64, 0.0F).locked())
         .control("stars", ControlSpec.stepped(0.0F, 3.0F, 60, 0.0F).locked())
         .build();
   }

   private static StationType type(Identifier id, Supplier<Block> block, StationSchema schema) {
      return Stations.station(id)
         .block(block)
         .schema(schema)
         .logic(PotLogic::new)
         .orientation(Orientation.PLAYER)
         .openWhen(CookingPotStation::opens)
         .idleLogic()
         .build();
   }

   public static void register() {
      Stations.register(TYPE);
      Stations.register(SOUL_TYPE);
   }

   private static boolean isDish(ItemStack stack) {
      return stack.is(Items.BOWL) || stack.is(Items.GLASS_BOTTLE);
   }

   private static boolean opens(Player player, BlockPos pos, BlockState state) {
      if (player.isSecondaryUseActive()) {
         return false;
      }

      ItemStack held = player.getMainHandItem();
      if (PotFluid.pourOf(held) != null || held.is(Items.FLINT_AND_STEEL) || held.is(Items.FIRE_CHARGE) || held.is(ItemTags.SHOVELS)) {
         return false;
      }

      return !(player.level().getBlockEntity(pos) instanceof CookingPotBlockEntity pot) || !pot.canLadle(held);
   }
}
