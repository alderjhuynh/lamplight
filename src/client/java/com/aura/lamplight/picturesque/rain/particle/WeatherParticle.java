package com.aura.lamplight.picturesque.rain.particle;

import com.mojang.math.Axis;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.aura.lamplight.picturesque.rain.ParticleSpawner;
import com.aura.lamplight.picturesque.rain.config.ConfigManager;
import com.aura.lamplight.picturesque.rain.config.ParticleData;

public abstract class WeatherParticle extends SingleQuadParticle {
   protected MutableBlockPos pos;
   protected MutableBlockPos oPos;
   boolean doCollisionAnim = false;
   float oQuadSize;

   protected WeatherParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
      super(level, x, y, z, sprite);
      this.setSprite(sprite);
      this.hasPhysics = false;
      this.setSize(this.quadSize, this.quadSize);
      this.lifetime = ConfigManager.getConfig().perf.particleDistance * 100;
      this.pos = new MutableBlockPos(x, y, z);
      this.oPos = new MutableBlockPos(x, y, z);
      ParticleSpawner.particleCount++;
   }

   public void remove() {
      if (this.isAlive()) {
         ParticleSpawner.particleCount--;
      }

      super.remove();
   }

   public Layer getLayer() {
      return ParticleData.RenderType.TRANSLUCENT.get();
   }

   public void tick() {
      super.tick();
      this.oQuadSize = this.quadSize;
      this.pos.set(this.x, this.y, this.z);
      if (this.doCollisionAnim) {
         this.tickCollisionAnim();
      }
   }

   public void move(double x, double y, double z) {
      if (this.hasPhysics) {
         super.move(x, y, z);
      } else {
         this.setPos(this.x + this.xd, this.y + this.yd, this.z + this.zd);
      }
   }

   public float getQuadSize(float scaleFactor) {
      return Mth.lerp(scaleFactor, this.oQuadSize, this.quadSize);
   }

   public abstract void tickCollisionAnim();

   public Quaternionf turnBackfaceFlipways(Quaternionf quaternion, Vector3f cameraOffset) {
      Vector3f normal = new Vector3f(0.0F, 0.0F, 1.0F);
      normal.rotate(quaternion).normalize();
      float dot = normal.dot(cameraOffset);
      return dot > 0.0F ? quaternion.mul(Axis.YP.rotation((float) Math.PI)) : quaternion;
   }

   public void renderRotatedQuad(QuadParticleRenderState h, Quaternionf quaternion, float offsetX, float offsetY, float offsetZ, float tickPercent) {
      this.extractRotatedQuad(h, quaternion, offsetX, offsetY, offsetZ, tickPercent);
   }
}
