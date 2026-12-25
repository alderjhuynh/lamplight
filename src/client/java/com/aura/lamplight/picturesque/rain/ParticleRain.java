package com.aura.lamplight.picturesque.rain;

import com.aura.lamplight.picturesque.PicturesqueSounds;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.joml.Math;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.aura.lamplight.picturesque.rain.compat.IrisCompat;
import com.aura.lamplight.picturesque.rain.compat.WindLinkCompat;
import com.aura.lamplight.picturesque.rain.config.ConfigData;
import com.aura.lamplight.picturesque.rain.config.ConfigManager;

public class ParticleRain {
   public static final String MOD_ID = "lamplight";
   public static final Logger LOGGER = LoggerFactory.getLogger("lamplight-rain");
   private static final TagKey<Biome> IS_OVERWORLD = TagKey.create(Registries.BIOME, VersionUtil.getId("c", "is_overworld"));
   public static Set<String> legacyParticleIds = Set.of("streak");
   public static SoundEvent WEATHER_SNOW;
   public static SoundEvent WEATHER_SNOW_ABOVE;
   public static SoundEvent WEATHER_SANDSTORM;
   public static SoundEvent WEATHER_SANDSTORM_ABOVE;

   private static final Set<SoundType> AMETHYST_SOUNDS = Set.of(
      SoundType.AMETHYST,
      SoundType.AMETHYST_CLUSTER,
      SoundType.SMALL_AMETHYST_BUD,
      SoundType.MEDIUM_AMETHYST_BUD,
      SoundType.LARGE_AMETHYST_BUD
   );
   private static final Set<SoundType> METAL_SOUNDS = Set.of(
      SoundType.METAL,
      SoundType.IRON,
      SoundType.COPPER,
      SoundType.COPPER_BULB,
      SoundType.COPPER_GRATE,
      SoundType.COPPER_GOLEM_STATUE,
      SoundType.ANVIL,
      SoundType.NETHERITE_BLOCK
   );
   private static final Set<SoundType> FOLIAGE_SOUNDS = Set.of(
      SoundType.GRASS,
      SoundType.WET_GRASS,
      SoundType.MOSS,
      SoundType.MOSS_CARPET,
      SoundType.AZALEA,
      SoundType.AZALEA_LEAVES,
      SoundType.FLOWERING_AZALEA,
      SoundType.CHERRY_LEAVES,
      SoundType.VINE,
      SoundType.WEEPING_VINES,
      SoundType.TWISTING_VINES,
      SoundType.CAVE_VINES,
      SoundType.BIG_DRIPLEAF,
      SoundType.SMALL_DRIPLEAF,
      SoundType.LILY_PAD,
      SoundType.SWEET_BERRY_BUSH,
      SoundType.CROP,
      SoundType.ROOTS,
      SoundType.HANGING_ROOTS,
      SoundType.FUNGUS,
      SoundType.NYLIUM,
      SoundType.NETHER_SPROUTS,
      SoundType.WART_BLOCK,
      SoundType.SPORE_BLOSSOM,
      SoundType.PINK_PETALS,
      SoundType.LEAF_LITTER,
      SoundType.BAMBOO,
      SoundType.BAMBOO_SAPLING
   );

   private static long nextWindGustAt;
   private static ClientLevel windGustLevel;

