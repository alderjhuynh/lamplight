package com.aura.lamplight.picturesque.rain.particle;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.AxisAngle4d;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.aura.lamplight.picturesque.rain.VersionUtil;
import com.aura.lamplight.picturesque.rain.config.ParticleData;

public class StreakParticle extends CustomParticle {
   private final Direction direction;

   public StreakParticle(ClientLevel level, double x, double y, double z, Direction direction, ParticleData data) {
      super(level, x, y, z, data);
      this.hasPhysics = true;
      this.yd = -0.1;
      this.direction = direction;
      this.alpha = data.opacity;
      this.setSize(0.01F, 0.01F);
   }

   @Override
   public void tick() {
      super.tick();
      if (this.age % 10 == 0) {
         if (this.random.nextBoolean()) {
            this.gravity = this.random.nextFloat() / 10.0F;
         } else {
            this.gravity = 0.0F;
         }
      }
   }

   @Override
   public void onPositionUpdate() {
   }

   @Override
   public void tickCollisions() {
      if (this.onGround) {
         this.doCollisionAnim = true;
      }

      Vec3 start = new Vec3(this.x, this.y, this.z);
      Vec3 end = start.relative(this.direction.getOpposite(), 0.06F);
      BlockHitResult hit = this.level.clip(VersionUtil.getClipContext(start, end));
      BlockState stateBehind = this.level.getBlockState(hit.getBlockPos());
      FluidState fluidState = this.level.getFluidState(this.pos);
      if (hit.getType().equals(Type.MISS)) {
         if (!this.doCollisionAnim) {
            double var10003 = this.y - 0.05;
            Minecraft.getInstance().particleEngine.createParticle(ParticleTypes.DRIPPING_WATER, this.x, var10003, this.z, 0.0, 0.0, 0.0);
            this.doCollisionAnim = true;
         }
      } else if (!this.data.blockList.contains(stateBehind.typeHolder()) || !fluidState.isEmpty()) {
         this.doCollisionAnim = true;
      }
   }

   @Override
   public void tickCollisionAnim() {
      this.gravity = 0.0F;
      this.yd = 0.0;
      float next = this.collisionAnimProgress - 0.1F;
      if (next <= 0.0F) {
         this.remove();
      } else {
         this.collisionAnimProgress = next;
      }
   }

   @Override
   public void tickFading() {
      this.alpha = this.alpha * this.collisionAnimProgress;
   }

   @Override
   public void extract(QuadParticleRenderState h, Camera camera, float f) {
      Vec3 camPos = VersionUtil.camPos(camera);
      float x = (float)(Mth.lerp(f, this.xo, this.x) - camPos.x());
      float y = (float)(Mth.lerp(f, this.yo, this.y) - camPos.y());
      float z = (float)(Mth.lerp(f, this.zo, this.z) - camPos.z());
      Quaternionf quaternion = new Quaternionf(new AxisAngle4d(this.direction.get2DDataValue() * (float) (Math.PI / 2), 0.0, 1.0, 0.0));
      this.turnBackfaceFlipways(quaternion, new Vector3f(x, y, z));
      this.renderRotatedQuad(h, quaternion, x, y + this.quadSize, z, f);
   }
}
