package com.aura.lamplight.picturesque.rain.particle;

import com.mojang.math.Axis;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.AxisAngle4d;
import org.joml.AxisAngle4f;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector3f;
import com.aura.lamplight.picturesque.rain.ParticleLoader;
import com.aura.lamplight.picturesque.rain.VersionUtil;
import com.aura.lamplight.picturesque.rain.WindManager;
import com.aura.lamplight.picturesque.rain.compat.RainShieldCompat;
import com.aura.lamplight.picturesque.rain.compat.WindLinkCompat;
import com.aura.lamplight.picturesque.rain.config.ConfigManager;
import com.aura.lamplight.picturesque.rain.config.ParticleData;

public class CustomParticle extends WeatherParticle {
   private static final Set<String> dontTintTheseWhenWaterTintDisabled = Set.of(
      "lamplight:rain_0",
      "lamplight:rain_1",
      "lamplight:rain_2",
      "lamplight:rain_3",
      "lamplight:rain_4",
      "lamplight:rain_5",
      "lamplight:rain_6",
      "lamplight:rain_7",
      "lamplight:rain_8",
      "lamplight:rain_9",
      "lamplight:rain_10",
      "lamplight:rain_11",
      "lamplight:rain_12",
      "lamplight:rain_13",
      "lamplight:rain_14",
      "lamplight:rain_15",
      "lamplight:heavy_rain_0",
      "lamplight:heavy_rain_1",
      "lamplight:heavy_rain_2",
      "lamplight:heavy_rain_3"
   );
   public ParticleData data;
   public float oCollisionAnimProgress = 1.0F;
   public float collisionAnimProgress = 1.0F;
   public float speed = 0.0F;
   float rotationVariation;
   BlockHitResult collision = null;
   float baseTemp;
   float distance;
   int maxEdgeBounces = 3;
   float baseSize;
   int edgeBounces = 0;
   private static final float QUARTER_PI = (float) (Math.PI / 4);

   private static float sizeFor(ParticleData data) {
      float lent = WindLinkCompat.spriteSizeFor(data.id);
      return (lent > 0.0F ? lent : data.size) * WindLinkCompat.sizeScale(data.id);
   }

   private static TextureAtlasSprite pickSprite(ClientLevel level, ParticleData data) {
      List<String> sprites = WindLinkCompat.spritesFor(data.id);
      if (sprites == null) {
         sprites = data.spriteLocations;
      }

      return VersionUtil.getSprite(VersionUtil.parseId(sprites.get(level.getRandom().nextInt(sprites.size()))));
   }

   public CustomParticle(ClientLevel level, double x, double y, double z, ParticleData data) {
      super(level, x, y, z, pickSprite(level, data));
      this.data = data;
      this.gravity = data.gravity;
      this.yd = data.spawnPos.equals(ParticleData.SpawnPos.SKY) ? -this.gravity : data.bounciness.floatValue();
      WindManager.applySpawnWind(this, data, level);
      this.baseSize = sizeFor(data);
      this.quadSize = this.baseSize;
      this.alpha = 0.0F;
      this.hasPhysics = false;
      this.setSize(this.quadSize, this.quadSize);
      this.lifetime = ConfigManager.getConfig().perf.particleDistance * 100;
      this.pos = new MutableBlockPos(x, y, z);
      this.oPos = new MutableBlockPos(x, y, z);
      this.baseTemp = ((Biome)level.getBiome(this.pos).value()).getBaseTemperature();
      this.lifetime = data.lifetime;
      this.rotationVariation = data.rotationAmount * ((this.random.nextFloat() - 0.5F) * 2.0F);
      if (data.distanceScaling != 0.0F) {
         this.quadSize = this.getDistanceSize();
      } else {
         this.quadSize = this.baseSize;
      }

      if (ConfigManager.getConfig().compat.waterTint || !dontTintTheseWhenWaterTintDisabled.contains(this.sprite.contents().name().toString())) {
         data.tintType.applyTint(this, level, this.pos, data);
      }

      if (data.rotationType == ParticleData.RotationType.HORIZONTAL) {
         this.roll = (float) (Math.PI / 2) * level.getRandom().nextInt(4);
      }

      this.oRoll = this.roll;
   }

