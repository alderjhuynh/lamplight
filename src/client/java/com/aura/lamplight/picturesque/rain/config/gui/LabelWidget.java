package com.aura.lamplight.picturesque.rain.config.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractStringWidget;
import net.minecraft.network.chat.Component;

public class LabelWidget extends AbstractStringWidget {
   private float alignX = 0.5F;

   public LabelWidget(int width, int height, Component message) {
      super(0, 0, width, height, message, Minecraft.getInstance().font);
      this.active = false;
   }

   private LabelWidget horizontalAlignment(float horizontalAlignment) {
      this.alignX = horizontalAlignment;
      return this;
   }

   public LabelWidget alignLeft() {
      return this.horizontalAlignment(0.0F);
   }

   public LabelWidget alignRight() {
      return this.horizontalAlignment(1.0F);
   }

   public void visitLines(ActiveTextCollector activeTextCollector) {
   }

   public void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
      Component component = this.getMessage();
      Font font = this.getFont();
      int x = this.getX() + Math.round(this.alignX * (this.getWidth() - font.width(component)));
      int y = this.getY() + (this.getHeight() - 9) / 2;
      guiGraphics.text(font, component, x, y, -1);
   }
}
