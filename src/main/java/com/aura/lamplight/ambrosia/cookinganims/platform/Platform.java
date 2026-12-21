package com.aura.lamplight.ambrosia.cookinganims.platform;

import com.aura.lamplight.ambrosia.cookinganims.assembly.BoardDishes;
import com.aura.lamplight.ambrosia.cookinganims.delight.CookingPotRecipe;
import java.nio.file.Path;
import java.util.List;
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
        return List.of();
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
