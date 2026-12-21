package com.aura.lamplight.ambrosia.stations.impl.client.hands;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.client.body.HandsRenderer;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class HandGhost {
   private static final double FROM = 0.02;
   private static final double FULL = 0.1;
   private static final float CLEAREST = 0.55F;
   private static final float PALM_ALONG = 9.0F;
   private static final float SCALE = 0.9F;
   private static final float FADE_FROM = 0.55F;
   private static final float FADE_TO = 0.85F;
   public static int drawn;

   private HandGhost() {
   }

   public static void render(PoseStack poseStack, SceneBuffers buffers, Vec3 camera) {
      Minecraft minecraft = Minecraft.getInstance();
      LocalPlayer player = minecraft.player;
      if (Hands.isActive() && player != null) {
         drawn = 0;
         if (minecraft.getEntityRenderDispatcher().getRenderer(player) instanceof AvatarRenderer<?> renderer) {
            PlayerModel var25 = (PlayerModel)renderer.getModel();
            boolean slim = player.getSkin().model() == PlayerModelType.SLIM;

            for (InteractionHand hand : InteractionHand.values()) {
               double depth = HandSolid.depth(hand);
               HandPose pose = Hands.pose(hand);
               if (!(depth < 0.02) && pose != null) {
                  float alpha = 0.55F * Clamp.clamp((float)((depth - 0.02) / 0.08), 0.0F, 1.0F);
                  boolean right = hand == InteractionHand.MAIN_HAND == (player.getMainArm() == HumanoidArm.RIGHT);
                  ModelPart arm = right ? var25.rightArm : var25.leftArm;
                  ModelPart sleeve = right ? var25.rightSleeve : var25.leftSleeve;
                  float middle = (right ? -1.0F : 1.0F) * (slim ? 0.5F : 1.0F);
                  Vec3 palm = pose.position();
                  poseStack.pushPose();
                  poseStack.translate(palm.x - camera.x, palm.y - camera.y, palm.z - camera.z);
                  poseStack.mulPose(new Quaternionf(pose.rotation()));
                  poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
                  poseStack.scale(-0.9F, -0.9F, 0.9F);
                  poseStack.translate(-middle / 16.0F, -0.5625F, 0.0F);
                  Matrix4f placed = poseStack.last().pose();
                  Vector3f shoulder = placed.transformPosition(new Vector3f(middle / 16.0F, -0.125F, 0.0F));
                  Vector3f end = placed.transformPosition(new Vector3f(middle / 16.0F, 0.625F, 0.0F));
                  VertexConsumer consumer = new HandsRenderer.Fading(
                     buffers.getBuffer(SceneRenderer.ghostHand(player.getSkin().body().texturePath())), shoulder, end, 0.55F, 0.85F
                  );
                  draw(arm, poseStack, consumer, alpha);
                  if (player.isModelPartShown(right ? PlayerModelPart.RIGHT_SLEEVE : PlayerModelPart.LEFT_SLEEVE)) {
                     draw(sleeve, poseStack, consumer, alpha);
                  }

                  poseStack.popPose();
                  drawn++;
               }
            }
         }
      }
   }

   private static void draw(ModelPart part, PoseStack poseStack, VertexConsumer consumer, float alpha) {
      PartPose kept = part.storePose();
      boolean visible = part.visible;
      part.loadPose(PartPose.ZERO);
      part.visible = true;
      part.render(poseStack, consumer, 15728880, OverlayTexture.NO_OVERLAY, Math.round(alpha * 255.0F) << 24 | 16777215);
      part.loadPose(kept);
      part.visible = visible;
   }
}
