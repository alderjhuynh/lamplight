package com.aura.lamplight.ambrosia.stations.api.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public interface ScreenOverlay {
   void render(GuiGraphicsExtractor var1, int var2, int var3, float var4);

   default boolean mouseClicked(double mouseX, double mouseY, int button) {
      return true;
   }

   default void mouseScrolled(double mouseX, double mouseY, double amount) {
   }

   default void onClosed() {
   }

   default boolean beside() {
      return false;
   }

   default boolean contains(double mouseX, double mouseY) {
      return true;
   }
}
