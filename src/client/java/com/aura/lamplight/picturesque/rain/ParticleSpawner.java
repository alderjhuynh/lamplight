package com.aura.lamplight.picturesque.rain;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.core.Direction.Plane;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.aura.lamplight.picturesque.rain.compat.RainShieldCompat;
import com.aura.lamplight.picturesque.rain.compat.WindLinkCompat;
import com.aura.lamplight.picturesque.rain.config.ConfigManager;
import com.aura.lamplight.picturesque.rain.config.ParticleData;
import com.aura.lamplight.picturesque.rain.particle.StreakParticle;

public final class ParticleSpawner {
   private static final RandomSource RANDOM = RandomSource.create();
   private static final MutableBlockPos pos = new MutableBlockPos();
   private static final MutableBlockPos heightmapPos = new MutableBlockPos();
   public static int afterWeatherTicksLeft = 0;
   public static int spawnAttemptsUntilBlockFXIdle = 0;
   public static int ticksUntilSurfaceFXIdle = 0;
   public static int ticksUntilSkyFXIdle = 0;
   public static int particleCount = 0;
   private static final Long2IntMap heightCache = new Long2IntOpenHashMap();
   private static int lastTick = 0;

   public static void tick(ClientLevel level, Vec3 cameraPos) {
      if (particleCount < ConfigManager.getConfig().perf.particleAmount) {
         tickSkyFX(level, cameraPos);
         tickSurfaceFX(level, cameraPos);
         if (afterWeatherTicksLeft > 0) {
            afterWeatherTicksLeft--;
         }
      }
   }

   public static void onWeatherChange(boolean isRaining) {
      afterWeatherTicksLeft = isRaining ? 0 : RandomSource.create().nextInt(6000);
   }

   public static boolean isIgnored(BlockState state) {
      return ConfigManager.getConfig().compat.weatherIgnoreBlocks.contains(state.typeHolder());
   }

   public static int calculateHeight(ClientLevel level, int x, int z) {
      int y = level.getHeight(Types.MOTION_BLOCKING, x, z);
      if (y == 0 || y == -1) {
         y = VersionUtil.getMaxY(level);
      }

      MutableBlockPos heightPos = new MutableBlockPos(x, y, z);

      while (y > VersionUtil.getMinY(level)) {
         BlockState state = level.getBlockState(heightPos);
         boolean noCollision = state.getCollisionShape(level, heightPos).isEmpty();
         boolean nonFluid = state.getFluidState().isEmpty();
         if (!nonFluid || !noCollision && !isIgnored(state)) {
            break;
         }

         heightPos.setY(--y);
      }

      return y + 1;
   }

   public static int getHeight(ClientLevel level, double x, double z) {
      return getHeight(level, Mth.floor(x), Mth.floor(z));
   }

   public static int getHeight(ClientLevel level, int x, int z) {
      if (ConfigManager.getConfig().compat.weatherIgnoreBlocks.getEntries().isEmpty()) {
         return level.getHeight(Types.MOTION_BLOCKING, x, z);
      }

      if (level.getGameTime() != lastTick) {
         if (level.getGameTime() % 80L == 0L) {
            heightCache.clear();
         }

         lastTick = (int)level.getGameTime();
      }

      long key = (long)x << 32 | z & 4294967295L;
      if (heightCache.containsKey(key)) {
         return heightCache.get(key);
      }

      int customY = calculateHeight(level, x, z);
      heightCache.put(key, customY);
      return customY;
   }

   private static boolean noWeatherHere(ClientLevel level, BlockPos blockPos) {
      return !level.isLoaded(blockPos) || RainShieldCompat.cancelRain(level, blockPos);
   }

   private static float density(ParticleData data) {
      return data.density * WindLinkCompat.density(data.id);
   }

