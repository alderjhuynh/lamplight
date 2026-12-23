package com.aura.lamplight.picturesque.rain.config.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import com.aura.lamplight.picturesque.rain.ParticleLoader;
import com.aura.lamplight.picturesque.rain.config.ParticleData;

public class MainConfigScreen extends ConfigScreen {
   public MainConfigScreen(Screen lastScreen, Object config, Object configDefault, Component title) {
      super(lastScreen, config, configDefault, title);
   }

   @Override
   public ConfigScreen getFreshScreen() {
      return new MainConfigScreen(this.lastScreen, this.config, this.configDefault, this.title);
   }

   @Override
   void resetConfig() {
      super.resetConfig();
      ParticleLoader.particles = ParticleLoader.loadPackParticles(Minecraft.getInstance().getResourceManager());
   }

   @Override
   protected void addContents() {
      super.addContents();
      ParticleLoader.particles
         .forEach(
            (id, data) -> {
               AbstractWidget toggleButton = WidgetUtil.getBool("lamplight.rain." + id, data.enabled, value -> data.enabled = value);
               toggleButton.setWidth(150);
               AbstractWidget editButton = WidgetUtil.getButton(
                  Component.translatable("selectWorld.edit"),
                  bttn -> {
                     if (!ParticleLoader.packParticles.containsKey(id)) {
                        ParticleLoader.particles.remove(id);
                     }

                     Object defaultData;
                     if (ParticleLoader.packParticles.containsKey(id)) {
                        defaultData = ParticleLoader.loadPackParticles(Minecraft.getInstance().getResourceManager()).get(id);
                     } else {
                        defaultData = new ParticleData();
                     }

                     Minecraft.getInstance()
                        .gui
                        .setScreen(new ParticleEditScreen(this.getFreshScreen(), data, defaultData, Component.translatable("lamplight.rain." + id)));
                  }
               );
               ((AbstractWidgetAccess)editButton).rain$setOffset(toggleButton.getWidth() + 10);
               if (!ParticleLoader.packParticles.containsKey(id)) {
                  editButton.setWidth(130);
                  AbstractWidget removeButton = WidgetUtil.getRemoveButton(bttn -> {
                     ParticleLoader.particles.remove(id);
                     this.refresh();
                  });
                  this.addRow(toggleButton, editButton, removeButton);
               } else {
                  editButton.setWidth(150);
                  this.addRow(toggleButton, editButton);
               }
            }
         );
      MutableComponent addButtonText = Component.translatable("lamplight.rain.addNew");
      AbstractWidget addButton = WidgetUtil.getButton(addButtonText, bttn -> {
         Object particleToAdd = new ParticleData();
         Object defaultParticle = new ParticleData();
         Minecraft.getInstance().gui.setScreen(new ParticleEditScreen(this.getFreshScreen(), particleToAdd, defaultParticle, addButtonText));
      });
      this.addRow(addButton);
   }
}
