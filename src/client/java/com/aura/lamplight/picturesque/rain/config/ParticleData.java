package com.aura.lamplight.picturesque.rain.config;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SingleQuadParticle.Layer;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome.Precipitation;
import com.aura.lamplight.picturesque.rain.ParticleRain;
import com.aura.lamplight.picturesque.rain.ParticleSpawner;
import com.aura.lamplight.picturesque.rain.VersionUtil;
import com.aura.lamplight.picturesque.rain.WindManager;
import com.aura.lamplight.picturesque.rain.compat.IrisCompat;
import com.aura.lamplight.picturesque.rain.config.gui.Annotations;
import com.aura.lamplight.picturesque.rain.particle.BlockDisplayParticle;
import com.aura.lamplight.picturesque.rain.particle.CustomParticle;
import com.aura.lamplight.picturesque.rain.particle.render.BlendedParticleRenderType;

public class ParticleData {
   @Annotations.OnChange(ConfigResponders.RefreshScreen.class)
   public ParticleData.ParticleStyle particleStyle = ParticleData.ParticleStyle.CUSTOM;
   @Annotations.OnlyVisibleIf(ConfigResponders.ParticleIsRegistered.class)
   public String registeredParticleId = "minecraft:cloud";
   @Annotations.NoGUI
   public transient ParticleOptions registeredParticle = ParticleTypes.CLOUD;
   @Annotations.OnlyVisibleIf(ConfigResponders.ParticleIsBlock.class)
   public String blockId = "minecraft:dead_bush";
   @Annotations.OnlyVisibleIf(ConfigResponders.ParticleNotDefault.class)
   public transient String id = "new_particle";
   @Annotations.Label(key = "spawning")
   public Boolean enabled = true;
   @Annotations.Slider(step = 0.001F)
   @Annotations.Format(ConfigResponders.Percent.class)
   public Float density = 1.0F;
   public ParticleData.Weather weather = ParticleData.Weather.DURING_WEATHER;
   public ArrayList<Precipitation> precipitation = new ArrayList<>(List.of(Precipitation.RAIN));
   public Whitelist.BiomeList biomeList = new Whitelist.BiomeList();
   public Whitelist.BlockList blockList = new Whitelist.BlockList();
   public Boolean needsSkyAccess = true;
   public ParticleData.SpawnPos spawnPos = ParticleData.SpawnPos.SKY;
   @Annotations.Label(key = "motion")
   public Float windStrength = 0.1F;
   public Float stormWindStrength = 0.5F;
   @Annotations.OnlyVisibleIf(ConfigResponders.ParticleNotRegistered.class)
   public Float gravity = 0.1F;
   @Annotations.OnlyVisibleIf(ConfigResponders.ParticleNotRegistered.class)
   public Float rotationAmount = 0.0F;
   @Annotations.OnlyVisibleIf(ConfigResponders.ParticleNotRegistered.class)
   public Float bounciness = 0.0F;
   @Annotations.Format(ConfigResponders.TimeInTicks.class)
   @Annotations.OnlyVisibleIf(ConfigResponders.ParticleNotRegistered.class)
   public Integer lifetime = 3000;
   @Annotations.Label(key = "appearance")
   @Annotations.Slider
   @Annotations.Format(ConfigResponders.Percent.class)
   @Annotations.OnlyVisibleIf(ConfigResponders.ParticleNotRegistered.class)
   public Float opacity = 1.0F;
   @Annotations.OnlyVisibleIf(ConfigResponders.ParticleNotRegistered.class)
   public ParticleData.FadeType fadeType = ParticleData.FadeType.DISTANCE;
   @Annotations.Format(ConfigResponders.DistanceInBlocks.class)
   @Annotations.OnlyVisibleIf(ConfigResponders.ParticleNotRegistered.class)
   public Float size = 0.5F;
   @Annotations.Slider
   @Annotations.Format(ConfigResponders.Percent.class)
   @Annotations.OnlyVisibleIf(ConfigResponders.ParticleNotRegistered.class)
   public Float distanceScaling = 0.0F;
   @Annotations.OnlyVisibleIf(ConfigResponders.ParticleNotRegistered.class)
   public ParticleData.RenderType renderType = ParticleData.RenderType.TRANSLUCENT;
   @Annotations.OnlyVisibleIf(ConfigResponders.ParticleNotRegistered.class)
   public Boolean animateSprites = false;
   @Annotations.OnlyVisibleIf(ConfigResponders.ParticleNotRegistered.class)
   public ArrayList<String> spriteLocations = new ArrayList<>(List.of("lamplight:new_custom_particle"));
   @Annotations.OnlyVisibleIf(ConfigResponders.ParticleNotRegistered.class)
   @Annotations.OnChange(ConfigResponders.RefreshScreen.class)
   public ParticleData.TintType tintType = ParticleData.TintType.NONE;
   @Annotations.OnlyVisibleIf(ConfigResponders.ParticleUsesCustomTint.class)
   public Color customTint = Color.BLACK;
   @Annotations.OnChange(ConfigResponders.RefreshScreen.class)
   @Annotations.OnlyVisibleIf(ConfigResponders.ParticleIsCustom.class)
   public ParticleData.RotationType rotationType = ParticleData.RotationType.COPY_CAMERA;

