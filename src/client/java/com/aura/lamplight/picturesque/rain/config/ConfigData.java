package com.aura.lamplight.picturesque.rain.config;

import com.aura.lamplight.picturesque.rain.config.gui.Annotations;

public class ConfigData {
   @Annotations.NoGUI
   public byte configVersion = 8;
   public ConfigData.PerformanceOptions perf = new ConfigData.PerformanceOptions();
   public ConfigData.SoundOptions sound = new ConfigData.SoundOptions();
   public ConfigData.WindOptions wind = new ConfigData.WindOptions();
   public ConfigData.CompatibilityOptions compat = new ConfigData.CompatibilityOptions();

   public void updateTransientVariables() {
      if (this.compat != null && this.compat.weatherIgnoreBlocks != null) {
         this.compat.weatherIgnoreBlocks.populateInternalLists();
      }
   }

   public static class CompatibilityOptions {
      public boolean renderDefaultRain = false;
      public boolean renderDefaultSnow = false;
      public boolean doDefaultSplashing = false;
      @Annotations.OnChange(ConfigResponders.ReloadResources.class)
      public boolean waterTint = true;
      @Annotations.Slider
      @Annotations.Format(ConfigResponders.Percent.class)
      public float tintMix = 0.6F;
      public boolean dontTintWithShaders = true;
      public boolean syncRegistries = true;
      public boolean crossBiomeBorder = false;
      public boolean useHeightmapTemp = true;
      public Whitelist.BlockList weatherIgnoreBlocks = new Whitelist.BlockList(true, "#minecraft:fences", "#minecraft:all_signs", "minecraft:barrier");
      public boolean doSpawnHeightLimit = false;
      @Annotations.Format(ConfigResponders.ZeroIsAutomatic.class)
      public int spawnHeightLimit = 0;
      @Annotations.OnChange(ConfigResponders.ReloadResources.class)
      public int rippleRes = 16;
      @Annotations.OnChange(ConfigResponders.ReloadResources.class)
      public boolean rippleUsePackRes = true;
   }

   public static class PerformanceOptions {
      @Annotations.OnChange(ConfigResponders.ClearParticles.class)
      public int particleAmount = 1500;
      public float particleStormDensity = 1.5F;
      @Annotations.Format(ConfigResponders.DistanceInBlocks.class)
      public int particleDistance = 16;
      @Annotations.Format(ConfigResponders.DistanceInBlocks.class)
      public int surfaceRange = 100;
   }

   public static class SoundOptions {
      @Annotations.Slider
      @Annotations.Format(ConfigResponders.PercentOrOff.class)
      public float rainVolume = 0.2F;
      @Annotations.Slider
      @Annotations.Format(ConfigResponders.PercentOrOff.class)
      public float snowVolume = 0.1F;
      @Annotations.Slider
      @Annotations.Format(ConfigResponders.PercentOrOff.class)
      public float windVolume = 0.1F;
      @Annotations.Slider
      @Annotations.Format(ConfigResponders.PercentOrOff.class)
      public float thunderVolume = 0.5F;
   }

   public static class WindOptions {
      public float strength = 0.03F;
      public float gustFrequency = 0.15F;
      public float modulationSpeed = 0.1F;
      public boolean yLevelAdjustment = true;
   }
}
