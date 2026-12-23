package com.aura.lamplight.picturesque.tpcam.client;

import com.aura.lamplight.picturesque.tpcam.TpcamStatePayload;
import com.aura.lamplight.picturesque.tpcam.TpcamUseRayPayload;
import com.aura.lamplight.picturesque.tpcam.api.client.world.phys.PickContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

public final class TpcamSync {
   private static final double EPSILON_SQ = 0.02 * 0.02;

   private static LocalPlayer lastPlayer;
   private static TpcamStatePayload lastSent;

   private TpcamSync() {
   }

   public static void tick(Minecraft minecraft) {
      LocalPlayer player = minecraft.player;
      if (player != lastPlayer) {
         lastPlayer = player;
         lastSent = null;
      }
      if (player == null || !ClientPlayNetworking.canSend(TpcamStatePayload.TYPE)) {
         return;
      }
      TpcamStatePayload state = capture(minecraft, player);
      if (lastSent == null || !isSame(state, lastSent)) {
         ClientPlayNetworking.send(state);
         lastSent = state;
      }
   }

   public static void sendUseRay(ClipContext ray, boolean collider) {
      if (ClientPlayNetworking.canSend(TpcamUseRayPayload.TYPE)) {
         ClientPlayNetworking.send(new TpcamUseRayPayload(ray.getFrom(), ray.getTo(), collider));
      }
   }

   private static TpcamStatePayload capture(Minecraft minecraft, LocalPlayer player) {
      if (!Tpcam.getInstance().isTpcam() || minecraft.getCameraEntity() != player || player.isSpectator()) {
         return TpcamStatePayload.INACTIVE;
      }
      Camera camera = minecraft.gameRenderer.mainCamera();
      PickContext context = new PickContext.Builder(camera).withEntity(player).build();
      Vec3 eye = player.getEyePosition(1.0F);
      ClipContext blockRay = context.toClipContext(player.blockInteractionRange(), 1.0F);
      Vec3 entityOrigin = context.entityTrace(player.entityInteractionRange(), 1.0F).left();
      return new TpcamStatePayload(
         true,
         blockRay.getFrom().subtract(eye),
         blockRay.getTo().subtract(eye),
         context.blockContext() == ClipContext.Block.COLLIDER,
         entityOrigin.subtract(eye)
      );
   }

   private static boolean isSame(TpcamStatePayload a, TpcamStatePayload b) {
      return a.active() == b.active()
         && a.collider() == b.collider()
         && a.rayStart().distanceToSqr(b.rayStart()) < EPSILON_SQ
         && a.rayEnd().distanceToSqr(b.rayEnd()) < EPSILON_SQ
         && a.entityOrigin().distanceToSqr(b.entityOrigin()) < EPSILON_SQ;
   }
}