   public void updateTransientVariables() {
      this.biomeList.populateInternalLists();
      this.blockList.populateInternalLists();
      this.setPresetParticle();
   }

   public void setPresetParticle() {
      Optional<ParticleType<?>> optional = BuiltInRegistries.PARTICLE_TYPE.getOptional(VersionUtil.parseId(this.registeredParticleId));
      if (optional.isEmpty()) {
         ParticleRain.LOGGER.error("Incorrect configuration: {} is not a valid particle", this.registeredParticleId);
      } else {
         this.registeredParticle = (ParticleOptions)optional.get();
      }
   }

   public enum FadeType {
      IN_AND_OUT,
      OUT,
      DISTANCE;
   }

   public enum ParticleStyle {
      REGISTERED {
         @Override
         public void spawn(ClientLevel level, double x, double y, double z, ParticleData data) {
            Particle particle = Minecraft.getInstance().particleEngine.createParticle(data.registeredParticle, x, y, z, 0.0, 0.0, 0.0);
            if (particle != null) {
               WindManager.track(particle, data);
            }
         }
      },
      BLOCK_MODEL {
         @Override
         public void spawn(ClientLevel level, double x, double y, double z, ParticleData data) {
            Minecraft.getInstance().particleEngine.add(new BlockDisplayParticle(level, x, y, z, data));
         }
      },
      CUSTOM;

      public void spawn(ClientLevel level, double x, double y, double z, ParticleData data) {
         Minecraft.getInstance().particleEngine.add(new CustomParticle(level, x, y, z, data));
      }
   }

   public enum RenderType {
      OPAQUE {
         @Override
         public Layer get() {
            return Layer.OPAQUE;
         }
      },
      TRANSLUCENT {
         @Override
         public Layer get() {
            return Layer.TRANSLUCENT;
         }
      },
      BLENDED;

      public Layer get() {
         return BlendedParticleRenderType.INSTANCE;
      }
   }

   public enum RotationType {
      COPY_CAMERA {
         @Override
         public void render(QuadParticleRenderState h, Camera camera, float tickPercent, CustomParticle p) {
            p.renderCameraCopyQuad(h, camera, tickPercent);
         }
      },
      RELATIVE_VELOCITY {
         @Override
         public void render(QuadParticleRenderState h, Camera camera, float tickPercent, CustomParticle p) {
            p.renderRelativeVelocityQuad(h, camera, tickPercent);
         }
      },
      WORLD_VELOCITY {
         @Override
         public void render(QuadParticleRenderState h, Camera camera, float tickPercent, CustomParticle p) {
            p.renderWorldVelocityQuad(h, camera, tickPercent);
         }
      },
      VERTICAL {
         @Override
         public void render(QuadParticleRenderState h, Camera camera, float tickPercent, CustomParticle p) {
            p.renderVerticalQuad(h, camera, tickPercent);
         }
      },
      HORIZONTAL {
         @Override
         public void render(QuadParticleRenderState h, Camera camera, float tickPercent, CustomParticle p) {
            p.renderHorizontalQuad(h, camera, tickPercent);
         }
      };

      public void render(QuadParticleRenderState h, Camera camera, float tickPercent, CustomParticle p) {
      }
   }