   private static List<String> getDebugLines() {
      ClientLevel level = Minecraft.getInstance().level;
      if (level == null) {
         return List.of();
      }

      BlockPos playerBlockPos = BlockPos.containing(Minecraft.getInstance().player.position());
      Holder<Biome> biome = level.getBiome(playerBlockPos);
      Precipitation precipitation = VersionUtil.getPrecipitationAt(level, biome, playerBlockPos);
      float speed = (float)Minecraft.getInstance().getCameraEntity().getDeltaMovement().length();
      int density = ParticleSpawner.getSkyParticleDensity(level, speed);
      return List.of(
         String.format("Tracked particles: %d/%d", ParticleSpawner.particleCount, ConfigManager.getConfig().perf.particleAmount),
         "after Weather Ticks Left: " + ParticleSpawner.afterWeatherTicksLeft,
         "spawn Attempts Until Block FX Idle: " + ParticleSpawner.spawnAttemptsUntilBlockFXIdle,
         "ticks Until Sky FX Idle: " + ParticleSpawner.ticksUntilSkyFXIdle,
         "ticks Until Surface FX Idle: " + ParticleSpawner.ticksUntilSurfaceFXIdle,
         "is Raining: " + level.isRaining(),
         "Biome Precipitation: " + precipitation,
         "Wind multiplier: " + yLevelWindMultiplier(playerBlockPos.getY()),
         "Wind source: " + (WindLinkCompat.isDriving() ? "windlink" : "lamplight"),
         "cloud height: " + VersionUtil.getCloudHeight(level, playerBlockPos),
         "surface height: " + ParticleSpawner.getHeight(level, playerBlockPos.getX(), playerBlockPos.getZ()),
         "default surface height: " + level.getHeight(Types.MOTION_BLOCKING, playerBlockPos.getX(), playerBlockPos.getZ()),
         "speed: " + speed,
         "sky particle density: " + density,
         "Rain level: " + level.getRainLevel(1.0F),
         "Thunder level: " + level.getThunderLevel(1.0F)
      );
   }

   private static List<String> getBiomeTags() {
      ClientLevel level = Minecraft.getInstance().level;
      if (level == null) {
         return List.of();
      }

      BlockPos playerBlockPos = BlockPos.containing(Minecraft.getInstance().player.position());
      Holder<Biome> biome = level.getBiome(playerBlockPos);
      List<String> biomeTags = new ArrayList<>();
      biomeTags.add((String)biome.unwrap().map(key -> VersionUtil.getKeyId(key).toString(), b -> "[unregistered " + b + "]") + " has the following tags:");
      biome.tags().forEach(tag -> biomeTags.add("#" + tag.location()));
      return biomeTags;
   }

   public static void onInitializeClient() {
      WEATHER_SNOW = createSoundEvent("weather.snow");
      WEATHER_SNOW_ABOVE = createSoundEvent("weather.snow.above");
      WEATHER_SANDSTORM = createSoundEvent("weather.sandstorm");
      WEATHER_SANDSTORM_ABOVE = createSoundEvent("weather.sandstorm.above");
      VersionUtil.registerDebugEntry("debug", ParticleRain::getDebugLines);
      VersionUtil.registerDebugEntry("biome_tags", ParticleRain::getBiomeTags);
      IrisCompat.registerRenderPipelines();
   }

   public static void onTick(Minecraft client) {
      Camera camera = client.gameRenderer.mainCamera();
      if (!client.isPaused() && client.level != null && camera.isInitialized()) {
         ParticleSpawner.tick(client.level, camera.position());
         WindManager.tick(client.level);
      }
   }

   private static SoundEvent createSoundEvent(String name) {
      Identifier id = VersionUtil.getId(name);
      return SoundEvent.createVariableRangeEvent(id);
   }

