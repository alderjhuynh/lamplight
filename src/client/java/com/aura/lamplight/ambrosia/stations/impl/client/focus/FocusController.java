package com.aura.lamplight.ambrosia.stations.impl.client.focus;

import com.mojang.blaze3d.platform.Window;
import com.aura.lamplight.ambrosia.stations.api.scene.CameraOrbit;
import com.aura.lamplight.ambrosia.stations.api.scene.CameraRig;
import com.aura.lamplight.ambrosia.stations.api.scene.CameraShot;
import com.aura.lamplight.ambrosia.stations.api.scene.HudOptions;
import com.aura.lamplight.ambrosia.stations.api.scene.InterfaceOptions;
import com.aura.lamplight.ambrosia.stations.api.scene.OrbitKeys;
import com.aura.lamplight.ambrosia.stations.api.scene.SceneDefinition;
import com.aura.lamplight.ambrosia.stations.api.station.Authority;
import com.aura.lamplight.ambrosia.stations.api.station.StationTags;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientRegistry;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.anim.Easing;
import com.aura.lamplight.ambrosia.stations.impl.client.hud.HudSlide;
import com.aura.lamplight.ambrosia.stations.impl.client.menu.MenuSession;
import com.aura.lamplight.ambrosia.stations.impl.client.render.ClearBlocks;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import com.aura.lamplight.ambrosia.stations.impl.network.Packets;
import com.aura.lamplight.ambrosia.stations.platform.ClientPlatform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class FocusController {
   private static final FocusController INSTANCE = new FocusController();
   private static final double ARC_HEIGHT = 0.12;
   private static final double ARC_SHARE = 0.1;
   private static final float HAND_SHARE = 0.3F;
   private static final float HAND_GONE = 0.45F;
   private static final float SEAT_GLIDE = 8.0F;
   private static final long ANSWER_TIMEOUT_MS = 2000L;
   private ClientStation station;
   private FocusController.Phase phase = FocusController.Phase.IDLE;
   private boolean confirmed;
   private long askedAt;
   private float progress;
   private long lastFrameNanos;
   private boolean savedHideGui;
   private float startYaw;
   private float startPitch;
   private float eyeYaw;
   private float eyePitch;
   private final Vector3f basePosition = new Vector3f();
   private final Vector3f baseTarget = new Vector3f();
   private final Vector3f move = new Vector3f();
   private FocusController.CameraPose flightFrom;
   private double flightFromFov;
   private ClientStation flightFromStation;
   private float flightTime;
   private boolean flightOnward;
   private FocusController.CameraPose exitFrom;
   private double exitFromFov;
   private FocusController.CameraPose lastPose;
   private double lastFov;
   private float[] lookBefore;
   private float orbitYaw;
   private float orbitPitch;
   private float orbitZoom = 1.0F;
   private float orbitYawTo;
   private float orbitPitchTo;
   private float orbitZoomTo = 1.0F;
   private float orbitRise;
   private float orbitRiseTo;
   private float keyTurn;
   private float keyClimb;
   private final Quaternionf nodeTurn = new Quaternionf();
   private final Quaternionf nodeTurnTo = new Quaternionf();
   private boolean handFlight;
   private Vec3 startEye = Vec3.ZERO;
   private Vec3 lastEye = Vec3.ZERO;
   private boolean handRight = true;
   private double playerFov = 70.0;

   private FocusController() {
   }

   public static FocusController get() {
      return INSTANCE;
   }

   public boolean isActive() {
      return this.phase != FocusController.Phase.IDLE;
   }

   public boolean isExiting() {
      return this.phase == FocusController.Phase.EXITING;
   }

   public boolean isInteractive() {
      if (!this.confirmed) {
         return false;
      }

      if (this.phase == FocusController.Phase.FOCUSED) {
         return true;
      }

      float from = this.rig().interactiveAt();
      return this.phase == FocusController.Phase.ENTERING && this.flightFrom == null && from < 1.0F && this.progress >= from;
   }

   public ClientStation station() {
      return this.station;
   }

   public void begin(ClientStation target, boolean awaitServer) {
      Minecraft minecraft = Minecraft.getInstance();
      LocalPlayer player = minecraft.player;
      if (player != null) {
         target.setOpenedByUse(!StationTags.isIgniter(player.getMainHandItem()));
         if (this.phase == FocusController.Phase.EXITING && this.station != null && this.station.pos().equals(target.pos())) {
            this.station = target;
            float at = this.blend();
            this.startYaw = this.eyeYaw;
            this.startPitch = this.eyePitch;
            this.exitFrom = null;
            this.lookBefore = null;
            this.confirmed = !awaitServer;
            this.askedAt = Util.getMillis();
            this.phase = FocusController.Phase.ENTERING;
            this.progress = Easing.flightInverse(at);
            this.hudLeaves(minecraft);
            HotbarLayout.reset();
            this.lastFrameNanos = Util.getNanos();
            if (this.confirmed) {
               this.station.setFocusedInternal(true);
            }

            openScreen(minecraft);
         } else if (this.phase == FocusController.Phase.IDLE) {
            this.station = target;
            this.confirmed = !awaitServer;
            this.askedAt = Util.getMillis();
            this.phase = FocusController.Phase.ENTERING;
            this.progress = 0.0F;
            this.lastFrameNanos = Util.getNanos();
            this.startYaw = minecraft.gameRenderer.mainCamera().yRot();
            this.startPitch = minecraft.gameRenderer.mainCamera().xRot();
            this.savedHideGui = minecraft.gui.hud.isHidden();
            this.hudLeaves(minecraft);
            this.flightFrom = null;
            this.exitFrom = null;
            FocusInput.get().look().reset();
            this.resetOrbit();
            this.startHand(minecraft, player, target);
            FocusInput.get().neighbors().reset();
            FocusInput.get().gains().reset();
            HotbarLayout.reset();
            this.snapBaseShot();
            this.lookBefore = new float[]{player.getYRot(), player.getXRot()};
            this.lookAtStation(player);
            if (this.confirmed) {
               this.station.setFocusedInternal(true);
            }

            openScreen(minecraft);
         }
      }
   }

   private void resetOrbitTargets() {
      this.orbitYawTo = 0.0F;
      this.orbitPitchTo = 0.0F;
      this.orbitZoomTo = 1.0F;
      this.orbitRiseTo = 0.0F;
      this.keyTurn = 0.0F;
      this.keyClimb = 0.0F;
      this.nodeTurnTo.identity();
   }

   private void resetOrbit() {
      this.orbitYaw = 0.0F;
      this.orbitYawTo = 0.0F;
      this.orbitPitch = 0.0F;
      this.orbitPitchTo = 0.0F;
      this.orbitZoom = 1.0F;
      this.orbitZoomTo = 1.0F;
      this.orbitRise = 0.0F;
      this.orbitRiseTo = 0.0F;
      this.keyTurn = 0.0F;
      this.keyClimb = 0.0F;
      this.nodeTurn.identity();
      this.nodeTurnTo.identity();
   }

   public boolean orbitTakesKeys() {
      CameraOrbit orbit = this.orbit();
      return orbit != null && orbit.cameraKeys().isPresent();
   }

   private void walkOrbit(CameraOrbit orbit, float dt) {
      OrbitKeys keys = orbit.cameraKeys().orElse(null);
      if (keys != null) {
         boolean free = this.phase != FocusController.Phase.EXITING && this.isInteractive() && FocusScreen.leavesMovementKeys();
         float turnWanted = free ? FocusScreen.movementAxis(true) : 0.0F;
         float climbWanted = free && keys.rises() ? FocusScreen.movementAxis(false) : 0.0F;
         float rate = keys.ease() <= 0.0F ? 1.0F : dt / keys.ease();
         this.keyTurn = this.keyTurn + Clamp.clamp(turnWanted - this.keyTurn, -rate, rate);
         this.keyClimb = this.keyClimb + Clamp.clamp(climbWanted - this.keyClimb, -rate, rate);
         if (this.keyTurn != 0.0F) {
            this.orbitYawTo = this.orbitYawTo + this.keyTurn * keys.turn() * dt;
            if (!orbit.endless()) {
               this.orbitYawTo = Clamp.clamp(this.orbitYawTo, orbit.yaw()[0], orbit.yaw()[1]);
            }
         }

         if (this.keyClimb != 0.0F) {
            this.orbitRiseTo = Clamp.clamp(this.orbitRiseTo + this.keyClimb * keys.climb() * dt, keys.rise()[0], keys.rise()[1]);
         }
      }
   }

   private void startHand(Minecraft minecraft, LocalPlayer player, ClientStation station) {
      this.handFlight = station.isHeld();
      this.startEye = minecraft.gameRenderer.mainCamera().position();
      this.lastEye = this.startEye;
      boolean main = station.heldHand().orElse(InteractionHand.MAIN_HAND) == InteractionHand.MAIN_HAND;
      this.handRight = main == (player.getMainArm() == HumanoidArm.RIGHT);
   }

   public boolean fromHand(ClientStation held) {
      return this.handFlight && held != null && held == this.station && this.rig().heldFrom() == CameraRig.HeldFrom.HAND;
   }

   public FocusController.HandHome heldHome(ClientStation held) {
      if (!this.fromHand(held)) {
         return null;
      } else {
         return this.phase == FocusController.Phase.EXITING
            ? new FocusController.HandHome(this.lastEye, this.eyeYaw, this.eyePitch, this.handRight, this.playerFov)
            : new FocusController.HandHome(this.startEye, this.startYaw, this.startPitch, this.handRight, this.playerFov);
      }
   }

   public CameraOrbit orbit() {
      return this.station != null && this.isInteractive() ? this.rig().orbit().orElse(null) : null;
   }

   public void orbitBy(float dx, float dy) {
      CameraOrbit orbit = this.orbit();
      if (orbit != null) {
         if (orbit.node().isPresent()) {
            Vector3f forward = new Vector3f(this.baseTarget).sub(this.basePosition);
            if (!(forward.lengthSquared() < 1.0E-6F)) {
               forward.normalize();
               Vector3f across = forward.cross(0.0F, 1.0F, 0.0F, new Vector3f());
               if (across.lengthSquared() < 1.0E-6F) {
                  across.set(1.0F, 0.0F, 0.0F);
               }

               across.normalize();
               Vector3f up = across.cross(forward, new Vector3f()).normalize();
               float side = (float)Math.toRadians(dx * orbit.speed());
               float down = (float)Math.toRadians(dy * orbit.speed());
               Quaternionf step = new Quaternionf().rotateAxis(down, across).rotateAxis(side, up);
               this.nodeTurnTo.premul(step).normalize();
            }
         } else {
            this.orbitYawTo = this.orbitYawTo - dx * orbit.speed();
            if (!orbit.endless()) {
               this.orbitYawTo = Clamp.clamp(this.orbitYawTo, orbit.yaw()[0], orbit.yaw()[1]);
            }

            OrbitKeys keys = orbit.cameraKeys().orElse(null);
            if (keys != null && keys.dragRises()) {
               this.orbitRiseTo = Clamp.clamp(this.orbitRiseTo + dy * 1.5F * (keys.rise()[1] - keys.rise()[0]), keys.rise()[0], keys.rise()[1]);
            } else {
               float elevation = this.baseElevation();
               this.orbitPitchTo = Clamp.clamp(this.orbitPitchTo + dy * orbit.speed(), orbit.pitch()[0] - elevation, orbit.pitch()[1] - elevation);
            }
         }
      }
   }

   public void zoomBy(double amount) {
      CameraOrbit orbit = this.orbit();
      if (orbit != null && amount != 0.0) {
         float factor = amount > 0.0 ? 1.0F - orbit.step() : 1.0F / (1.0F - orbit.step());
         this.orbitZoomTo = Clamp.clamp(this.orbitZoomTo * factor, orbit.zoom()[0], orbit.zoom()[1]);
      }
   }

   private float baseElevation() {
      Vector3f offset = new Vector3f(this.basePosition).sub(this.baseTarget);
      float length = offset.length();
      return length < 1.0E-4F ? 0.0F : (float)Math.toDegrees(Math.asin(Clamp.clamp(offset.y / length, -1.0F, 1.0F)));
   }

   private void turnNode(String id, float glide) {
      if (this.station != null && this.station.scene() != null) {
         NodeInstance node = this.station.scene().node(id);
         if (node != null) {
            this.nodeTurn.slerp(this.nodeTurnTo, glide).normalize();
            Quaternionf own = node.definition().transform().quaternion();
            Quaternionf local = new Quaternionf(own).conjugate().mul(this.nodeTurn).mul(own);
            Vector3f angles = local.getEulerAnglesYXZ(new Vector3f());
            node.rotateTo((float)Math.toDegrees(angles.x), (float)Math.toDegrees(angles.y), (float)Math.toDegrees(angles.z), 0.0F);
            node.scaleTo(1.0F / this.orbitZoom, 0.0F);
         }
      }
   }

   private void orbited(Vector3f position, Vector3f target) {
      CameraOrbit orbit = this.rig().orbit().orElse(null);
      if (orbit != null && !orbit.node().isPresent()) {
         OrbitKeys keys = orbit.cameraKeys().orElse(null);
         float tilt = keys == null ? 0.0F : keys.tiltAt(this.orbitRise);
         float near = keys == null ? 1.0F : keys.distanceAt(this.orbitRise);
         if (this.orbitRise != 0.0F) {
            position.y = position.y + this.orbitRise;
            target.y = target.y + this.orbitRise;
         }

         if (this.orbitYaw != 0.0F || this.orbitPitch != 0.0F || this.orbitZoom != 1.0F || tilt != 0.0F || near != 1.0F) {
            Vector3f offset = new Vector3f(position).sub(target);
            float distance = offset.length();
            if (!(distance < 1.0E-4F)) {
               float looksDown = (float)Math.toDegrees(Math.asin(Clamp.clamp(offset.y / distance, -1.0F, 1.0F)));
               double yaw = Math.atan2(offset.x, offset.z) + Math.toRadians(this.orbitYaw);
               double elevation = Math.toRadians(Clamp.clamp(looksDown + this.orbitPitch + tilt, orbit.pitch()[0], orbit.pitch()[1]));
               float far = distance * this.orbitZoom * near;
               position.set(
                  target.x() + (float)(Math.sin(yaw) * Math.cos(elevation)) * far,
                  target.y() + (float)Math.sin(elevation) * far,
                  target.z() + (float)(Math.cos(yaw) * Math.cos(elevation)) * far
               );
            }
         }
      }
   }

   private static void openScreen(Minecraft minecraft) {
      minecraft.gui.setScreen(new FocusScreen());
   }

   public boolean isGoingOver() {
      return this.phase == FocusController.Phase.ENTERING && this.flightFrom != null;
   }

   public void goOver(ClientStation target, boolean awaitServer, float seconds) {
      LocalPlayer player = Minecraft.getInstance().player;
      boolean onward = this.isGoingOver();
      if (player != null && this.canGoOver()) {
         this.flightOnward = onward;
         FocusInput.get().cancel();
         FocusInput.get().look().reset();
         FocusInput.get().neighbors().reset();
         ClientStation left = this.station;
         boolean wasConfirmed = this.confirmed;
         target.setOpenedByUse(false);
         this.flightFrom = this.lastPose;
         this.flightFromFov = this.lastFov;
         this.flightFromStation = left;
         this.flightTime = seconds;
         this.lookBefore = null;
         this.station = target;
         HotbarLayout.reset();
         this.confirmed = !awaitServer;
         this.askedAt = Util.getMillis();
         this.phase = FocusController.Phase.ENTERING;
         this.progress = 0.0F;
         this.lastFrameNanos = Util.getNanos();
         this.snapBaseShot();
         this.lookAtStation(player);
         if (wasConfirmed) {
            left.setFocusedInternal(false);
         }

         if (this.confirmed) {
            this.station.setFocusedInternal(true);
         }
      }
   }

   public boolean canGoOver() {
      return (this.phase == FocusController.Phase.FOCUSED || this.isGoingOver()) && this.station != null && this.lastPose != null && !this.station.isHeld();
   }

   public float goingOver() {
      return this.flightFrom == null ? 1.0F : this.blend();
   }

   private void snapBaseShot() {
      CameraRig rig = this.rig();
      CameraShot seat = this.seatShot(rig);
      this.basePosition.set(seat != null ? seat.position() : rig.position());
      this.baseTarget.set(seat != null ? seat.target() : rig.target());
      this.move.set((Vector3fc)(this.station == null ? new Vector3f() : this.station.cameraMove()));
   }

   private CameraShot seatShot(CameraRig rig) {
      return this.station == null ? null : this.station.seat().map(seat -> rig.seats().get(seat)).orElse(null);
   }

   public void confirm(ClientStation target) {
      if (this.station != null
         && this.station.pos().equals(target.pos())
         && this.phase != FocusController.Phase.EXITING
         && this.phase != FocusController.Phase.IDLE) {
         this.station = target;
         if (!this.confirmed) {
            this.confirmed = true;
            this.lookBefore = null;
            this.station.setFocusedInternal(true);
         }
      }
   }

   public void abort(BlockPos pos) {
      if (this.station != null && this.station.pos().equals(pos)) {
         if (!this.confirmed && this.flightFrom == null) {
            this.stepAside(pos);
         } else {
            this.exit(true);
         }
      }
   }

   public void stepAside(BlockPos pos) {
      if (this.station != null && this.station.pos().equals(pos) && this.phase != FocusController.Phase.IDLE && this.phase != FocusController.Phase.EXITING) {
         float[] look = !this.confirmed && this.flightFrom == null ? this.lookBefore : null;
         this.exit(true);
         Minecraft minecraft = Minecraft.getInstance();
         setHudHidden(minecraft, this.savedHideGui);
         HudSlide.reset();
         LocalPlayer player = minecraft.player;
         if (look != null && player != null) {
            player.setYRot(look[0]);
            player.setXRot(look[1]);
            player.yRotO = look[0];
            player.xRotO = look[1];
            player.yHeadRot = look[0];
         }

         this.phase = FocusController.Phase.IDLE;
         this.progress = 0.0F;
         this.confirmed = false;
         this.station = null;
         this.flightFrom = null;
         this.flightFromStation = null;
         this.exitFrom = null;
         this.lastPose = null;
         this.lookBefore = null;
         ClearBlocks.clear();
      }
   }

   public void serverClosed(BlockPos pos) {
      if (this.station != null && this.station.pos().equals(pos) && this.phase != FocusController.Phase.IDLE) {
         this.exit(false);
      }
   }

   public void requestExit() {
      this.exit(true);
   }

   private void exit(boolean tellServer) {
      if (this.phase != FocusController.Phase.IDLE && this.phase != FocusController.Phase.EXITING) {
         if (tellServer && this.station.type().authority() == Authority.SERVER) {
            ClientPlatform.INSTANCE.sendToServer(new Packets.Close());
         }

         if (this.station.type().authority() == Authority.MENU) {
            MenuSession.get().leave(this.station);
         }

         FocusInput.get().cancel();
         if (this.confirmed) {
            this.station.setFocusedInternal(false);
         }

         if (this.flightFrom != null && this.lastPose != null) {
            this.exitFrom = this.lastPose;
            this.exitFromFov = this.lastFov;
            this.flightFrom = null;
            this.progress = 1.0F;
         } else if (this.phase == FocusController.Phase.ENTERING) {
            this.progress = 1.0F - Easing.flightInverse(1.0F - this.blend());
         }

         this.phase = FocusController.Phase.EXITING;
         Minecraft minecraft = Minecraft.getInstance();
         if (!this.savedHideGui && this.sliding()) {
            setHudHidden(minecraft, false);
            HudSlide.in(this.hud());
         }

         if (minecraft.gui.screen() instanceof FocusScreen) {
            minecraft.gui.setScreen(null);
         }
      }
   }

   private void hudLeaves(Minecraft minecraft) {
      HudSlide.keepHotbar(
         this.station != null
            && this.station.scene() != null
            && this.station.scene().definition().inventoryDrawer().map(drawer -> drawer.keepsHotbar()).orElse(false)
      );
      if (!this.savedHideGui && this.sliding()) {
         setHudHidden(minecraft, false);
         HudSlide.out(this.hud());
      } else {
         this.hudGone(minecraft);
      }
   }

   private void hudGone(Minecraft minecraft) {
      setHudHidden(minecraft, true);
      if (this.sliding()) {
         HudSlide.outAtOnce();
      }
   }

   public boolean toggleInterface() {
      if (this.holdsScreen() && this.hud().hideWithF1()) {
         this.savedHideGui = !this.savedHideGui;
         this.hudGone(Minecraft.getInstance());
         return true;
      } else {
         return false;
      }
   }

   public boolean hidesInterface() {
      return this.holdsScreen() && this.savedHideGui && this.hud().hideWithF1();
   }

   private boolean sliding() {
      return this.options().hideHud() && this.hud().slide();
   }

   public boolean keepsVignette() {
      return this.hud().keepVignette();
   }

   public boolean drawsCameraOverlays() {
      return this.isActive() && !this.savedHideGui && this.options().hideHud() && this.keepsVignette() && Minecraft.getInstance().gui.hud.isHidden();
   }

   private HudOptions hud() {
      return this.station != null && this.station.scene() != null ? this.station.scene().definition().hud() : HudOptions.DEFAULT;
   }

   public void reset() {
      if (this.phase != FocusController.Phase.IDLE) {
         setHudHidden(Minecraft.getInstance(), this.savedHideGui);
      }

      HudSlide.reset();
      MenuSession.get().reset();
      FocusInput.get().cancel();
      FocusInput.get().look().reset();
      this.phase = FocusController.Phase.IDLE;
      this.station = null;
      this.confirmed = false;
      this.flightFrom = null;
      this.flightFromStation = null;
      this.exitFrom = null;
      this.lastPose = null;
      this.lookBefore = null;
      ClearBlocks.clear();
   }

   public boolean holdsScreen() {
      return this.phase == FocusController.Phase.ENTERING || this.phase == FocusController.Phase.FOCUSED;
   }

   public static void dropStaleScreen(Minecraft minecraft) {
      if (minecraft.gui.screen() instanceof FocusScreen && !INSTANCE.holdsScreen()) {
         minecraft.gui.setScreen(null);
      }
   }

   public void frame() {
      HudSlide.frame();
      dropStaleScreen(Minecraft.getInstance());
      if (this.phase != FocusController.Phase.IDLE) {
         if (!this.confirmed
            && this.station != null
            && this.station.type().authority() == Authority.SERVER
            && this.holdsScreen()
            && Util.getMillis() - this.askedAt > 2000L) {
            this.abort(this.station.pos());
            if (this.phase == FocusController.Phase.IDLE) {
               return;
            }
         }

         if (this.phase != FocusController.Phase.EXITING && HudSlide.gone() && !Minecraft.getInstance().gui.hud.isHidden()) {
            setHudHidden(Minecraft.getInstance(), true);
         }

         long now = Util.getNanos();
         float dt = Math.min((float)(now - this.lastFrameNanos) / 1.0E9F, 0.1F);
         this.lastFrameNanos = now;
         FocusInput.get().look().advance(dt);
         CameraOrbit turning = this.rig().orbit().orElse(null);
         if (turning != null) {
            if (this.phase == FocusController.Phase.EXITING) {
               this.resetOrbitTargets();
            }

            this.walkOrbit(turning, dt);
            float glide = 1.0F - (float)Math.exp(-dt * turning.glide());
            this.orbitYaw = this.orbitYaw + (this.orbitYawTo - this.orbitYaw) * glide;
            this.orbitRise = this.orbitRise + (this.orbitRiseTo - this.orbitRise) * glide;
            this.orbitPitch = this.orbitPitch + (this.orbitPitchTo - this.orbitPitch) * glide;
            this.orbitZoom = this.orbitZoom + (this.orbitZoomTo - this.orbitZoom) * glide;
            turning.node().ifPresent(id -> this.turnNode(id, glide));
         }

         CameraRig currentRig = this.rig();
         CameraShot seat = this.seatShot(currentRig);
         float settle = 1.0F - (float)Math.exp(-dt * 8.0F);
         this.basePosition.lerp(seat != null ? seat.position() : currentRig.position(), settle);
         this.baseTarget.lerp(seat != null ? seat.target() : currentRig.target(), settle);
         if (this.station != null) {
            this.move.lerp(this.station.cameraMove(), settle);
         }

         float duration = Math.max(this.flightFrom != null ? this.flightTime : currentRig.transition(), 0.01F);
         Minecraft minecraft = Minecraft.getInstance();
         if (this.phase == FocusController.Phase.ENTERING) {
            this.progress = Math.min(1.0F, this.progress + dt / duration);
            if (this.progress >= 1.0F) {
               this.phase = FocusController.Phase.FOCUSED;
               this.flightFrom = null;
               this.flightFromStation = null;
               this.flightOnward = false;
            }
         } else if (this.phase == FocusController.Phase.EXITING) {
            this.progress = Math.max(0.0F, this.progress - dt / duration);
            if (this.progress <= 0.0F) {
               setHudHidden(minecraft, this.savedHideGui);
               if (this.savedHideGui) {
                  HudSlide.reset();
               }

               this.phase = FocusController.Phase.IDLE;
               this.station = null;
               this.flightFromStation = null;
               this.exitFrom = null;
               this.lastPose = null;
               this.handFlight = false;
               ClearBlocks.clear();
               return;
            }
         }

         ClearBlocks.keep(this.station, this.flightFromStation, dt);
         if ((this.phase == FocusController.Phase.FOCUSED || this.phase == FocusController.Phase.ENTERING)
            && !(minecraft.gui.screen() instanceof FocusScreen)
            && !ClientRegistry.isChildScreen(minecraft.gui.screen())) {
            if (!this.confirmed && minecraft.gui.screen() != null) {
               this.stepAside(this.station.pos());
               return;
            }

            this.exit(true);
         }

         if (minecraft.player == null || !minecraft.player.isAlive()) {
            this.exit(true);
         }
      }
   }

   public CameraRig rig() {
      if (this.station != null && this.station.scene() != null) {
         SceneDefinition scene = this.station.scene().definition();
         return scene.camera();
      } else {
         return CameraRig.DEFAULT;
      }
   }

   public InterfaceOptions options() {
      return this.station != null && this.station.scene() != null ? this.station.scene().definition().ui() : InterfaceOptions.DEFAULT;
   }

   public Vector3fc baseTarget() {
      return this.mirrored(new Vector3f(this.baseTarget)).add(this.move);
   }

   private Vector3f mirrored(Vector3f point) {
      float plane = this.station == null ? Float.NaN : this.station.cameraMirror();
      if (!Float.isNaN(plane)) {
         point.x = 2.0F * plane - point.x;
      }

      return point;
   }

   public float blend() {
      if (this.flightFrom != null) {
         return this.flightOnward ? Easing.outCubic(this.progress) : Easing.flight(this.progress);
      } else {
         return this.phase == FocusController.Phase.EXITING ? 1.0F - Easing.flight(1.0F - this.progress) : Easing.flight(this.progress);
      }
   }

   public float eyeShare() {
      if (this.phase != FocusController.Phase.IDLE && this.station != null) {
         return this.flightFrom != null ? 0.0F : 1.0F - this.blend();
      } else {
         return 1.0F;
      }
   }

   public float flightProgress() {
      return this.phase == FocusController.Phase.IDLE ? 0.0F : this.progress;
   }

   public float arrival() {
      if (this.phase == FocusController.Phase.IDLE) {
         return 0.0F;
      } else {
         return this.phase != FocusController.Phase.FOCUSED && this.flightFrom == null ? this.blend() : 1.0F;
      }
   }

   public float handAway() {
      if (this.phase == FocusController.Phase.IDLE || this.fromHand(this.station)) {
         return 0.0F;
      } else if (this.phase != FocusController.Phase.FOCUSED && this.flightFrom == null) {
         float t = Clamp.clamp(this.progress / 0.3F, 0.0F, 1.0F);
         return t * t * (3.0F - 2.0F * t);
      } else {
         return 1.0F;
      }
   }

   public boolean isHandGone() {
      return this.phase != FocusController.Phase.IDLE && this.fromHand(this.station)
         ? true
         : this.phase == FocusController.Phase.FOCUSED || this.flightFrom != null || this.phase != FocusController.Phase.IDLE && this.progress >= 0.45F;
   }

   public FocusController.CameraPose cameraPose(Vec3 eye, float eyeYaw, float eyePitch) {
      if (this.phase != FocusController.Phase.IDLE && this.station != null) {
         this.eyeYaw = eyeYaw;
         this.eyePitch = eyePitch;
         this.lastEye = eye;
         float t = this.blend();
         FocusController.CameraPose to = this.rigPose();
         FocusController.CameraPose from;
         if (this.flightFrom != null) {
            from = this.flightFrom;
         } else if (this.phase == FocusController.Phase.EXITING) {
            from = new FocusController.CameraPose(eye, eyeYaw, eyePitch);
            if (this.exitFrom != null) {
               to = this.exitFrom;
            }
         } else {
            from = new FocusController.CameraPose(eye, this.startYaw, this.startPitch);
         }

         Vec3 path = to.position().subtract(from.position());
         Vec3 pos = from.position().add(path.scale(t)).add(arc(path).scale(Math.sin(Math.PI * t)));
         float yaw = from.yaw() + Mth.wrapDegrees(to.yaw() - from.yaw()) * t;
         float pitch = Mth.lerp(t, from.pitch(), to.pitch());
         this.lastPose = new FocusController.CameraPose(pos, yaw, pitch);
         return this.lastPose;
      } else {
         return null;
      }
   }

   private static Vec3 arc(Vec3 path) {
      double length = path.length();
      if (length < 1.0E-4) {
         return Vec3.ZERO;
      }

      Vec3 along = path.scale(1.0 / length);
      Vec3 bow = new Vec3(0.0, 1.0, 0.0).subtract(along.scale(along.y));
      double size = bow.length();
      return size < 0.001 ? Vec3.ZERO : bow.scale(Math.max(0.12, length * 0.1) / size);
   }

   private FocusController.CameraPose rigPose() {
      CameraRig rig = this.rig();
      Vector3f position = new Vector3f(this.basePosition);
      Vector3f target = new Vector3f(this.baseTarget);
      float shot = this.inventoryShot();
      if (shot > 0.0F) {
         CameraShot inventory = rig.inventory().get();
         position.lerp(inventory.position(), shot);
         target.lerp(inventory.target(), shot);
      }

      Glance look = FocusInput.get().look();
      if (look.amount() > 0.0F) {
         position.lerp(look.shot().position(), look.amount());
         target.lerp(look.shot().target(), look.amount());
      }

      this.mirrored(position).add(this.move);
      this.mirrored(target).add(this.move);
      this.orbited(position, target);
      Vec3 rigPos = this.station.toWorldSteady(position.x(), position.y(), position.z());
      Vec3 rigTarget = this.station.toWorldSteady(target.x(), target.y(), target.z());
      Vec3 dir = rigTarget.subtract(rigPos);
      float rigYaw = (float)Math.toDegrees(Math.atan2(-dir.x, dir.z));
      float rigPitch = (float)(-Math.toDegrees(Math.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z))));
      return new FocusController.CameraPose(rigPos, rigYaw, rigPitch);
   }

   public double fov(double original) {
      this.playerFov = original;
      if (this.phase == FocusController.Phase.IDLE) {
         return original;
      }

      CameraRig rig = this.rig();
      CameraShot seat = this.seatShot(rig);
      float rigFov = seat != null && seat.fov() > 0.0F ? seat.fov() : rig.fov();
      float shot = this.inventoryShot();
      if (shot > 0.0F && rig.inventory().get().fov() > 0.0F) {
         rigFov = Mth.lerp(shot, rigFov <= 0.0F ? (float)original : rigFov, rig.inventory().get().fov());
      }

      Glance look = FocusInput.get().look();
      if (look.amount() > 0.0F && look.shot().fov() > 0.0F) {
         rigFov = Mth.lerp(look.amount(), rigFov <= 0.0F ? (float)original : rigFov, look.shot().fov());
      }

      double there = rigFov <= 0.0F ? original : keepWidth(rigFov, rig.keepWidth());
      if (this.flightFrom != null) {
         this.lastFov = zoom(this.blend(), this.flightFromFov > 0.0 ? this.flightFromFov : there, there);
      } else if (this.phase == FocusController.Phase.EXITING && this.exitFrom != null) {
         this.lastFov = zoom(this.blend(), original, this.exitFromFov);
      } else {
         this.lastFov = zoom(this.blend(), original, there);
      }

      return this.lastFov;
   }

   private static double zoom(float t, double from, double to) {
      double a = Math.tan(Math.toRadians(Clamp.clamp(from, 1.0, 179.0)) / 2.0);
      double b = Math.tan(Math.toRadians(Clamp.clamp(to, 1.0, 179.0)) / 2.0);
      return 2.0 * Math.toDegrees(Math.atan(a * Math.pow(b / a, t)));
   }

   private static double keepWidth(double fov, float keep) {
      Window window = Minecraft.getInstance().getWindow();
      double aspect = window.getHeight() > 0 ? (double)window.getWidth() / window.getHeight() : keep;
      if (!(keep <= 0.0F) && !(aspect >= keep)) {
         double wider = 2.0 * Math.toDegrees(Math.atan(Math.tan(Math.toRadians(fov) / 2.0) * keep / aspect));
         return Math.min(wider, 170.0);
      } else {
         return fov;
      }
   }

   private float inventoryShot() {
      return this.station != null && !this.rig().inventory().isEmpty() && this.phase != FocusController.Phase.IDLE
         ? Easing.inOutCubic(FocusInput.get().inventoryReveal())
         : 0.0F;
   }

   private void lookAtStation(LocalPlayer player) {
      Vec3 eye = player.getEyePosition();
      Vector3fc target = this.rig().target();
      Vec3 center = this.station.isHeld() ? this.station.toWorldSteady(target.x(), target.y(), target.z()) : this.station.center().add(0.0, 0.3, 0.0);
      Vec3 dir = center.subtract(eye);
      player.setYRot((float)Math.toDegrees(Math.atan2(-dir.x, dir.z)));
      player.setXRot((float)(-Math.toDegrees(Math.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)))));
      player.yHeadRot = player.getYRot();
   }

   private static void setHudHidden(Minecraft minecraft, boolean hidden) {
      if (minecraft.gui.hud.isHidden() != hidden) {
         minecraft.gui.hud.toggle();
      }
   }

   public record CameraPose(Vec3 position, float yaw, float pitch) {
   }

   public record HandHome(Vec3 eye, float yaw, float pitch, boolean right, double fov) {
   }

   private enum Phase {
      IDLE,
      ENTERING,
      FOCUSED,
      EXITING;
   }
}