   public enum SpawnPos {
      SKY,
      BLOCK_SIDES,
      BLOCK_BOTTOM,
      BLOCK_TOP,
      WORLD_SURFACE {
         @Override
         public int renderDistance() {
            return ConfigManager.getConfig().perf.surfaceRange;
         }
      };

      public int renderDistance() {
         return ConfigManager.getConfig().perf.particleDistance;
      }
   }

   public enum TintType {
      WATER {
         @Override
         public void applyTint(SingleQuadParticle p, ClientLevel level, BlockPos pos, ParticleData data) {
            if (IrisCompat.shadersEnabled() && ConfigManager.getConfig().compat.dontTintWithShaders) {
               p.setColor(1.0F, 1.0F, 1.0F);
            } else {
               Color waterColor = new Color(BiomeColors.getAverageWaterColor(level, pos));
               Color fogColor = VersionUtil.getBiomeFogColor(level, pos);
               float rCol = Mth.lerp(ConfigManager.getConfig().compat.tintMix, waterColor.getRed(), fogColor.getRed());
               float gCol = Mth.lerp(ConfigManager.getConfig().compat.tintMix, waterColor.getGreen(), fogColor.getGreen());
               float bCol = Mth.lerp(ConfigManager.getConfig().compat.tintMix, waterColor.getBlue(), fogColor.getBlue());
               p.setColor(rCol / 255.0F, gCol / 255.0F, bCol / 255.0F);
            }
         }
      },
      FOG {
         @Override
         public void applyTint(SingleQuadParticle p, ClientLevel level, BlockPos pos, ParticleData data) {
            Color color = VersionUtil.getBiomeFogColor(level, pos);
            float mul = 0.7F + (-level.getRainLevel(1.0F) + 1.0F) * 0.2F;
            p.setColor(color.getRed() * mul / 255.0F, color.getGreen() * mul / 255.0F, color.getBlue() * mul / 255.0F);
         }
      },
      MAP {
         @Override
         public void applyTint(SingleQuadParticle p, ClientLevel level, BlockPos pos, ParticleData data) {
            Color color = VersionUtil.getMapColor(level, pos);
            float variance = level.getRandom().nextFloat() * 0.2F + 0.8F;
            p.setColor(color.getRed() / 255.0F * variance, color.getGreen() / 255.0F * variance, color.getBlue() / 255.0F * variance);
         }
      },
      CUSTOM {
         @Override
         public void applyTint(SingleQuadParticle p, ClientLevel level, BlockPos pos, ParticleData data) {
            p.setColor(data.customTint.getRed() / 255.0F, data.customTint.getGreen() / 255.0F, data.customTint.getBlue() / 255.0F);
         }
      },
      NONE;

      public void applyTint(SingleQuadParticle p, ClientLevel level, BlockPos pos, ParticleData data) {
      }
   }

   public enum Weather {
      DURING_WEATHER {
         @Override
         public Boolean isCurrent(ClientLevel level) {
            return level.getRainLevel(1.0F) > 0.0F;
         }

         @Override
         public float getWeatherLevel(ClientLevel level) {
            return level.getRainLevel(1.0F);
         }
      },
      ONLY_DURING_NORMAL_WEATHER {
         @Override
         public Boolean isCurrent(ClientLevel level) {
            return level.getRainLevel(1.0F) > 0.0F && !(level.getThunderLevel(1.0F) > 0.0F);
         }

         @Override
         public float getWeatherLevel(ClientLevel level) {
            return level.getRainLevel(1.0F);
         }
      },
      ONLY_DURING_STORMY_WEATHER {
         @Override
         public Boolean isCurrent(ClientLevel level) {
            return level.getThunderLevel(1.0F) > 0.0F && level.getRainLevel(1.0F) > 0.9;
         }

         @Override
         public float getWeatherLevel(ClientLevel level) {
            return level.getThunderLevel(1.0F);
         }
      },
      AFTER_WEATHER {
         @Override
         public Boolean isCurrent(ClientLevel level) {
            return ParticleSpawner.afterWeatherTicksLeft > 0;
         }
      },
      CLEAR {
         @Override
         public Boolean isCurrent(ClientLevel level) {
            return !(level.getRainLevel(1.0F) > 0.0F);
         }
      },
      ALWAYS;

      public Boolean isCurrent(ClientLevel level) {
         return true;
      }

      public float getWeatherLevel(ClientLevel level) {
         return 1.0F;
      }
   }
}
