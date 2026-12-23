package com.aura.lamplight.picturesque.rain.config.gui;

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.GridLayout.RowHelper;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import com.aura.lamplight.picturesque.rain.ParticleLoader;
import com.aura.lamplight.picturesque.rain.config.ConfigManager;

public class ConfigScreen extends Screen {
   final Object config;
   final Object configDefault;
   final Class<?> configGenericType;
   WidgetList list;
   protected final Screen lastScreen;
   public final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
   public static boolean shouldReloadResources = false;

   public ConfigScreen(Screen lastScreen, Object config, Object configDefault, Class<?> configGenericType, Component title) {
      super(title);
      this.lastScreen = lastScreen;
      this.config = config;
      this.configDefault = configDefault;
      this.configGenericType = configGenericType;
   }

   public ConfigScreen(Screen lastScreen, Object config, Object configDefault, Component title) {
      super(title);
      this.lastScreen = lastScreen;
      this.config = config;
      this.configDefault = configDefault;
      this.configGenericType = null;
   }

   protected void init() {
      this.addTitle();
      this.addContents();
      this.addFooter();
      this.repositionElements();
      this.layout.visitWidgets(x$0 -> this.addRenderableWidget(x$0));
   }

   protected void addTitle() {
      this.layout.addToHeader(new StringWidget(this.title, this.font));
   }

   protected void addContents() {
      this.list = new WidgetList(this.minecraft, this.width, this.layout.getContentHeight(), 32, this.height - 32, 25);
      WidgetUtil.addOptionWidgets(this);
      this.layout.addToContents(this.list);
   }

   protected void addFooter() {
      RowHelper row = ((GridLayout)this.layout.addToFooter(new GridLayout().columnSpacing(8))).createRowHelper(2);
      Button resetButton = Button.builder(Component.translatable("controls.reset").append(" ").append(this.title), button -> {
         this.resetConfig();
         this.refresh();
      }).build();
      Button doneButton = Button.builder(CommonComponents.GUI_DONE, button -> this.onClose()).build();
      row.addChild(resetButton);
      row.addChild(doneButton);
   }

   void resetConfig() {
      for (Field field : this.config.getClass().getFields()) {
         try {
            field.setAccessible(true);
            field.set(this.config, field.get(this.configDefault));
         } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
         }
      }
   }

   protected void repositionElements() {
      this.layout.arrangeElements();
      if (this.list != null) {
         this.list.updateSize(this.width, this.layout);
      }
   }

   public void removed() {
      ConfigManager.save();
      ParticleLoader.saveCustomParticles();
      if (shouldReloadResources) {
         shouldReloadResources = false;
         Minecraft.getInstance().reloadResourcePacks();
      }
   }

   public void onClose() {
      this.minecraft.gui.setScreen(this.lastScreen);
   }

   public ConfigScreen getFreshScreen() {
      return new ConfigScreen(this.lastScreen, this.config, this.configDefault, this.configGenericType, this.title);
   }

   public void refresh() {
      ConfigScreen freshScreen = this.getFreshScreen();
      this.minecraft.gui.setScreen(freshScreen);
      freshScreen.list.setScrollAmount(this.list.scrollAmount());
   }

   public void addRow(AbstractWidget... widgets) {
      for (AbstractWidget widget : widgets) {
         widget.setX(this.width / 2 - 155 + ((AbstractWidgetAccess)widget).rain$getOffset());
      }

      this.list.addRow(widgets);
   }
}