   @Override
   public void tick() {
      this.oQuadSize = this.quadSize;
      super.tick();
      this.distance = (float)VersionUtil.camPos(Minecraft.getInstance().gameRenderer.mainCamera()).distanceTo(new Vec3(this.x, this.y, this.z));
      if (this.distance > this.data.spawnPos.renderDistance() + 0.5) {
         this.remove();
      }

      if (!this.pos.equals(this.oPos)) {
         this.onPositionUpdate();
         this.oPos.set(this.pos);
      }

      this.speed = (float)new Vec3(this.xd, this.yd, this.zd).length();
      this.tickFading();
      if (this.data.distanceScaling != 0.0F && !this.doCollisionAnim) {
         this.quadSize = this.getDistanceSize();
      }

      if (this.data.rotationAmount != 0.0F) {
         this.oRoll = this.roll;
         this.roll = this.roll + this.rotationVariation * this.speed;
      }

      if (this.data.animateSprites) {
         int i = (this.age - 1) % (this.data.spriteLocations.size() - 1);
         String sprite = this.data.spriteLocations.get(i);
         this.setSprite(VersionUtil.getSprite(VersionUtil.parseId(sprite)));
      }

      float rainLevel = this.level.getRainLevel(1.0F);
      if (this.data.tintType == ParticleData.TintType.FOG && rainLevel > 0.0F && rainLevel < 1.0F) {
         this.data.tintType.applyTint(this, this.level, this.pos, this.data);
      }

      WindManager.applyWind(this, this.data, this.level);
      this.tickCollisions();
   }

   public void tickFading() {
      switch (this.data.fadeType) {
         case IN_AND_OUT: {
            int halfLife = this.lifetime / 2;
            this.alpha = (this.age < halfLife ? (float)this.age / halfLife : (float)(-this.age + this.lifetime) / halfLife) * this.data.opacity;
            break;
         }
         case OUT: {
            int halfLife = this.lifetime / 2;
            this.alpha = (float)(-this.age + this.lifetime) / halfLife * this.data.opacity;
            break;
         }
         case DISTANCE:
            float renderDistance = this.data.spawnPos.renderDistance();
            int falloff = 3;
            float falloffDist = renderDistance / falloff;
            float delta = (this.distance + falloffDist) / falloffDist - falloff;
            this.alpha = Mth.lerp(org.joml.Math.clamp(0.0F, 1.0F, delta), this.data.opacity, 0.0F);
      }

      if (this.data.rotationType == ParticleData.RotationType.VERTICAL) {
         float angle = this.getPitchAngleToCamera();
         float newAlpha = -(org.joml.Math.min(angle, (float) (Math.PI / 4)) / (float) (Math.PI / 4)) + 1.0F;
         this.alpha = org.joml.Math.min(this.alpha, newAlpha);
      } else if (this.data.rotationType == ParticleData.RotationType.HORIZONTAL) {
         float angle = this.getPitchAngleToCamera();
         float newAlpha = org.joml.Math.min(angle, 0.4F) / 0.4F;
         this.alpha = org.joml.Math.min(this.alpha, newAlpha);
      }

      this.alpha = this.alpha * this.data.weather.getWeatherLevel(this.level);
   }

   private float getPitchAngleToCamera() {
      Vec3 camPos = VersionUtil.camPos(Minecraft.getInstance().gameRenderer.mainCamera());
      float offsetX = (float)(this.x - camPos.x());
      float offsetY = (float)(this.y - camPos.y());
      float offsetZ = (float)(this.z - camPos.z());
      float localZ = Vector2f.length(offsetX, offsetZ);
      return Mth.abs(org.joml.Math.atan2(offsetY, localZ));
   }

   public static boolean weatherNotAllowed(Level level, BlockPos blockPos) {
      return RainShieldCompat.cancelRain(level, blockPos);
   }

   public boolean climateChanged() {
      return !ConfigManager.getConfig().compat.crossBiomeBorder
         && ((Biome)this.level.getBiome(this.pos).value()).getBaseTemperature() != this.baseTemp
         && !this.data.precipitation.contains(VersionUtil.getPrecipitationAt(this.level, this.level.getBiome(this.pos), this.pos));
   }

   public void onPositionUpdate() {
      if (!this.climateChanged() && !weatherNotAllowed(this.level, this.pos)) {
         BlockState state = this.level.getBlockState(this.pos);
         boolean ignoresBlock = ConfigManager.getConfig().compat.weatherIgnoreBlocks.contains(state.typeHolder());
         boolean isInFluid = !this.level.getFluidState(this.pos).isEmpty();
         if ((!ignoresBlock || isInFluid) && this.level.getBlockState(this.pos).isCollisionShapeFullBlock(this.level, this.pos)) {
            this.remove();
         }
      } else {
         this.doCollisionAnim = true;
      }
   }

