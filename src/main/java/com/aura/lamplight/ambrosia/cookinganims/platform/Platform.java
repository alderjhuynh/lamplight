package com.aura.lamplight.ambrosia.cookinganims.platform;

import com.aura.lamplight.ambrosia.cookinganims.assembly.BoardDishes;
import com.aura.lamplight.ambrosia.cookinganims.delight.CookingPotRecipe;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

public final class Platform {
    public static final Platform INSTANCE = new Platform();

    private Platform() {}

    public List<RecipeHolder<CookingPotRecipe>> cookingRecipes(Level level) {
      return com.aura.lamplight.ambrosia.cookinganims.PotDishes.all(level);
   }

   public Optional<RecipeHolder<CookingPotRecipe>> findRecipe(Level level, List<ItemStack> items) {
      return this.cookingRecipes(level).stream().filter(holder -> this.makes(level, holder.value(), items)).findFirst();
   }

   public boolean makes(Level level, CookingPotRecipe recipe, List<ItemStack> items) {
      java.util.Set<net.minecraft.world.item.Item> kinds = new java.util.HashSet<>();
      items.stream().filter(stack -> !stack.isEmpty()).forEach(stack -> kinds.add(stack.getItem()));
      return kinds.equals(new java.util.HashSet<>(recipe.source().ingredients()));
   }

   public ItemStack cooked(Level level, CookingPotRecipe recipe, List<ItemStack> items) {
      ItemStack made = recipe.result().create();
      recipe.source().stewEffects().ifPresent(effects -> made.set(net.minecraft.core.component.DataComponents.SUSPICIOUS_STEW_EFFECTS, effects));
      return made;
   }

   public boolean isFarmersDelightAddon(String modId) {
        return false;
    }

    public boolean hasThisMod(ServerPlayer player) {
        return ServerPlayNetworking.canSend(player, com.aura.lamplight.ambrosia.cookinganims.KitchenRecipes.Payload.TYPE);
    }

    public boolean hasBoard(ServerPlayer player) {
        return ServerPlayNetworking.canSend(player, BoardDishes.Payload.TYPE);
    }

    public boolean isLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    public void setItem(com.aura.lamplight.ambrosia.cookinganims.delight.SkilletBlockEntity pan, net.minecraft.world.item.ItemStack stack) {
      pan.setStoredStack(stack);
   }

   public Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    public Ingredient unwrap(Ingredient ingredient) {
        return ingredient;
    }

    public void sendBoardDishes(ServerPlayer player) {
        ServerPlayNetworking.send(player, BoardDishes.payload());
    }
}
