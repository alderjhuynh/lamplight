package com.aura.lamplight.picturesque.rain.particle;

import com.mojang.math.Transformation;
import java.util.ArrayList;
import java.util.NoSuchElementException;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Display.BlockDisplay;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.level.block.Block;
import org.joml.AxisAngle4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.aura.lamplight.picturesque.rain.VersionUtil;
import com.aura.lamplight.picturesque.rain.config.ParticleData;
import com.aura.lamplight.client.mixin.picturesque.rain.access.BlockDisplayAccessor;
import com.aura.lamplight.client.mixin.picturesque.rain.access.DisplayAccessor;

public class BlockDisplayParticle extends CustomParticle {
   private static final ArrayList<BlockDisplay> ENTITIES_IN_LEVEL = new ArrayList<>();
   private final BlockDisplay display;

   public BlockDisplayParticle(ClientLevel level, double x, double y, double z, ParticleData data) {
      super(level, x, y, z, data);
      this.display = new BlockDisplay(EntityTypes.BLOCK_DISPLAY, level);
      this.display.setPos(x, y, z);
      Identifier id = VersionUtil.parseId(data.blockId);
      if (id != null) {
         try {
            ((BlockDisplayAccessor)this.display).callSetBlockState(((Block)((Reference)BuiltInRegistries.BLOCK.get(id).get()).value()).defaultBlockState());
         } catch (NoSuchElementException e) {
            this.remove();
         }
      }

      this.rotationVariation = data.rotationAmount;
      this.display.setId(-this.random.nextInt(Integer.MAX_VALUE));
      level.addEntity(this.display);
      ENTITIES_IN_LEVEL.add(this.display);
      this.updateDisplay();
   }

   @Override
   public void extract(QuadParticleRenderState h, Camera camera, float tickPercent) {
   }

   @Override
   public void tick() {
      super.tick();
      this.updateDisplay();
   }

   public void updateDisplay() {
      this.display.setPos(this.x, this.y, this.z);
      float yaw = (float)Math.atan2(-this.xd, this.zd) * (180.0F / (float)Math.PI);
      this.display.setYRot(yaw);
      ((DisplayAccessor)this.display)
         .callSetTransformation(
            new Transformation(
               new Vector3f(0.0F, -Mth.cos(this.roll + 0.8F) * 0.7F, -Mth.cos(this.roll + 5.5F) * 0.7F),
               new Quaternionf(),
               new Vector3f(this.quadSize),
               new Quaternionf(new AxisAngle4f(this.roll, 1.0F, 0.0F, 0.0F))
            )
         );
      ((DisplayAccessor)this.display).callSetTransformationInterpolationDuration(1);
      ((DisplayAccessor)this.display).callSetTransformationInterpolationDelay(0);
   }

   public static void clearAll() {
      ENTITIES_IN_LEVEL.forEach(entity -> entity.remove(RemovalReason.DISCARDED));
      ENTITIES_IN_LEVEL.clear();
   }

   @Override
   public void remove() {
      this.display.remove(RemovalReason.DISCARDED);
      ENTITIES_IN_LEVEL.remove(this.display);
      super.remove();
   }
}
