package com.aura.lamplight.ambrosia.stations.impl.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class HandsRenderer {
   private static final float MODEL_SCALE = 0.9375F;
   private static final float MODEL_DROP = 1.501F;
   private static final float ARM_TOP = -2.0F;
   private static final float ARM_END = 10.0F;
   private static final float FADE_FROM = 0.22F;
   private static final float FADE_TO = 0.68F;

   private HandsRenderer() {
   }

   public static void draw(ClientStation station, PoseStack poseStack, Vec3 camera, SceneBuffers buffers) {
      BodyAnimation animation = BodyAnimator.get().ownHands(station);
      if (animation != null) {
         Minecraft minecraft = Minecraft.getInstance();
         AbstractClientPlayer player = animation.player();
         float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true);
         if (minecraft.getEntityRenderDispatcher().getRenderer(player) instanceof AvatarRenderer<?> renderer) {
            PlayerModel var26 = (PlayerModel)renderer.getModel();
            ModelPart[] arms = new ModelPart[]{var26.rightArm, var26.leftArm};
            ModelPart[] sleeves = new ModelPart[]{var26.rightSleeve, var26.leftSleeve};
            boolean[] shown = new boolean[arms.length + sleeves.length];

            for (int root = 0; root < arms.length; root++) {
               shown[root] = arms[root].visible;
               shown[arms.length + root] = sleeves[root].visible;
               arms[root].resetPose();
               arms[root].visible = true;
            }

            var26.rightSleeve.visible = player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);
            var26.leftSleeve.visible = player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE);
            animation.applyArms(var26);
            Vec3 root = player.getPosition(partialTick).add(animation.offset());
            float yaw = animation.turns() ? animation.yaw() : Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
            poseStack.pushPose();
            poseStack.translate(root.x - camera.x, root.y - camera.y, root.z - camera.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            poseStack.scale(-0.9375F, -0.9375F, 0.9375F);
            poseStack.translate(0.0F, -1.501F, 0.0F);
            int light = LightCoordsUtil.getLightCoords(player.level(), BlockPos.containing(root.x, root.y + 1.2, root.z));
            VertexConsumer consumer = buffers.getBuffer(RenderTypes.entityTranslucentCullItemTarget(player.getSkin().body().texturePath()));
            float stance = Clamp.clamp(animation.weight() * 1.5F, 0.0F, 1.0F);

            for (int i = 0; i < arms.length; i++) {
               boolean right = i == 0;
               float alpha = stance * Clamp.clamp(animation.armAtWork(right) * 1.4F, 0.0F, 1.0F);
               if (!(alpha < 0.02F)) {
                  ModelPart arm = arms[i];
                  poseStack.pushPose();
                  arm.translateAndRotate(poseStack);
                  Matrix4f placed = poseStack.last().pose();
                  float middle = (right ? -1.0F : 1.0F) / 16.0F;
                  Vector3f shoulder = placed.transformPosition(new Vector3f(middle, -0.125F, 0.0F));
                  Vector3f palm = placed.transformPosition(new Vector3f(middle, 0.625F, 0.0F));
                  poseStack.popPose();
                  arm.render(
                     poseStack,
                     new HandsRenderer.Fading(consumer, shoulder, palm),
                     light,
                     OverlayTexture.NO_OVERLAY,
                     Math.round(alpha * 255.0F) << 24 | 16777215
                  );
               }
            }

            poseStack.popPose();

            for (int i = 0; i < arms.length; i++) {
               arms[i].resetPose();
               arms[i].visible = shown[i];
               sleeves[i].visible = shown[arms.length + i];
            }
         }
      }
   }

   public static final class Fading implements VertexConsumer {
      private final VertexConsumer to;
      private final Vector3f shoulder;
      private final Vector3f along;
      private final float fadeFrom;
      private final float fadeTo;

      Fading(VertexConsumer to, Vector3f shoulder, Vector3f palm) {
         this(to, shoulder, palm, 0.22F, 0.68F);
      }

      public Fading(VertexConsumer to, Vector3f shoulder, Vector3f palm, float fadeFrom, float fadeTo) {
         this.to = to;
         this.shoulder = shoulder;
         this.fadeFrom = fadeFrom;
         this.fadeTo = fadeTo;
         this.along = new Vector3f(palm).sub(shoulder);
         this.along.div(Math.max(this.along.lengthSquared(), 1.0E-6F));
      }

      private float seen(float x, float y, float z) {
         float share = (x - this.shoulder.x) * this.along.x + (y - this.shoulder.y) * this.along.y + (z - this.shoulder.z) * this.along.z;
         float t = Clamp.clamp((share - this.fadeFrom) / (this.fadeTo - this.fadeFrom), 0.0F, 1.0F);
         return t * t * (3.0F - 2.0F * t);
      }

      public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float normalX, float normalY, float normalZ) {
         int alpha = Math.round((color >>> 24) * this.seen(x, y, z));
         this.to.addVertex(x, y, z, alpha << 24 | color & 16777215, u, v, overlay, light, normalX, normalY, normalZ);
      }

      public VertexConsumer addVertex(float x, float y, float z) {
         this.to.addVertex(x, y, z);
         return this;
      }

      public VertexConsumer setColor(int red, int green, int blue, int alpha) {
         this.to.setColor(red, green, blue, alpha);
         return this;
      }

      public VertexConsumer setColor(int argb) {
         this.to.setColor(argb);
         return this;
      }

      public VertexConsumer setUv(float u, float v) {
         this.to.setUv(u, v);
         return this;
      }

      public VertexConsumer setUv1(int u, int v) {
         this.to.setUv1(u, v);
         return this;
      }

      public VertexConsumer setUv2(int u, int v) {
         this.to.setUv2(u, v);
         return this;
      }

      public VertexConsumer setLineWidth(float width) {
         this.to.setLineWidth(width);
         return this;
      }

      public VertexConsumer setNormal(float x, float y, float z) {
         this.to.setNormal(x, y, z);
         return this;
      }
   }
}