   public void tickCollisions() {
      Vec3 deltaMotion = new Vec3(this.xd, this.yd, this.zd);
      float length = (float)(this.quadSize + deltaMotion.length());
      Vec3 quadCenterPos = new Vec3(this.x, this.y, this.z);
      Vec3 quadEdgePos = deltaMotion.normalize().multiply(length, length, length).add(this.x, this.y, this.z);
      BlockHitResult hitResult = this.level.clip(VersionUtil.getClipContext(quadCenterPos, quadEdgePos));
      if (!hitResult.getType().equals(Type.MISS) && !this.doCollisionAnim) {
         this.onCollision(hitResult);
      }
   }

   public void onCollision(BlockHitResult hitResult) {
      BlockState state = this.level.getBlockState(hitResult.getBlockPos());
      if (!ConfigManager.getConfig().compat.weatherIgnoreBlocks.contains(state.typeHolder())) {
         if (!state.getFluidState().isSource() && this.data.bounciness != 0.0F) {
            Vector3f normal = hitResult.getDirection().step();
            float bounciness = this.data.bounciness * this.speed * 6.0F;
            if (normal.y == 0.0F) {
               if (this.edgeBounces++ >= this.maxEdgeBounces) {
                  this.doCollisionAnim = true;
               }

               this.yd += 0.5 * bounciness;
            }

            this.xd = this.xd + normal.x * bounciness;
            this.yd = this.yd + normal.y * bounciness;
            this.zd = this.zd + normal.z * bounciness;
         } else {
            this.collision = hitResult;
            this.doCollisionAnim = true;
         }
      }
   }

   @Override
   public void tickCollisionAnim() {
      float distanceTravelled = this.speed;
      this.oCollisionAnimProgress = this.collisionAnimProgress;
      this.collisionAnimProgress -= distanceTravelled;
      if (!this.data.rotationType.equals(ParticleData.RotationType.RELATIVE_VELOCITY)) {
         this.quadSize = org.joml.Math.max(this.quadSize - distanceTravelled, 0.0F);
      }

      if (this.collisionAnimProgress <= 0.0F) {
         this.remove();
      }
   }

   public float getDistanceSize() {
      float scaledSize = this.baseSize * this.distance * this.data.distanceScaling;
      float size = this.baseSize + scaledSize;
      if (this.data.distanceScaling != 1.0F) {
         return size;
      }

      float max = 70.0F;
      float fov = org.joml.Math.min(VersionUtil.getFOV(), max) / max;
      return size * fov;
   }

   @Override
   public Layer getLayer() {
      return this.data.renderType.get();
   }

   public void extract(QuadParticleRenderState h, Camera camera, float tickPercent) {
      this.data.rotationType.render(h, camera, tickPercent, this);
   }

   public void renderVerticalQuad(QuadParticleRenderState h, Camera camera, float tickPercent) {
      Vec3 camPos = VersionUtil.camPos(camera);
      float offsetX = (float)(Mth.lerp(tickPercent, this.xo, this.x) - camPos.x());
      float offsetY = (float)(Mth.lerp(tickPercent, this.yo, this.y) - camPos.y());
      float offsetZ = (float)(Mth.lerp(tickPercent, this.zo, this.z) - camPos.z());
      Quaternionf quaternion = new Quaternionf();
      quaternion.rotateY(org.joml.Math.atan2(offsetX, offsetZ));
      quaternion.rotateZ(Mth.lerp(tickPercent, this.oRoll, this.roll));
      this.turnBackfaceFlipways(quaternion, new Vector3f(offsetX, offsetY, offsetZ));
      this.renderRotatedQuad(h, quaternion, offsetX, offsetY, offsetZ, tickPercent);
   }

   public void renderRelativeVelocityQuad(QuadParticleRenderState h, Camera camera, float tickPercent) {
      Vec3 camD = Minecraft.getInstance().getCameraEntity().getDeltaMovement();
      Vector3f deltaMotion = new Vector3f((float)(this.xd - camD.x), (float)(this.yd - camD.y), (float)(this.zd - camD.z));
      this.renderVelocityQuad(h, camera, tickPercent, deltaMotion);
   }

   public void renderWorldVelocityQuad(QuadParticleRenderState h, Camera camera, float tickPercent) {
      Vector3f deltaMotion = new Vector3f((float)this.xd, (float)this.yd, (float)this.zd);
      this.renderVelocityQuad(h, camera, tickPercent, deltaMotion);
   }

