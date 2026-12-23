package com.aura.lamplight.picturesque.rain;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import org.joml.Math;
import org.joml.Vector3f;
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

      if (ConfigManager.getConfig().sound.rainVolume == 0.0F || !precipitation.equals(Precipitation.RAIN)) {
         ci.cancel();
      }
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