   public static void tickBlockFX(MutableBlockPos sourcePos, BlockState state, RandomSource random) {
      ClientLevel level = Minecraft.getInstance().level;
      if (!noWeatherHere(level, sourcePos)) {
         if (spawnAttemptsUntilBlockFXIdle > 0 || !(level.getRandom().nextFloat() < 0.9F)) {
            spawnAttemptsUntilBlockFXIdle--;
            if (state.getCollisionShape(level, sourcePos).isEmpty() || isIgnored(state)) {
               for (ParticleData data : ParticleLoader.particles.values()) {
                  if (data.enabled && data.weather.isCurrent(level)) {
                     Holder<Biome> biome = level.getBiome(sourcePos);

                     Direction direction = switch (data.spawnPos) {
                        case BLOCK_SIDES -> Plane.HORIZONTAL.getRandomDirection(random);
                        case BLOCK_BOTTOM -> Direction.DOWN;
                        case BLOCK_TOP -> Direction.UP;
                        default -> null;
                     };
                     if (direction != null) {
                        Direction opposite = direction.getOpposite();
                        pos.set(sourcePos.getX() + opposite.getStepX(), sourcePos.getY() + opposite.getStepY(), sourcePos.getZ() + opposite.getStepZ());
                        BlockState blockState = level.getBlockState(pos);
                        FluidState fluidState = blockState.getFluidState();
                        VoxelShape collision = blockState.getCollisionShape(level, pos);
                        if ((!collision.isEmpty() || !fluidState.isEmpty())
                           && !isIgnored(state)
                           && (
                              data.spawnPos == ParticleData.SpawnPos.BLOCK_BOTTOM
                                 || data.spawnPos == ParticleData.SpawnPos.BLOCK_SIDES
                                 || data.spawnPos == ParticleData.SpawnPos.BLOCK_TOP
                           )
                           && data.precipitation.contains(VersionUtil.getPrecipitationAt(level, biome, sourcePos))
                           && density(data) > random.nextFloat()
                           && data.biomeList.contains(biome)
                           && (
                              data.blockList.contains(level.getBlockState(pos).typeHolder())
                                 || data.blockList.contains(level.getBlockState(pos.relative(direction)).typeHolder())
                           )
                           && (!data.needsSkyAccess || sourcePos.getY() >= getHeight(level, sourcePos.getX(), sourcePos.getZ()))) {
                           float p1 = random.nextFloat();
                           float p2 = random.nextFloat();
                           Vector3f relativePos;
                           if (direction.getAxisDirection().equals(AxisDirection.POSITIVE)) {
                              double max = collision.max(direction.getAxis(), p1, p2);
                              if (direction == Direction.UP) {
                                 max = Math.max(max, fluidState.getHeight(level, pos));
                              }

                              if (max == Double.NEGATIVE_INFINITY) {
                                 continue;
                              }

                              max += 0.01;
                              relativePos = new Vector3f(p2 - 0.5F, (float)max - 0.5F, p1 - 0.5F);
                           } else {
                              double min = collision.min(direction.getAxis(), p1, p2);
                              if (min == Double.POSITIVE_INFINITY) {
                                 continue;
                              }

                              min -= 0.01;
                              relativePos = new Vector3f(p2 - 0.5F, (float)min - 0.5F, p1 - 0.5F);
                           }
                           relativePos.rotate(switch (direction) {
                              case UP, DOWN -> new Quaternionf();
                              case SOUTH, NORTH -> new Quaternionf().rotationXYZ((float) (Math.PI / 2), (float) (Math.PI / 2), 0.0F);
                              case EAST, WEST -> new Quaternionf().rotationXYZ((float) (-Math.PI / 2), 0.0F, (float) (-Math.PI / 2));
                              default -> throw new MatchException(null, null);
                           });
                           float x = pos.getX() + relativePos.x + 0.5F;
                           float y = pos.getY() + relativePos.y + 0.5F;
                           float z = pos.getZ() + relativePos.z + 0.5F;
                           if (data.id.equals("streak")) {
                              Minecraft.getInstance().particleEngine.add(new StreakParticle(level, x, y, z, direction, data));
                           } else {
                              data.particleStyle.spawn(level, x, y, z, data);
                           }

                           spawnAttemptsUntilBlockFXIdle = 10000;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static int getSkyParticleDensity(ClientLevel level, float speed) {
      int density = ConfigManager.getConfig().perf.particleAmount / 25;
      if (ticksUntilSkyFXIdle <= 0) {
         density = 4;
      } else {
         ticksUntilSkyFXIdle--;
         density = Mth.lerpInt(level.getThunderLevel(1.0F), density, (int)(density * ConfigManager.getConfig().perf.particleStormDensity));
         density = (int)(density * (1.0F + speed * 2.0F));
      }

      return density;
   }

   public static void tickSkyFX(ClientLevel level, Vec3 cameraPos) {
      float speed = (float)Minecraft.getInstance().getCameraEntity().getDeltaMovement().length();
      int density = getSkyParticleDensity(level, speed);

      for (int i = 0; i < density; i++) {
         float height;
         if (speed < 0.8) {
            height = Mth.abs(Mth.square(RANDOM.nextFloat()) - Mth.square(RANDOM.nextFloat())) * -1.0F + 1.0F;
            height *= 1.0F;
         } else {
            height = RANDOM.nextFloat();
         }

         float theta = (float) (Math.PI * 2) * RANDOM.nextFloat();
         float phi = (float)Math.acos(2.0F * height - 1.0F);
         float x = ConfigManager.getConfig().perf.particleDistance * Mth.sin(phi) * Mth.cos(theta) + (float)cameraPos.x;
         float y = ConfigManager.getConfig().perf.particleDistance * Mth.cos(phi) + (float)cameraPos.y;
         float z = ConfigManager.getConfig().perf.particleDistance * Mth.sin(phi) * Mth.sin(theta) + (float)cameraPos.z;
         pos.set(x, y, z);
         if (!noWeatherHere(level, pos)) {
            if (ConfigManager.getConfig().compat.doSpawnHeightLimit) {
               int cloudHeight = ConfigManager.getConfig().compat.spawnHeightLimit == 0
                  ? VersionUtil.getCloudHeight(level, pos)
                  : ConfigManager.getConfig().compat.spawnHeightLimit;
               if (cloudHeight != 0 && y > cloudHeight) {
                  y = cloudHeight;
                  pos.setY(cloudHeight);
               }
            }

            int heightmapY = getHeight(level, pos.getX(), pos.getZ());
            heightmapPos.set(x, heightmapY - 1, z);
            if (heightmapY < pos.getY()) {
               BlockState blockState = level.getBlockState(heightmapPos);
               Holder<Biome> biome = level.getBiome(pos);
               Precipitation precipitation = VersionUtil.getPrecipitationAt(
                  level, biome, ConfigManager.getConfig().compat.useHeightmapTemp ? heightmapPos : pos
               );
               float spawnChance = RANDOM.nextFloat();

               for (ParticleData data : ParticleLoader.particles.values()) {
                  if (data.enabled
                     && density(data) > spawnChance
                     && data.spawnPos.equals(ParticleData.SpawnPos.SKY)
                     && data.weather.isCurrent(level)
                     && data.precipitation.contains(precipitation)
                     && data.biomeList.contains(biome)
                     && data.blockList.contains(blockState.typeHolder())) {
                     data.particleStyle.spawn(level, x, y, z, data);
                     ticksUntilSkyFXIdle = 100;
                  }
               }
            }
         }
      }
   }

   public static void tickSurfaceFX(ClientLevel level, Vec3 cameraPos) {
      int density;
      if (ticksUntilSurfaceFXIdle <= 0) {
         density = 1;
      } else {
         density = ConfigManager.getConfig().perf.particleAmount / 200;
         ticksUntilSurfaceFXIdle--;
      }

      for (int i = 0; i < density; i++) {
         double x = RANDOM.triangle(cameraPos.x, ConfigManager.getConfig().perf.surfaceRange);
         double z = RANDOM.triangle(cameraPos.z, ConfigManager.getConfig().perf.surfaceRange);
         double y = getHeight(level, x, z);
         heightmapPos.set(x, y - 1.0, z);
         if (!noWeatherHere(level, heightmapPos)) {
            BlockState blockState = level.getBlockState(heightmapPos);
            Holder<Biome> biome = level.getBiome(heightmapPos);
            Precipitation precipitation = VersionUtil.getPrecipitationAt(level, biome, heightmapPos);
            float spawnChance = RANDOM.nextFloat();

            for (ParticleData data : ParticleLoader.particles.values()) {
               if (data.enabled
                  && density(data) > spawnChance
                  && data.spawnPos.equals(ParticleData.SpawnPos.WORLD_SURFACE)
                  && data.weather.isCurrent(level)
                  && data.precipitation.contains(precipitation)
                  && data.biomeList.contains(biome)
                  && data.blockList.contains(blockState.typeHolder())) {
                  data.particleStyle.spawn(level, x, y + RANDOM.nextDouble() + 0.1, z, data);
                  ticksUntilSurfaceFXIdle = 100;
               }
            }
         }
      }
   }
}
