package com.aura.lamplight.picturesque.tpcam.config;

import com.aura.lamplight.picturesque.tpcam.api.config.IAudioConfig;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.BooleanValue;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.Builder;

public class AudioConfig implements IAudioConfig {
   private final BooleanValue isPlayerSoundCentered;

   protected AudioConfig(Builder builder) {
      builder.push("audio");
      this.isPlayerSoundCentered = builder.comment("Whether to center sounds made by the player.")
         .translation("lamplight.tpcam.configuration.audio.center_player_sounds")
         .define("center_player_sounds", false);
      builder.pop();
   }

   @Override
   public boolean isPlayerSoundCentered() {
      return (Boolean)this.isPlayerSoundCentered.get();
   }
}
