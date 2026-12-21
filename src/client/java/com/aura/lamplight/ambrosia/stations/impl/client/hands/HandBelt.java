package com.aura.lamplight.ambrosia.stations.impl.client.hands;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.aura.lamplight.ambrosia.stations.api.client.HandFeel;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneDraw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class HandBelt {
   private static final double HIP = 0.82;
   private static final double[][] PLACES = new double[][]{{0.3, 0.0}, {-0.3, 0.0}, {0.17, 0.2}};
   private static final double PUT_WITHIN = 0.2;
   private static final double TAKE_WITHIN = 0.16;
   private static final float SIZE = 0.32F;
   private static final HandBelt.Hung[] HUNG = new HandBelt.Hung[PLACES.length];
   private static final int[] NEAR = new int[]{-1, -1};

   private HandBelt() {
   }

   private static Vec3 place(LocalPlayer player, int i, float partialTick) {
      float yaw = Mth.lerp(partialTick, player.yBodyRotO, player.yBodyRot) * (float) (Math.PI / 180.0);
      Vec3 feet = player.getPosition(partialTick);
      double forwardX = -Mth.sin(yaw);
      double forwardZ = Mth.cos(yaw);
      double rightX = -Mth.cos(yaw);
      double rightZ = -Mth.sin(yaw);
      double right = PLACES[i][0];
      double forward = PLACES[i][1];
      return new Vec3(feet.x + rightX * right + forwardX * forward, feet.y + 0.82, feet.z + rightZ * right + forwardZ * forward);
   }

   static void tick(LocalPlayer player) {
      for (int i = 0; i < HUNG.length; i++) {
         HandBelt.Hung hung = HUNG[i];
         if (hung != null && !ItemStack.isSameItemSameComponents(player.getInventory().getItem(hung.slot()), hung.stack())) {
            HUNG[i] = null;
         }
      }

      for (InteractionHand hand : InteractionHand.values()) {
         HandPose pose = Hands.pose(hand);
         int near = pose != null && !HandProps.holds(hand) ? nearest(player, pose.position(), 0.16, true) : -1;
         if (near >= 0 && near != NEAR[hand.ordinal()]) {
            Hands.feel(hand, HandFeel.TICK, 0.8F);
         }

         NEAR[hand.ordinal()] = near;
      }
   }

   private static int nearest(LocalPlayer player, Vec3 at, double within, boolean hung) {
      int best = -1;
      double bestDistance = within * within;

      for (int i = 0; i < PLACES.length; i++) {
         if (HUNG[i] != null == hung) {
            double distance = place(player, i, 1.0F).distanceToSqr(at);
            if (distance <= bestDistance) {
               bestDistance = distance;
               best = i;
            }
         }
      }

      return best;
   }

   static boolean put(LocalPlayer player, int slot, ItemStack stack, Vec3 at) {
      int free = nearest(player, at, 0.2, false);
      if (free >= 0 && !stack.isEmpty()) {
         for (int i = 0; i < HUNG.length; i++) {
            if (HUNG[i] != null && HUNG[i].slot() == slot) {
               HUNG[i] = null;
            }
         }

         HUNG[free] = new HandBelt.Hung(slot, stack.copy());
         return true;
      } else {
         return false;
      }
   }

   static HandBelt.Hung take(LocalPlayer player, Vec3 at) {
      int near = nearest(player, at, 0.16, true);
      if (near < 0) {
         return null;
      }

      HandBelt.Hung hung = HUNG[near];
      HUNG[near] = null;
      return hung;
   }

   static String describe() {
      StringBuilder text = new StringBuilder("belt");

      for (int i = 0; i < HUNG.length; i++) {
         text.append(' ').append(i).append('=').append(HUNG[i] == null ? "-" : HUNG[i].stack().getItem() + "@" + HUNG[i].slot());
      }

      return text.toString();
   }

   static void render(PoseStack poseStack, SceneBuffers buffers, Vec3 camera, float partialTick) {
      Minecraft minecraft = Minecraft.getInstance();
      LocalPlayer player = minecraft.player;
      if (player != null && minecraft.level != null) {
         float yaw = Mth.lerp(partialTick, player.yBodyRotO, player.yBodyRot);

         for (int i = 0; i < HUNG.length; i++) {
            HandBelt.Hung hung = HUNG[i];
            if (hung != null) {
               Vec3 at = place(player, i, partialTick);
               poseStack.pushPose();
               poseStack.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
               poseStack.mulPose(Axis.YP.rotationDegrees(-yaw + (PLACES[i][0] > 0.0 ? 90.0F : -90.0F)));
               poseStack.mulPose(Axis.ZP.rotationDegrees(135.0F));
               poseStack.scale(0.32F, 0.32F, 0.32F);
               SceneDraw.item(
                  hung.stack(),
                  ItemDisplayContext.FIXED,
                  LightCoordsUtil.getLightCoords(minecraft.level, BlockPos.containing(at)),
                  OverlayTexture.NO_OVERLAY,
                  poseStack,
                  buffers,
                  minecraft.level,
                  0
               );
               poseStack.popPose();
            }
         }
      }
   }

   record Hung(int slot, ItemStack stack) {
   }
}