   public void renderVelocityQuad(QuadParticleRenderState h, Camera camera, float tickPercent, Vector3f deltaMotion) {
      Vec3 camPos = VersionUtil.camPos(camera);
      float offsetX = (float)(Mth.lerp(tickPercent, this.xo, this.x) - camPos.x());
      float offsetY = (float)(Mth.lerp(tickPercent, this.yo, this.y) - camPos.y());
      float offsetZ = (float)(Mth.lerp(tickPercent, this.zo, this.z) - camPos.z());
      float angle = velocityAngle(deltaMotion);
      Vector3f axis = velocityAxis(deltaMotion);
      Quaternionf quaternion = new Quaternionf(new AxisAngle4f(-angle, axis));
      Vector3f transformedOffset = new Vector3f(offsetX, offsetY, offsetZ);
      transformedOffset.rotateAxis(angle, axis.x, axis.y, axis.z);
      quaternion.mul(Axis.YP.rotation(org.joml.Math.atan2(transformedOffset.x, transformedOffset.z) + (float) Math.PI));
      float stretchFactor = org.joml.Math.clamp(0.25F, 1.0F, deltaMotion.lengthSquared());
      if (this.doCollisionAnim) {
         float collisionProg = Mth.lerp(tickPercent, this.oCollisionAnimProgress, this.collisionAnimProgress);
         if (collisionProg < stretchFactor) {
            stretchFactor = collisionProg;
         }
      }

      this.renderSquishyRotatedQuad(h, quaternion, offsetX, offsetY, offsetZ, tickPercent, stretchFactor);
   }

   private static float velocityAngle(Vector3f velocity) {
      Vector3f direction = new Vector3f(velocity);
      float length = direction.lengthSquared();
      if (Float.isFinite(length) && length > 1.0E-20F) {
         direction.normalize();
      } else {
         direction.set(0.0F, -1.0F, 0.0F);
      }

      return org.joml.Math.acos(Math.max(-1.0F, Math.min(1.0F, direction.y)));
   }

   private static Vector3f velocityAxis(Vector3f velocity) {
      Vector3f axis = new Vector3f(-velocity.z(), 0.0F, velocity.x());
      float length = axis.lengthSquared();
      return Float.isFinite(length) && length > 1.0E-20F ? axis.normalize() : axis.set(1.0F, 0.0F, 0.0F);
   }

   public void renderCameraCopyQuad(QuadParticleRenderState h, Camera camera, float tickPercent) {
      Vec3 camPos = VersionUtil.camPos(camera);
      float offsetX = (float)(Mth.lerp(tickPercent, this.xo, this.x) - camPos.x());
      float offsetY = (float)(Mth.lerp(tickPercent, this.yo, this.y) - camPos.y());
      float offsetZ = (float)(Mth.lerp(tickPercent, this.zo, this.z) - camPos.z());
      Quaternionf quaternion = new Quaternionf(camera.rotation());
      if (this.roll != 0.0F) {
         quaternion.rotateZ(Mth.lerp(tickPercent, this.oRoll, this.roll));
      }

      this.renderRotatedQuad(h, quaternion, offsetX, offsetY, offsetZ, tickPercent);
   }

   public void renderHorizontalQuad(QuadParticleRenderState h, Camera camera, float tickPercent) {
      Vec3 camPos = VersionUtil.camPos(camera);
      float offsetX = (float)(Mth.lerp(tickPercent, this.xo, this.x) - camPos.x());
      float offsetY = (float)(Mth.lerp(tickPercent, this.yo, this.y) - camPos.y());
      float offsetZ = (float)(Mth.lerp(tickPercent, this.zo, this.z) - camPos.z());
      Quaternionf quaternion = new Quaternionf(new AxisAngle4d((float) (Math.PI / 2), -1.0, 0.0, 0.0));
      if (this.roll != 0.0F) {
         quaternion.rotateZ(Mth.lerp(tickPercent, this.oRoll, this.roll));
      }

      this.turnBackfaceFlipways(quaternion, new Vector3f(offsetX, offsetY, offsetZ));
      this.renderRotatedQuad(h, quaternion, offsetX, offsetY, offsetZ, tickPercent);
   }

   private void renderSquishyRotatedQuad(QuadParticleRenderState h, Quaternionf quaternion, float x, float y, float z, float tickPercent, float squish) {
      this.extractRotatedQuad(h, quaternion, x, y, z, tickPercent);
   }

   @Override
   public void renderRotatedQuad(QuadParticleRenderState h, Quaternionf quaternion, float offsetX, float offsetY, float offsetZ, float tickPercent) {
      this.extractRotatedQuad(h, quaternion, offsetX, offsetY, offsetZ, tickPercent);
   }

   public static class Provider implements ParticleProvider<SimpleParticleType> {
      ParticleData data;

      public Provider(ParticleData data) {
         this.data = data;
      }

      public Particle createParticle(
         SimpleParticleType parameters,
         ClientLevel level,
         double x,
         double y,
         double z,
         double velocityX,
         double velocityY,
         double velocityZ,
         RandomSource random
      ) {
         this.data = ParticleLoader.particles.get(this.data.id);
         return new CustomParticle(level, x, y, z, this.data);
      }
   }
}
