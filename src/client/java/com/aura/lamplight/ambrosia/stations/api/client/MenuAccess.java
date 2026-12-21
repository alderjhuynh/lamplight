package com.aura.lamplight.ambrosia.stations.api.client;

import java.util.function.Function;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;

public interface MenuAccess {
   AbstractContainerMenu handle();

   int ticksOpen();

   void click(int var1, int var2, ContainerInput var3);

   void quickMoveFromInventory(int var1);

   void pressButton(int var1);

   default void placeRecipe(RecipeDisplayId recipe, boolean all) {
   }

   default void showScreen(Function<AbstractContainerMenu, Screen> screen) {
   }
}
