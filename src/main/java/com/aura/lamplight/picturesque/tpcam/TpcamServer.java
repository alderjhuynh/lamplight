package com.aura.lamplight.picturesque.tpcam;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class TpcamServer {
   private static final int USE_RAY_LIFETIME_TICKS = 20;

   private static final Map<UUID, TpcamStatePayload> STATES = new ConcurrentHashMap<>();
   private static final Map<UUID, PendingRay> USE_RAYS = new ConcurrentHashMap<>();

   private record PendingRay(TpcamUseRayPayload ray, int tick) {
   }

   private TpcamServer() {
   }

   public static void register() {
      PayloadTypeRegistry.serverboundPlay().register(TpcamStatePayload.TYPE, TpcamStatePayload.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(TpcamUseRayPayload.TYPE, TpcamUseRayPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(TpcamStatePayload.TYPE,
         (payload, context) -> setState(context.player(), payload));
      ServerPlayNetworking.registerGlobalReceiver(TpcamUseRayPayload.TYPE,
         (payload, context) -> USE_RAYS.put(context.player().getUUID(),
            new PendingRay(payload, context.server().getTickCount())));
      ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> clear(handler.getPlayer().getUUID()));
      ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> clear(newPlayer.getUUID()));
   }

   private static void setState(ServerPlayer player, TpcamStatePayload state) {
      if (state.active() && isFinite(state.rayStart()) && isFinite(state.rayEnd()) && isFinite(state.entityOrigin())) {
         STATES.put(player.getUUID(), state);
      } else {
         STATES.remove(player.getUUID());
      }
   }

   private static void clear(UUID id) {
      STATES.remove(id);
      USE_RAYS.remove(id);
   }

   public static void clearUseRay(ServerPlayer player) {
      USE_RAYS.remove(player.getUUID());
   }

   @Nullable
   public static Vec3 blockReachOrigin(ServerPlayer player) {
      TpcamStatePayload state = STATES.get(player.getUUID());
      return state == null ? null : reachOrigin(player, state.rayStart());
   }

   @Nullable
   public static Vec3 entityReachOrigin(ServerPlayer player) {
      TpcamStatePayload state = STATES.get(player.getUUID());
      return state == null ? null : reachOrigin(player, state.entityOrigin());
   }

   private static Vec3 reachOrigin(ServerPlayer player, Vec3 offset) {
      double scale = TpcamLimits.clampScale(offset.length(), TpcamLimits.MAX_REACH_ORIGIN_OFFSET);
      return player.getEyePosition().add(offset.scale(scale));
   }

   @Nullable
   public static BlockHitResult clipUseRay(ServerPlayer player, ClipContext.Fluid fluid) {
      PendingRay pending = USE_RAYS.get(player.getUUID());
      if (pending == null || player.level().getServer().getTickCount() - pending.tick() > USE_RAY_LIFETIME_TICKS) {
         return null;
      }
      TpcamUseRayPayload ray = pending.ray();
      return clip(player, ray.from(), ray.to(), ray.collider(), fluid);
   }

   @Nullable
   public static BlockHitResult clipCurrentRay(ServerPlayer player, ClipContext.Fluid fluid) {
      TpcamStatePayload state = STATES.get(player.getUUID());
      if (state == null) {
         return null;
      }
      Vec3 eye = player.getEyePosition();
      return clip(player, eye.add(state.rayStart()), eye.add(state.rayEnd()), state.collider(), fluid);
   }

   @Nullable
   private static BlockHitResult clip(ServerPlayer player, Vec3 from, Vec3 to, boolean collider, ClipContext.Fluid fluid) {
      if (!isFinite(from) || !isFinite(to)) {
         return null;
      }
      Vec3 eye = player.getEyePosition();
      double range = player.blockInteractionRange();
      if (!TpcamLimits.isRayAcceptable(eye.distanceTo(from), from.distanceTo(to), range)) {
         return null;
      }
      BlockHitResult toOrigin = player.level()
         .clip(new ClipContext(eye, from, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
      if (toOrigin.getType() != HitResult.Type.MISS) {
         return null;
      }
      ClipContext.Block shape = collider ? ClipContext.Block.COLLIDER : ClipContext.Block.OUTLINE;
      BlockHitResult hit = player.level().clip(new ClipContext(from, to, shape, fluid, player));
      if (hit.getType() != HitResult.Type.MISS && !TpcamLimits.isHitAcceptable(eye.distanceTo(hit.getLocation()), range)) {
         return null;
      }
      return hit;
   }

   private static boolean isFinite(Vec3 v) {
      return TpcamLimits.isFinite(v.x, v.y, v.z);
   }
}