   public static <S> LiteralArgumentBuilder<S> getCommands() {
      return (LiteralArgumentBuilder<S>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)LiteralArgumentBuilder.literal("rain").executes(ctx -> {
         VersionUtil.schedule(() -> Minecraft.getInstance().gui.setScreen(ConfigManager.screenPlease(null)));
         return 0;
      })).then(LiteralArgumentBuilder.literal("debug").executes(ctx -> {
         getDebugLines().forEach(VersionUtil::addChatMsg);
         return 0;
      }))).then(LiteralArgumentBuilder.literal("biometags").executes(ctx -> {
         getBiomeTags().forEach(VersionUtil::addChatMsg);
         return 0;
      }));
   }

   public static void doAdditionalWeatherSounds(ClientLevel level, BlockPos cameraPos, BlockPos rainPos, CallbackInfo ci) {
      int newY = ParticleSpawner.getHeight(level, rainPos.getX(), rainPos.getZ());
      rainPos = new BlockPos(rainPos.getX(), newY, rainPos.getZ());
      if (ConfigManager.getConfig().compat.doSpawnHeightLimit) {
         int cloudHeight = ConfigManager.getConfig().compat.spawnHeightLimit == 0
            ? VersionUtil.getCloudHeight(level, rainPos)
            : ConfigManager.getConfig().compat.spawnHeightLimit;
         if (rainPos.getY() > cloudHeight) {
            ci.cancel();
            return;
         }
      }

      boolean above = rainPos.getY() > cameraPos.getY() + 1
         && ParticleSpawner.getHeight(level, cameraPos.getX(), cameraPos.getZ()) > Mth.floor(cameraPos.getY());
      Holder<Biome> biome = level.getBiome(rainPos);
      Precipitation precipitation = VersionUtil.getPrecipitationAt(level, biome, rainPos);
      if (precipitation == Precipitation.SNOW && ConfigManager.getConfig().sound.snowVolume > 0.0F) {
         SoundEvent sound = above ? WEATHER_SNOW_ABOVE : WEATHER_SNOW;
         level.playLocalSound(rainPos, sound, SoundSource.WEATHER, ConfigManager.getConfig().sound.snowVolume, above ? 0.5F : 1.0F, false);
      } else if (biome.is(IS_OVERWORLD)
         && precipitation == Precipitation.NONE
         && ((Biome)biome.value()).getBaseTemperature() > 0.25
         && ConfigManager.getConfig().sound.windVolume > 0.0F) {
         SoundEvent sound = above ? WEATHER_SANDSTORM_ABOVE : WEATHER_SANDSTORM;
         level.playLocalSound(rainPos, sound, SoundSource.WEATHER, ConfigManager.getConfig().sound.windVolume, above ? 0.5F : 1.0F, false);
      }

      if (precipitation == Precipitation.RAIN) {
         maybePlayWindGust(level, cameraPos, above);
         if (ConfigManager.getConfig().sound.rainVolume > 0.0F) {
            SoundEvent surfaceSound = surfaceRainSound(level, rainPos);
            if (surfaceSound != null) {
               float volume = above
                  ? ConfigManager.getConfig().sound.rainVolume * 0.5F
                  : ConfigManager.getConfig().sound.rainVolume;
               level.playLocalSound(rainPos, surfaceSound, SoundSource.WEATHER, volume, above ? 0.5F : 1.0F, false);
               ci.cancel();
               return;
            }
         }
      }

      if (ConfigManager.getConfig().sound.rainVolume == 0.0F || !precipitation.equals(Precipitation.RAIN)) {
         ci.cancel();
      }
   }

   private static @Nullable SoundEvent surfaceRainSound(ClientLevel level, BlockPos surfacePos) {
      BlockPos below = surfacePos.below();
      if (!level.isLoaded(below)) {
         return null;
      }

      BlockState state = level.getBlockState(below);
      if (state.isAir()) {
         return null;
      }

      FluidState fluid = state.getFluidState();
      if (!fluid.isEmpty() && state.getCollisionShape(level, below).isEmpty()) {
         if (fluid.is(FluidTags.LAVA)) {
            return PicturesqueSounds.RAIN_LAVA;
         }
         if (fluid.is(FluidTags.WATER)) {
            return PicturesqueSounds.RAIN_WATER;
         }
      }

      if (state.is(Blocks.MAGMA_BLOCK)) {
         return PicturesqueSounds.RAIN_LAVA;
      }
      if (state.is(Blocks.NOTE_BLOCK)) {
         return PicturesqueSounds.RAIN_NOTEBLOCK;
      }
      if (state.is(BlockTags.LEAVES)) {
         return PicturesqueSounds.RAIN_FOLIAGE;
      }

      SoundType soundType = state.getSoundType();
      if (AMETHYST_SOUNDS.contains(soundType)) {
         return PicturesqueSounds.RAIN_AMETHYST;
      }
      if (soundType == SoundType.GLASS) {
         return PicturesqueSounds.RAIN_GLASS;
      }
      if (METAL_SOUNDS.contains(soundType)) {
         return PicturesqueSounds.RAIN_METAL;
      }
      if (soundType == SoundType.WOOL) {
         return PicturesqueSounds.RAIN_FABRIC;
      }
      if (FOLIAGE_SOUNDS.contains(soundType)) {
         return PicturesqueSounds.RAIN_FOLIAGE;
      }
      return null;
   }

   private static void maybePlayWindGust(ClientLevel level, BlockPos cameraPos, boolean above) {
      float windVolume = ConfigManager.getConfig().sound.windVolume;
      if (windVolume <= 0.0F) {
         return;
      }

      if (level != windGustLevel) {
         windGustLevel = level;
         nextWindGustAt = 0L;
      }

      long now = level.getGameTime();
      if (now < nextWindGustAt) {
         return;
      }

      boolean thundering = level.isThundering();
      float volume = windVolume * (thundering ? 2.5F : 1.0F) * (0.4F + 0.6F * level.getRainLevel(1.0F)) * (above ? 0.4F : 1.0F);
      float pitch = 0.9F + level.getRandom().nextFloat() * 0.2F;
      level.playLocalSound(cameraPos, PicturesqueSounds.WIND_GUST, SoundSource.WEATHER, volume, pitch, false);
      nextWindGustAt = now + 300L + level.getRandom().nextInt(thundering ? 500 : 900);
   }

   public static void scheduleRollingThunder(ClientLevel level, double x, double y, double z) {
      float thunderVolume = ConfigManager.getConfig().sound.thunderVolume;
      if (thunderVolume <= 0.0F) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      double distance = mc.gameRenderer.mainCamera().position().distanceTo(new Vec3(x, y, z));
      int delayTicks = (int)Math.clamp(distance / 8.0, 4.0, 80.0);
      float volume = thunderVolume * Mth.clamp(1.8F - (float)distance / 300.0F, 0.25F, 1.8F);
      float pitch = (0.85F + level.getRandom().nextFloat() * 0.1F)
         * Mth.clamp(1.15F - (float)distance / 900.0F, 0.7F, 1.15F);
      SimpleSoundInstance instance = new SimpleSoundInstance(
         PicturesqueSounds.THUNDER_ROLLING.location(),
         SoundSource.WEATHER,
         volume,
         pitch,
         SoundInstance.createUnseededRandom(),
         false,
         0,
         SoundInstance.Attenuation.NONE,
         0.0,
         0.0,
         0.0,
         true
      );
      mc.getSoundManager().playDelayed(instance, delayTicks);
   }

   public static Vector3f getWind(double x, double y, double z) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level == null) {
         return new Vector3f();
      }

      ConfigData.WindOptions wind = ConfigManager.getConfig().wind;
      if (wind.strength == 0.0F) {
         return new Vector3f();
      }

      float shift = (float)level.getGameTime() * wind.modulationSpeed;
      float multiplier = wind.yLevelAdjustment ? yLevelWindMultiplier(y) : 0.0F;
      return new Vector3f(
         oneWindPlease((float)x, wind.gustFrequency, shift, wind.strength) * multiplier,
         0.0F,
         oneWindPlease((float)z, wind.gustFrequency, shift, wind.strength) * multiplier
      );
   }

   private static float oneWindPlease(float pos, float frequency, float time, float max) {
      return -(Mth.sin(pos * frequency + time) * Mth.sin(pos * frequency * 0.5F + time * 0.5F) * max + max);
   }

   public static float yLevelWindMultiplier(double y) {
      int transitionStart = 50;
      int transitionDistance = 40;
      return (float)Math.clamp((y - transitionStart) / transitionDistance, 0.0, 1.0);
   }
}
