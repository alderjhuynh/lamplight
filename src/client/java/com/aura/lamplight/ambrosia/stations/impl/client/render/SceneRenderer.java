package com.aura.lamplight.ambrosia.stations.impl.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.client.StationsClient;
import com.aura.lamplight.ambrosia.stations.api.client.NodePainter;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.api.scene.InterfaceOptions;
import com.aura.lamplight.ambrosia.stations.api.scene.InventoryLayout;
import com.aura.lamplight.ambrosia.stations.api.scene.LightDefinition;
import com.aura.lamplight.ambrosia.stations.api.scene.NodeDefinition;
import com.aura.lamplight.ambrosia.stations.api.scene.PlaceSurface;
import com.aura.lamplight.ambrosia.stations.api.scene.PlacingOptions;
import com.aura.lamplight.ambrosia.stations.api.scene.PlacingPhysics;
import com.aura.lamplight.ambrosia.stations.api.scene.PourOptions;
import com.aura.lamplight.ambrosia.stations.api.scene.SlotBinding;
import com.aura.lamplight.ambrosia.stations.api.scene.TankBinding;
import com.aura.lamplight.ambrosia.stations.api.scene.Visual;
import com.aura.lamplight.ambrosia.stations.api.state.ItemPose;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.action.StationAction;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStations;
import com.aura.lamplight.ambrosia.stations.impl.client.HiddenBlocks;
import com.aura.lamplight.ambrosia.stations.impl.client.body.BodyAnimator;
import com.aura.lamplight.ambrosia.stations.impl.client.body.HandsRenderer;
import com.aura.lamplight.ambrosia.stations.impl.client.debug.DebugView;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusController;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusInput;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.Projector;
import com.aura.lamplight.ambrosia.stations.impl.client.fx.LiquidRenderer;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.HandGhost;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.HandProps;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.HandTray;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.Hands;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.HandsSession;
import com.aura.lamplight.ambrosia.stations.impl.client.mesh.Mesh;
import com.aura.lamplight.ambrosia.stations.impl.client.mesh.MeshLibrary;
import com.aura.lamplight.ambrosia.stations.impl.client.motion.Motions;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.PlacedItem;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.PlacedShape;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.SceneInstance;
import com.aura.lamplight.ambrosia.stations.platform.ClientPlatform;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class SceneRenderer {
   private static final double RENDER_RANGE = 40.0;
   private static final double VIEW_MARGIN = 2.0;
   private static final float UNSEEN_STEP = 0.05F;
   private static final double FAR_STEP_FROM = 24.0;
   private static final float FAR_STEP = 0.033333335F;
   private static final float RESTING_STEP = 0.05F;
   private static final float RESTING_UNSEEN_STEP = 0.25F;
   private static final RenderType OVERLAY = RenderTypes.entityTranslucentCullItemTarget(TextureAtlas.LOCATION_BLOCKS);
   private static final RenderType ITEM_OVERLAY = RenderTypes.entityTranslucentCullItemTarget(TextureAtlas.LOCATION_ITEMS);
   private static final Set<RenderType> ITEM_ATLAS_TYPES = Set.of(
      Sheets.cutoutItemSheet(),
      Sheets.translucentItemSheet(),
      RenderTypes.entityCutout(TextureAtlas.LOCATION_ITEMS),
      RenderTypes.entityTranslucentCullItemTarget(TextureAtlas.LOCATION_ITEMS)
   );
   private static final RenderType CLEAR = StationsRenderTypes.clearBlockSheet();
   private static final float COUNT_GAP = 0.3F;
   private static final float BAR_CLEARANCE = 0.25F;
   private static final RenderType ITEMS = StationsRenderTypes.itemSheet();
   private static final List<RenderType> ITEM_TYPES = List.of(
      Sheets.cutoutBlockItemSheet(),
      Sheets.translucentBlockItemSheet(),
      Sheets.cutoutItemSheet(),
      Sheets.translucentItemSheet()
   );
   private static final int ORDER_BACKDROP = 999;
   private static final int ORDER_OVERLAY = 1000;
   private static final int ORDER_ITEMS = 1001;
   private static final int ORDER_CLEAR = 1002;
   private static final int ORDER_REST = 1003;
   private static final int ORDER_FADING = 1004;
   private static final int ORDER_OUTLINES = 1005;
   private static final int ORDER_COUNTS = 1006;
   private static SceneBuffers sceneSource;
   private static final RecordedBuffers CLEAR_BUFFERS = new RecordedBuffers();
   private static final RecordedBuffers SCENE_BUFFERS = new RecordedBuffers();
   private static final RecordedBuffers MOTION_BUFFERS = new RecordedBuffers();
   private static final RecordedBuffers OUTLINE_BUFFERS = new RecordedBuffers();
   private static final Identifier HIGHLIGHT_SPRITE = Identifier.fromNamespaceAndPath("lamplight", "block/white");
   private static final float SHADOW_SHEAR_X = -0.22F;
   private static final float LANDING_FADE = 0.45F;
   private static final float SHADOW_SHEAR_Z = 0.3F;
   private static final Vector3fc LIGHT_DIRECTION = new Vector3f(0.22F, 1.0F, -0.3F).normalize();
   private static final Set<Identifier> WARNED_MODELS = new HashSet<>();
   private static RenderType pool;
   private static final List<SceneRenderer.Count> PENDING_COUNTS = new ArrayList<>();
   private static final List<SceneRenderer.Count> ON_TOP_COUNTS = new ArrayList<>();
   private static boolean onTopPass;
   private static boolean splitOnTop;
   private static final List<Consumer<SceneBuffers>> PENDING_OUTLINES = new ArrayList<>();
   private static final List<Consumer<SceneBuffers>> PENDING_SEEN_OUTLINES = new ArrayList<>();
   private static int outlineColor = 16777215;
   private static final float BOARD_THICKNESS = 1.0F;
   private static long lastFrame = Util.getNanos();
   private static InterfaceOptions ui = InterfaceOptions.DEFAULT;
   private static Camera debugCamera;
   private static PoseStack debugPose;
   private static final Matrix4f TO_WORLD = new Matrix4f();
   private static BlockPos drawnPos;
   private static ItemStack drawnHeld = ItemStack.EMPTY;
   private static boolean drawnOpen;
   private static Vec3 drawnCamera;
   private static List<float[]> drawnLights;
   private static List<PlaceSurface> drawnSurfaces = List.of();
   private static final Matrix4f TO_STATION = new Matrix4f();
   private static final Matrix3f NORMAL_TO_STATION = new Matrix3f();
   private static final double ON_SIDE = 0.005;

   private SceneRenderer() {
   }

   public static RenderType ghostHand(Identifier skin) {
      return StationsRenderTypes.ghostHand(skin);
   }

   public static void render(SubmitNodeCollector collector, PoseStack poseStack, Matrix4f modelView, Matrix4f projection, Camera camera) {
      try {
         renderStations(collector, poseStack, modelView, projection, camera);
         Motions.get().render(MOTION_BUFFERS, poseStack, camera);
         MOTION_BUFFERS.submitAll(collector.order(1003));
      } finally {
         SCENE_BUFFERS.clear();
         MOTION_BUFFERS.clear();
         CLEAR_BUFFERS.clear();
         OUTLINE_BUFFERS.clear();
         PENDING_COUNTS.clear();
         ON_TOP_COUNTS.clear();
         onTopPass = false;
         PENDING_OUTLINES.clear();
         PENDING_SEEN_OUTLINES.clear();
         HiddenBlocks.frame();
         ClientStations.get().syncHiddenBlocks();
      }
   }

   private static void renderStations(SubmitNodeCollector collector, PoseStack poseStack, Matrix4f modelView, Matrix4f projection, Camera camera) {
      Projector.capture(projection, new Matrix4f(modelView).mul(poseStack.last().pose()), camera.position());
      TO_WORLD.set(poseStack.last().pose()).invert();
      SmoothPass.begin(projection, modelView);
      long now = Util.getNanos();
      float dt = Minecraft.getInstance().isPaused() ? 0.0F : Math.min((float)(now - lastFrame) / 1.0E9F, 0.1F);
      lastFrame = now;
      Minecraft minecraft = Minecraft.getInstance();
      ClientLevel level = minecraft.level;
      if (level != null) {
         if (FocusController.get().isInteractive()) {
            FocusInput.get().frameFromRenderer();
         }

         if (Hands.isTracking()) {
            BodyAnimator.get().frame();
            if (FocusController.get().isActive()) {
               FocusController.get().frame();
            }
         }

         HandsSession.frame();
         Vec3 cameraPos = camera.position();
         debugCamera = camera;
         debugPose = new PoseStack();
         debugPose.last().pose().set(poseStack.last().pose());
         debugPose.last().normal().set(poseStack.last().normal());
         List<ClientStation> stations = new ArrayList<>(ClientStations.get().all());
         if (!stations.isEmpty()) {
            RenderType translucent = StationsRenderTypes.translucentCullBlockSheet();
            SceneBuffers scene = typex -> typex != translucent ? SCENE_BUFFERS.getBuffer(typex) : CLEAR_BUFFERS.getBuffer(CLEAR);
            sceneSource = scene;
            Frustum view = camera.getCullFrustum();
            splitOnTop = Hands.isTracking() && SmoothPass.drawsOnTop();

            for (ClientStation station : stations) {
               boolean drawn = isDrawn(station, cameraPos) && !ClearBlocks.hides(station.pos());
               Vec3 center = station.center();
               boolean seen = station.isInSession() || drawn && view.isVisible(AABB.ofSize(center, 1.0, 1.0, 1.0).inflate(2.0));
               boolean resting = station.isResting();
               if (!seen || resting || !station.isInSession() && !(center.distanceToSqr(cameraPos) < 576.0)) {
                  if (seen) {
                     station.frameUnseen(dt, resting ? 0.05F : 0.033333335F);
                  } else {
                     station.frameUnseen(dt, resting ? 0.25F : 0.05F);
                  }
               } else {
                  station.frame(dt);
               }

               if (drawn && seen && (!station.isResting() || DebugView.isOn() || !station.scene().drawsNothing(SceneRenderer::draws))) {
                  PoseStack own = new PoseStack();
                  own.last().pose().set(poseStack.last().pose());
                  own.last().normal().set(poseStack.last().normal());

                  try {
                     renderStation(station, own, cameraPos, scene, level);
                     if (station.isFocused()) {
                        PoseStack hands = new PoseStack();
                        hands.last().pose().set(poseStack.last().pose());
                        hands.last().normal().set(poseStack.last().normal());
                        HandsRenderer.draw(station, hands, cameraPos, scene);
                     }
                  } catch (RuntimeException e) {
                     StationsMod.LOGGER.error("Drawing station {} at {} failed", new Object[]{station.type().id(), station.pos(), e});
                  }
               }
            }

            float handTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
            if (splitOnTop) {
               renderOnTop(stations, poseStack, cameraPos, level, handTick);
            } else {
               HandTray.render(poseStack, SCENE_BUFFERS, cameraPos);
               HandsSession.render(poseStack, SCENE_BUFFERS, cameraPos);
               HandProps.render(poseStack, SCENE_BUFFERS, cameraPos, handTick);
               HandGhost.render(poseStack, SCENE_BUFFERS, cameraPos);
            }

            ClientStation shaded = backdropStation();
            if (shaded != null) {
               Backdrop.submit(shaded, FocusController.get().rig().backdrop().get(), projection, camera, SCENE_BUFFERS);
               SCENE_BUFFERS.submit(collector.order(999), Backdrop.TYPE);
            }

            SCENE_BUFFERS.submit(collector.order(1000), OVERLAY);
            SCENE_BUFFERS.submit(collector.order(1000), ITEM_OVERLAY);
            SCENE_BUFFERS.submit(collector.order(1001), ITEMS);

            for (RenderType type : ITEM_TYPES) {
               SCENE_BUFFERS.submit(collector.order(1001), type);
            }

            CLEAR_BUFFERS.submitAll(collector.order(1002));
            SCENE_BUFFERS.submitAll(collector.order(1003));
            ClearBlocks.submitFading(collector.order(1004), poseStack, cameraPos);
            if (!PENDING_OUTLINES.isEmpty() || !PENDING_SEEN_OUTLINES.isEmpty()) {
               drawOutlines(collector);
            }

            submitCounts(collector);
         }
      }
   }

   private static void renderOnTop(List<ClientStation> stations, PoseStack poseStack, Vec3 cameraPos, ClientLevel level, float handTick) {
      SceneBuffers top = SmoothPass.onTop();
      HandTray.render(snapshot(poseStack), top, cameraPos);
      onTopPass = true;

      try {
         for (ClientStation station : stations) {
            if (isDrawn(station, cameraPos) && hasOnTop(station)) {
               renderStation(station, snapshot(poseStack), cameraPos, top, level);
            }
         }
      } catch (RuntimeException e) {
         StationsMod.LOGGER.error("Drawing what hangs for the hands failed", e);
      } finally {
         onTopPass = false;
      }

      writeCounts(ON_TOP_COUNTS, top);
      ON_TOP_COUNTS.clear();
      SceneBuffers hands = SmoothPass.onTopHands();
      HandsSession.render(snapshot(poseStack), hands, cameraPos);
      HandProps.render(snapshot(poseStack), hands, cameraPos, handTick);
      HandGhost.render(snapshot(poseStack), hands, cameraPos);
   }

   private static boolean isOnTop(NodeInstance node) {
      for (NodeInstance at = node; at != null; at = at.parent()) {
         if (at.isPointedAt() && at.isByHand()) {
            return true;
         }
      }

      return false;
   }

   private static boolean hasOnTop(ClientStation station) {
      for (NodeInstance node : station.scene().shownNodes()) {
         if (isOnTop(node) && !HandsSession.hidesPanel(station, node)) {
            return true;
         }
      }

      return false;
   }

   private static ClientStation backdropStation() {
      FocusController focus = FocusController.get();
      ClientStation station = focus.station();
      return station != null && station.scene() != null && focus.rig().backdrop().isPresent() ? station : null;
   }

   private static void drawOutlines(SubmitNodeCollector collector) {
      if (!Minecraft.getInstance().gameRenderer.mainCamera().isPanoramicMode()) {
         int color = 0xFF000000 | outlineColor;
         SceneBuffers silhouettes = type -> type.outline()
            .<VertexConsumer>map(outline -> new SceneRenderer.OutlineConsumer(OUTLINE_BUFFERS.getBuffer(outline), color))
            .orElse(SceneRenderer.NoVertices.INSTANCE);

         for (Consumer<SceneBuffers> draw : PENDING_OUTLINES) {
            draw.accept(silhouettes);
         }

         for (Consumer<SceneBuffers> draw : PENDING_SEEN_OUTLINES) {
            draw.accept(silhouettes);
         }

         OUTLINE_BUFFERS.submitAll(collector.order(1005));
      }
   }

   private static void submitCounts(SubmitNodeCollector collector) {
      if (!PENDING_COUNTS.isEmpty()) {
         RecordedBuffers counts = new RecordedBuffers();
         writeCounts(PENDING_COUNTS, counts);
         counts.submitAll(collector.order(1006));
      }
   }

   private static void writeCounts(List<SceneRenderer.Count> pending, SceneBuffers counts) {
      for (SceneRenderer.Count count : pending) {
         SceneDraw.text(counts, count.text(), count.x(), count.y(), -12632257, count.shadow(), countMode(count), 15728880);
      }

      for (SceneRenderer.Count count : pending) {
         SceneDraw.text(counts, count.text(), count.x(), count.y(), -1, count.front(), countMode(count), 15728880);
      }
   }

   private static DisplayMode countMode(SceneRenderer.Count count) {
      return count.overLevel() ? DisplayMode.SEE_THROUGH : DisplayMode.NORMAL;
   }

   private static boolean isUsable(NodeDefinition definition, ClientStation station) {
      if (definition.control().isPresent()) {
         return !FocusInput.isLockedControl(station, definition);
      } else if (definition.grabbable().isPresent()) {
         return true;
      } else if (definition.slot().isPresent()) {
         return !station.state().getItem(definition.slot().get().slot()).isEmpty();
      } else {
         return definition.output().isPresent()
            ? !station.state().getOutput(definition.output().get().output()).isEmpty()
            : definition.collider().isPresent() && definition.visual().isPresent();
      }
   }

   private static PoseStack snapshot(PoseStack poseStack) {
      PoseStack copy = new PoseStack();
      copy.last().pose().set(poseStack.last().pose());
      copy.last().normal().set(poseStack.last().normal());
      return copy;
   }

   private static boolean draws(NodeInstance node) {
      NodeDefinition definition = node.definition();
      return node.visual().isPresent()
         || node.shape() != null
         || node.painter() != null
         || definition.tank().isPresent()
         || definition.slot().isPresent()
         || definition.output().isPresent()
         || definition.control().flatMap(control -> control.base()).isPresent()
         || definition.light().isPresent() && node.lightLevel() > 0;
   }

   public static boolean isDrawn(ClientStation station, Vec3 camera) {
      return station.scene() != null && station.isShown() && station.center().distanceToSqr(camera) <= 1600.0;
   }

   private static void renderStation(final ClientStation station, PoseStack poseStack, Vec3 camera, SceneBuffers buffers, ClientLevel level) {
      drawnPos = station.pos();
      drawnHeld = station.heldStack();
      drawnCamera = camera;
      BlockPos pos = station.pos();
      int light = lightAt(level, pos);
      drawnOpen = FocusController.get().station() == station || HandsSession.station() == station;
      float distance = drawnOpen ? 0.0F : (float)Math.sqrt(pos.distToCenterSqr(camera));
      poseStack.pushPose();
      multiply(poseStack, new Matrix4f(station.blockToWorld(new Matrix4d()).translateLocal(-camera.x, -camera.y, -camera.z)));
      multiply(poseStack, station.stationToWorld(new Matrix4f()));
      SceneInstance scene = station.scene();
      ui = scene.definition().ui();
      boolean local = FocusController.get().station() == station && FocusController.get().isInteractive();
      FocusInput input = FocusInput.get();
      FocusInput.Carried carried = local ? input.carried() : null;
      float workPlane = scene.definition().workPlane();
      SceneBuffers shadows = new SceneRenderer.ShadowBuffers(buffers);
      List<float[]> lights = lightsOf(scene);
      drawnLights = lights.isEmpty() ? null : lights;
      List<PlaceSurface> still = new ArrayList<>();
      scene.definition().placing().ifPresent(placing -> {
         for (int i = 0; i < placing.surfaces().size(); i++) {
            if (scene.surfaceMove(i) == null) {
               still.add(placing.surfaces().get(i));
            }
         }
      });
      drawnSurfaces = still;
      TO_STATION.set(poseStack.last().pose()).invert();
      NORMAL_TO_STATION.set(poseStack.last().normal()).invert();

      for (NodeInstance node : scene.shownNodes()) {
         if ((!splitOnTop || isOnTop(node) == onTopPass) && !HandsSession.hidesPanel(station, node)) {
            NodeDefinition definition = node.definition();
            int nodeLight = lit(light, node.matrix().getTranslation(new Vector3f()), lights);
            if (node.placed() != null) {
               if (scene.isPlacingVisible()) {
                  renderPlaced(node, local && ui.hoverOutline() && input.isHandFree(), poseStack, buffers, shadows, nodeLight, level);
               }
            } else {
               definition.control().flatMap(control -> control.base()).ifPresent(base -> {
                  poseStack.pushPose();
                  multiply(poseStack, node.restMatrix());
                  renderVisual(base, node.tint(), poseStack, buffers, nodeLight, level);
                  poseStack.popPose();
               });
               poseStack.pushPose();
               multiply(poseStack, node.matrix());
               boolean pointedAt = local
                  && ui.hoverOutline()
                  && input.isHandFree()
                  && node.isHovered()
                  && !node.isCarried()
                  && !node.isOutlineByCode()
                  && isUsable(definition, station);
               if (pointedAt || local && ui.hoverOutline() && (input.pourTarget() == node || node.isOutlined())) {
                  outlineColor = ui.outlineColor();
                  PoseStack at = snapshot(poseStack);
                  List<Consumer<SceneBuffers>> pending = node.isOutlineSeenOnly() ? PENDING_SEEN_OUTLINES : PENDING_OUTLINES;
                  ItemStack heldNow = drawnHeld;
                  node.visual().ifPresent(visual -> pending.add(target -> renderVisual(visual, -1, at, target, 15728880, level, heldNow)));
                  definition.slot()
                     .ifPresent(
                        slot -> pending.add(
                           target -> renderSlotItem(
                              station.state().getItem(slot.slot()),
                              slot.display(),
                              slot.shownItemSize(),
                              slot.slot().index(),
                              station.age(),
                              at,
                              target,
                              15728880,
                              level
                           )
                        )
                     );
                  definition.output()
                     .ifPresent(
                        output -> pending.add(
                           target -> renderSlotItem(
                              station.state().getOutput(output.output()), output.display(), output.size(), 0, station.age(), at, target, 15728880, level
                           )
                        )
                     );
               }

               boolean overAll = !onTopPass && local && node.isOnTop() && SmoothPass.defer(overEverything(node, level), poseStack, nodeLight);
               if (!overAll) {
                  node.visual().ifPresent(visual -> renderVisual(visual, node.tint(), poseStack, buffers, nodeLight, level));
                  if (node.shape() != null) {
                     renderShape(node, poseStack, buffers, nodeLight);
                  }
               }

               if (node.painter() != null && (onTopPass || !local || !node.painter().smooth() || !SmoothPass.defer(node.painter(), poseStack, nodeLight))) {
                  node.painter().paint(poseStack, buffers, nodeLight);
               }

               if (!overAll) {
                  definition.tank().ifPresent(binding -> renderTank(node, binding, poseStack, buffers, nodeLight, distance));
               }

               definition.slot().ifPresent(slot -> {
                  boolean marked = local && (node.isHovered() || input.isSpreadTarget(new StationAction.Target.Station(slot.slot())));
                  float strength = marked ? (node.isHovered() ? 1.0F : 0.66F) : (local && station.isInUse() ? slot.idleHighlight() : 0.0F);
                  if (strength > 0.0F && slot.highlight()) {
                     if (slot.display() == SlotBinding.ItemDisplay.UPRIGHT) {
                        renderStandingHighlight(poseStack, buffers, slot.size() + 0.2F, strength);
                     } else {
                        renderHighlight(poseStack, buffers, slot.size() + 0.2F, strength);
                     }
                  }

                  ItemStack stack = station.state().getItem(slot.slot());
                  ItemStack spread = local ? input.spreadPreview(new StationAction.Target.Station(slot.slot())) : ItemStack.EMPTY;
                  if (!spread.isEmpty()) {
                     stack = spread;
                  }

                  renderSlotItem(stack, slot.display(), slot.shownItemSize(), slot.slot().index(), station.age(), poseStack, buffers, light, level);
                  renderBar(stack, slot.display(), slot.shownItemSize(), station.age(), poseStack, buffers, level);
                  if (stack.isEmpty() && local && station.isInUse()) {
                     renderGhost(node, slot, station.age(), poseStack, buffers, light, level);
                  }

                  boolean counted = slot.counts() == SlotBinding.Counts.ALWAYS || slot.counts() == SlotBinding.Counts.HOVER && local && node.isHovered();
                  if (slot.display() != SlotBinding.ItemDisplay.HIDDEN && counted) {
                     renderCount(poseStack, buffers, stack, slot.size(), slot.countFacing());
                  }
               });
               definition.output()
                  .ifPresent(
                     output -> {
                        ItemStack stack = station.state().getOutput(output.output());
                        renderSlotItem(
                           stack, output.display(), output.size(), 0, station.age(), poseStack, buffers, local && node.isHovered() ? 15728880 : light, level
                        );
                        renderBar(stack, output.display(), output.size(), station.age(), poseStack, buffers, level);
                        renderCount(poseStack, buffers, stack, output.size(), output.countFacing());
                     }
                  );
               poseStack.popPose();
               if (node.isCarried() && !node.isByHand() && node.visual().isPresent()) {
                  projectShadow(poseStack, workPlane, node.carryPosition().y() - workPlane, () -> {
                     multiply(poseStack, node.matrix());
                     renderVisual(node.visual().get(), -1, poseStack, shadows, light, level);
                  });
               }
            }
         }
      }

      if (onTopPass) {
         drawnLights = null;
         poseStack.popPose();
      } else {
         if (local && scene.inventoryLayout() != null && input.inventoryReveal() > 0.0F) {
            renderInventory(scene, input, poseStack, buffers, light, level);
         }

         if (carried != null && carried.inWorld() && carried.preview() != null) {
            renderPreview(carried, scene, scene.definition().placing().orElseThrow(), poseStack, buffers, shadows, light, level);
         } else if (carried != null && carried.inWorld() && !station.isCarriedHidden() && !BodyAnimator.get().holdsCarried(station)) {
            renderCarried(carried.stack(), carried.stationPos(), carried.lean(), carried.size(), poseStack, buffers, shadows, workPlane, light, level);
            poseStack.pushPose();
            Vector3fc at = carried.stationPos();
            poseStack.translate(at.x(), at.y() + 0.4F, at.z());
            int left = input.spreadLeft();
            int count = left >= 0 ? left : carried.stack().getCount();
            if (left >= 0 || count > 1) {
               SlotBinding.CountFacing facing = scene.definition().ui().carryCountFacing();
               renderCount(
                  poseStack,
                  buffers,
                  String.valueOf(count),
                  carried.size() * 1.1F,
                  facing != SlotBinding.CountFacing.UP,
                  -1.0F,
                  facing == SlotBinding.CountFacing.CAMERA
               );
            }

            poseStack.popPose();
         }

         for (ClientStation.RemoteHolding holding : station.remoteHoldings()) {
            if (!holding.item().isEmpty() && !holding.inHand()) {
               renderCarried(holding.item(), holding.position(), holding.rotation(), 4.5F, poseStack, buffers, shadows, workPlane, light, level);
            }
         }

         drawnLights = null;
         renderLightPools(scene, poseStack, buffers, workPlane);
         if (local) {
            renderPourHints(scene, input, poseStack, buffers);
         }

         if ((!station.particles().isEmpty() || !station.pourStreams().isEmpty()) && debugCamera != null) {
            Matrix4f toStation = new Matrix4f(station.blockToWorld(new Matrix4d()).setTranslation(0.0, 0.0, 0.0))
               .mul(station.stationToWorld(new Matrix4f()))
               .invert();
            Vector3f right = toStation.transformDirection(new Vector3f(debugCamera.leftVector()).negate()).normalize();
            Vector3f up = toStation.transformDirection(new Vector3f(debugCamera.upVector())).normalize();
            final Vector3f view = toStation.transformDirection(new Vector3f(debugCamera.forwardVector())).normalize();
            if (scene.definition().pouring().stream()) {
               final float width = scene.definition().pouring().streamWidth();
               boolean deferred = local && station.pourStreams().anyOverAll() && SmoothPass.defer(new NodePainter() {
                  @Override
                  public void paint(PoseStack pose, SceneBuffers target, int packedLight) {
                     station.pourStreams().render(pose, target, view, packedLight, width, true);
                  }

                  @Override
                  public boolean smooth() {
                     return true;
                  }
               }, poseStack, light);
               station.pourStreams().render(poseStack, buffers, view, light, width, false);
               if (!deferred) {
                  station.pourStreams().render(poseStack, buffers, view, light, width, true);
               }
            }

            station.particles().render(poseStack, buffers, right, up, view, light);
         }

         if (DebugView.isOn()) {
            DebugView.render(station, poseStack, buffers, debugCamera, debugPose, camera);
         }

         poseStack.popPose();
      }
   }

   private static void renderPlaced(
      NodeInstance node, boolean outline, PoseStack poseStack, SceneBuffers buffers, SceneBuffers shadows, int light, ClientLevel level
   ) {
      PlacedItem item = node.placed();
      ItemStack stack = item.stack();
      PlacedShape shape = item.shape();
      ItemPose pose = item.pose();
      int seed = item.slot().index();
      poseStack.pushPose();
      multiply(poseStack, node.matrix());
      if (outline && node.isHovered()) {
         outlineColor = ui.outlineColor();
         PoseStack at = snapshot(poseStack);
         PENDING_OUTLINES.add(target -> shape.draw(stack, at, target, 15728880, level, seed));
      }

      shape.draw(stack, poseStack, buffers, light, level, seed);
      poseStack.popPose();
      if (ui.showBars() && stack.isBarVisible()) {
         float drawn = item.options().itemSize() * (pose != null ? pose.scale() : 1.0F);
         Vector3f reach = shape.extents((Quaternionfc)(pose != null ? pose.rotation() : new Quaternionf()), drawn);
         Vector3f middle = node.matrix().getTranslation(new Vector3f());
         poseStack.pushPose();
         poseStack.translate(middle.x, middle.y, middle.z);
         ItemBars.paint(stack, poseStack, drawn / 16.0F, reach.length() + 0.25F, buffers);
         poseStack.popPose();
      }

      SlotBinding.Counts counts = item.options().counts();
      if (pose != null && stack.getCount() > 1 && (counts == SlotBinding.Counts.ALWAYS || counts == SlotBinding.Counts.HOVER && node.isHovered())) {
         Vector3f at = node.matrix().getTranslation(new Vector3f());
         poseStack.pushPose();
         poseStack.translate(at.x(), at.y() - pose.lift(), at.z());
         float edge = shape.extents(pose.rotation(), item.options().itemSize() * pose.scale()).x + 0.3F;
         renderCount(poseStack, buffers, String.valueOf(stack.getCount()), Math.max(1.5F, pose.scale() * item.options().itemSize()), true, edge);
         poseStack.popPose();
      }

      if (item.options().shadows() && shape.castsShadow() && pose != null && pose.on() < 0) {
         projectShadow(poseStack, pose.y(), 0.0F, () -> {
            multiply(poseStack, node.matrix());
            shape.draw(stack, poseStack, shadows, light, level, seed);
         });
      }
   }

   private static void renderPreview(
      FocusInput.Carried carried,
      SceneInstance scene,
      PlacingOptions options,
      PoseStack poseStack,
      SceneBuffers buffers,
      SceneBuffers shadows,
      int light,
      ClientLevel level
   ) {
      ItemPose pose = carried.preview();
      ItemStack stack = carried.stack();
      PlacedShape shape = PlacedShape.of(stack, level, options.blockModels(), options.framePose());
      Vector3fc at = carried.stationPos();
      Matrix4f move = scene.surfaceMoveOf(options, pose);
      if (move != null) {
         poseStack.pushPose();
         multiply(poseStack, move);
         at = new Matrix4f(move).invert().transformPosition(new Vector3f(at));
      }

      Matrix4f matrix = new Matrix4f()
         .translation(at.x(), at.y(), at.z())
         .rotate(new Quaternionf(pose.rotation()))
         .scale(shape.modelScale(pose.scale() * options.itemSize()));
      SceneBuffers ghost = type -> {
         RenderType clear = ghostType(type);
         if (clear == null) {
            return buffers.getBuffer(type);
         }

         if (clear != type) {
            KeptTypes.keep(buffers, type);
         }

         return new TintedConsumer(buffers.getBuffer(clear), options.previewColor());
      };
      poseStack.pushPose();
      multiply(poseStack, matrix);
      shape.draw(stack, poseStack, ghost, light, level, 0);
      poseStack.popPose();
      ItemPose landing = carried.landing();
      if (options.shadows() && shape.castsShadow() && landing != null) {
         float half = shape.extents(landing.rotation(), landing.scale() * options.itemSize()).y;
         float hover = options.physics().map(PlacingPhysics::hover).orElse(0.0F);
         float gap = Math.max(0.0F, landing.lift() - half);
         float strength = hover <= 0.0F ? 1.0F : 1.0F - 0.45F * Math.min(1.0F, gap / hover);
         Matrix4f landed = new Matrix4f()
            .translation(landing.x(), landing.y() + half, landing.z())
            .rotate(new Quaternionf(landing.rotation()))
            .scale(shape.modelScale(landing.scale() * options.itemSize()));
         projectShadow(poseStack, landing.y(), 0.0F, strength, () -> {
            multiply(poseStack, landed);
            shape.draw(stack, poseStack, shadows, light, level, 0);
         });
      } else if (options.shadows() && shape.castsShadow() && pose.on() < 0) {
         projectShadow(poseStack, pose.y(), 0.0F, () -> {
            multiply(poseStack, matrix);
            shape.draw(stack, poseStack, shadows, light, level, 0);
         });
      }

      if (move != null) {
         poseStack.popPose();
      }
   }

   private static BlockPos standsIn(PoseStack poseStack, Vector3fc anchor) {
      ClientLevel level = Minecraft.getInstance().level;
      if (drawnCamera != null && level != null) {
         Vector3f point = new Matrix4f(TO_WORLD)
            .mul(poseStack.last().pose())
            .transformPosition(new Vector3f(anchor.x() / 16.0F, anchor.y() / 16.0F + 0.01F, anchor.z() / 16.0F));
         double x = drawnCamera.x + point.x;
         double y = drawnCamera.y + point.y;
         double z = drawnCamera.z + point.z;
         BlockPos chosen = null;
         BlockPos firstSolid = null;

         for (int bx = Mth.floor(x - 0.005); bx <= Mth.floor(x + 0.005); bx++) {
            for (int by = Mth.floor(y - 0.005); by <= Mth.floor(y + 0.005); by++) {
               for (int bz = Mth.floor(z - 0.005); bz <= Mth.floor(z + 0.005); bz++) {
                  BlockPos pos = new BlockPos(bx, by, bz);
                  if (level.getBlockState(pos).isSolidRender()) {
                     if (firstSolid == null || pos.equals(drawnPos)) {
                        firstSolid = pos;
                     }
                  } else if (chosen == null || pos.equals(drawnPos)) {
                     chosen = pos;
                  }
               }
            }
         }

         return chosen != null ? chosen : firstSolid;
      } else {
         return drawnPos;
      }
   }

   private static RenderType ghostType(RenderType type) {
      if (type == StationsRenderTypes.cutoutBlockSheet()
         || type == StationsRenderTypes.translucentCullBlockSheet()
         || type == StationsRenderTypes.solidBlockSheet()) {
         return StationsRenderTypes.translucentCullBlockSheet();
      } else if (type == Sheets.cutoutBlockItemSheet() || type == Sheets.translucentBlockItemSheet()) {
         return Sheets.translucentBlockItemSheet();
      } else {
         return type != Sheets.cutoutItemSheet() && type != Sheets.translucentItemSheet() ? null : Sheets.translucentItemSheet();
      }
   }

   private static void renderVisual(Visual visual, int tint, PoseStack poseStack, SceneBuffers buffers, int light, ClientLevel level) {
      renderVisual(visual, tint, poseStack, buffers, light, level, drawnHeld);
   }

   @SuppressWarnings("unused")
   private static void renderVisual(Visual visual, int tint, PoseStack poseStack, SceneBuffers buffers, int light, ClientLevel level, ItemStack held) {
      Minecraft minecraft = Minecraft.getInstance();
      int packedLight = visual.emissive() ? 15728880 : light;
      Vector3fc anchor = visual.anchor();
      if (tint >>> 24 != 0) {
         poseStack.pushPose();
         if (visual.held() && held.isEmpty()) {
            poseStack.popPose();
         } else if (visual.item().isPresent() || visual.held()) {
            poseStack.translate(8.0F - anchor.x(), 8.0F - anchor.y(), 8.0F - anchor.z());
            poseStack.scale(16.0F, 16.0F, 16.0F);
            SceneBuffers drawn = tint == -1 ? solidItems(buffers) : StationsClient.tinted(tint >>> 24 == 255 ? solidItems(buffers) : buffers, tint);
            ItemStack stack = visual.held() ? held : new ItemStack((ItemLike)visual.item().get());
            SceneDraw.item(stack, visual.itemDisplay(), packedLight, OverlayTexture.NO_OVERLAY, poseStack, drawn, level, 0);
            poseStack.popPose();
         } else if (visual.mesh().isPresent()) {
            renderMesh(visual, tint, poseStack, buffers, packedLight);
            poseStack.popPose();
         } else {
            BlockState state = visual.block().orElse(null);
            boolean translucent = visual.translucent() || tint >>> 24 < 255;
            BlockStateModel model;
            if (state != null) {
               model = SceneDraw.blockModel(state);
               translucent |= SceneDraw.isTranslucent(model);
            } else {
               Identifier id = visual.model().orElseThrow();
               model = ClientPlatform.INSTANCE.getModel(id);
               if (model == SceneDraw.missingModel() && WARNED_MODELS.add(id)) {
                  StationsMod.LOGGER.warn("Scene model {} is not loaded: put it under models/stations/ or register it with StationsClient.registerModel", id);
               }

               if (visual.texture().isPresent()) {
                  model = Retextured.of(model, visual.texture().get());
               }
            }

            poseStack.translate(-anchor.x(), -anchor.y(), -anchor.z());
            poseStack.scale(16.0F, 16.0F, 16.0F);
            if (visual.litAsBlock() && !translucent && drawnPos != null && level != null) {
               VertexConsumer lit = buffers.getBuffer(RenderTypes.cutoutMovingBlock());
               if (drawnLights != null) {
                  lit = new SceneLitConsumer(lit, TO_STATION, NORMAL_TO_STATION, drawnLights, drawnSurfaces);
               }

               BlockLit.draw(
                  model,
                  state != null ? state : level.getBlockState(drawnPos),
                  standsIn(poseStack, anchor),
                  poseStack,
                  tint != -1 ? new TintedConsumer(lit, tint) : lit,
                  TO_WORLD,
                  drawnCamera
               );
               poseStack.popPose();
            } else {
               boolean seeThrough = translucent;
               Function<Identifier, VertexConsumer> sheets = atlas -> {
                  VertexConsumer consumer = buffers.getBuffer(SceneDraw.sheet(atlas, seeThrough));
                  if (tint != -1) {
                     consumer = new TintedConsumer(consumer, tint);
                  }

                  if (visual.glass() > 0.0F) {
                     consumer = new GlassConsumer(consumer, visual.glass());
                  }

                  return consumer;
               };
               SceneDraw.model(poseStack.last(), sheets, model, packedLight, OverlayTexture.NO_OVERLAY);
               if (visual.doubleSided()) {
                  SceneDraw.model(poseStack.last(), sheets.andThen(BackFaceConsumer::new), model, packedLight, OverlayTexture.NO_OVERLAY);
               }

               poseStack.popPose();
            }
         }
      }
   }

   private static void renderTank(NodeInstance node, TankBinding binding, PoseStack poseStack, SceneBuffers buffers, int light, float distance) {
      Vector3fc slosh = node.liquid().slosh();
      Matrix4f toNode = node.matrix().invert(new Matrix4f());
      Vector3f up = toNode.transformDirection(new Vector3f(slosh.x(), 1.0F, slosh.z()).normalize()).normalize();
      Vector3f sun = toNode.transformDirection(new Vector3f(LIGHT_DIRECTION)).normalize();
      LiquidRenderer.render(binding, node.liquid(), up, sun, poseStack, buffers, light, distance);
      if (node.floating() != null) {
         node.floating().render(binding.inner(), node.liquid(), poseStack, buffers, light, distance);
      }
   }

   private static NodePainter overEverything(final NodeInstance node, final ClientLevel level) {
      return new NodePainter() {
         @Override
         public void paint(PoseStack poseStack, SceneBuffers buffers, int light) {
            node.visual().ifPresent(visual -> SceneRenderer.renderVisual(visual, node.tint(), poseStack, buffers, light, level));
            if (node.shape() != null) {
               SceneRenderer.renderShape(node, poseStack, buffers, light);
            }

            node.definition().tank().ifPresent(binding -> SceneRenderer.renderTank(node, binding, poseStack, buffers, light, 0.0F));
         }

         @Override
         public boolean smooth() {
            return true;
         }
      };
   }

   private static void renderShape(NodeInstance node, PoseStack poseStack, SceneBuffers buffers, int light) {
      TextureAtlasSprite sprite = SceneDraw.sprite(node.shapeTexture());
      VertexConsumer consumer = buffers.getBuffer(SceneDraw.sheet(sprite, node.tint() >>> 24 < 255));
      if (node.tint() != -1) {
         consumer = new TintedConsumer(consumer, node.tint());
      }

      node.shape().mesh().draw(poseStack.last(), consumer, sprite, node.shapeGlows() ? 15728880 : light);
   }

   private static void renderMesh(Visual visual, int tint, PoseStack poseStack, SceneBuffers buffers, int light) {
      Identifier id = visual.mesh().orElseThrow();
      Mesh mesh = MeshLibrary.INSTANCE.mesh(id);
      if (mesh == null) {
         if (WARNED_MODELS.add(id)) {
            StationsMod.LOGGER
               .warn("Scene mesh {} is not loaded: put it at assets/{}/stations/meshes/{}.obj", new Object[]{id, id.getNamespace(), id.getPath()});
         }
      } else {
         Vector3fc anchor = visual.anchor();
         poseStack.translate(-anchor.x(), -anchor.y(), -anchor.z());
         boolean translucent = visual.translucent() || tint >>> 24 < 255;
         TextureAtlasSprite sprite = SceneDraw.sprite(visual.texture().orElseThrow());
         VertexConsumer consumer = buffers.getBuffer(SceneDraw.sheet(sprite, translucent));
         if (tint != -1) {
            consumer = new TintedConsumer(consumer, tint);
         }

         if (visual.glass() > 0.0F) {
            consumer = new GlassConsumer(consumer, visual.glass());
         }

         mesh.draw(poseStack.last(), consumer, sprite, light);
         if (visual.doubleSided()) {
            mesh.draw(poseStack.last(), new BackFaceConsumer(consumer), sprite, light);
         }
      }
   }

   private static void renderPourHints(SceneInstance scene, FocusInput input, PoseStack poseStack, SceneBuffers buffers) {
      PourOptions options = scene.definition().pouring();
      List<NodeInstance> candidates = input.pourCandidates();
      if (options.hints() && !candidates.isEmpty()) {
         float breath = 0.75F + 0.25F * (float)Math.sin(Util.getMillis() / 1000.0 * 3.0);
         int alpha = options.hintColor() >>> 24;

         for (NodeInstance node : candidates) {
            TankBinding tank = node.definition().tank().get();
            float scale = node.matrix().getScale(new Vector3f()).x;
            float size = Math.min(tank.inner().to().x() - tank.inner().from().x(), tank.inner().to().z() - tank.inner().from().z()) * scale;
            Vector3f mouth = node.matrix().transformPosition(tank.mouth());
            float strength = node == input.pourTarget() ? 1.6F : breath;
            poseStack.pushPose();
            poseStack.translate(mouth.x, mouth.y, mouth.z);
            renderSquare(poseStack, buffers, size, Math.min(255, Math.round(alpha * strength)) << 24 | options.hintColor() & 16777215);
            poseStack.popPose();
         }
      }
   }

   private static void renderInventory(SceneInstance scene, FocusInput input, PoseStack poseStack, SceneBuffers buffers, int light, ClientLevel level) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.player != null) {
         InventoryLayout layout = scene.inventoryLayout();
         layout.surface()
            .ifPresent(
               surface -> {
                  poseStack.pushPose();
                  multiply(poseStack, layout.matrix());
                  float width = layout.boardWidth();
                  float depth = layout.boardDepth();
                  poseStack.translate(-width / 2.0F, -1.0F, -depth / 2.0F);
                  poseStack.scale(width, 1.0F, depth);
                  SceneDraw.model(
                     poseStack.last(),
                     buffers.getBuffer(StationsRenderTypes.cutoutBlockSheet()),
                     SceneDraw.blockModel(surface),
                     light,
                     OverlayTexture.NO_OVERLAY
                  );
                  poseStack.popPose();
               }
            );
         float well = layout.spacing() * 0.86F;
         float reveal = input.inventoryReveal();

         for (int slot = 0; slot < 36; slot++) {
            int row = slot < 9 ? 0 : 4 - slot / 9;
            float grow = Clamp.clamp(reveal * 1.6F - row * 0.2F, 0.0F, 1.0F);
            if (!(grow <= 0.0F)) {
               grow = 1.0F - (1.0F - grow) * (1.0F - grow);
               poseStack.pushPose();
               multiply(poseStack, scene.inventorySlot(slot));
               if (grow < 1.0F) {
                  poseStack.scale(grow, grow, grow);
               }

               if (layout.slotColor() >>> 24 > 0) {
                  renderSquare(poseStack, buffers, well, layout.slotColor());
               }

               if (slot == input.hoveredInventorySlot() || input.isSpreadTarget(new StationAction.Target.Inventory(slot))) {
                  renderHighlight(poseStack, buffers, well, slot == input.hoveredInventorySlot() ? 1.0F : 0.66F);
               }

               ItemStack stack = minecraft.player.getInventory().getItem(slot);
               renderSlotItem(stack, SlotBinding.ItemDisplay.FLAT, layout.size(), slot, 0.0F, poseStack, buffers, light, level);
               renderBar(stack, SlotBinding.ItemDisplay.FLAT, layout.size(), 0.0F, poseStack, buffers, level);
               renderCount(poseStack, buffers, stack, layout.spacing());
               poseStack.popPose();
            }
         }
      }
   }

   private static void renderCount(PoseStack poseStack, SceneBuffers buffers, ItemStack stack, float slotSize) {
      renderCount(poseStack, buffers, stack, slotSize, false);
   }

   private static void renderCount(PoseStack poseStack, SceneBuffers buffers, ItemStack stack, float slotSize, boolean standing) {
      if (!stack.isEmpty() && stack.getCount() > 1) {
         renderCount(poseStack, buffers, String.valueOf(stack.getCount()), slotSize, standing);
      }
   }

   private static void renderCount(PoseStack poseStack, SceneBuffers buffers, ItemStack stack, float slotSize, SlotBinding.CountFacing facing) {
      if (!stack.isEmpty() && stack.getCount() > 1) {
         renderCount(
            poseStack,
            buffers,
            String.valueOf(stack.getCount()),
            slotSize,
            facing != SlotBinding.CountFacing.UP,
            -1.0F,
            facing == SlotBinding.CountFacing.CAMERA
         );
      }
   }

   private static void renderCount(PoseStack poseStack, SceneBuffers buffers, String text, float slotSize) {
      renderCount(poseStack, buffers, text, slotSize, false);
   }

   private static void renderCount(PoseStack poseStack, SceneBuffers buffers, String text, float slotSize, boolean standing) {
      renderCount(poseStack, buffers, text, slotSize, standing, -1.0F);
   }

   private static void renderCount(PoseStack poseStack, SceneBuffers buffers, String text, float slotSize, boolean standing, float outside) {
      renderCount(poseStack, buffers, text, slotSize, standing, outside, false);
   }

   private static void renderCount(PoseStack poseStack, SceneBuffers buffers, String text, float slotSize, boolean standing, float outside, boolean camera) {
      if (ui.showCounts()) {
         Font font = Minecraft.getInstance().font;
         float scale = slotSize * 0.42F / 9.0F;
         poseStack.pushPose();
         Matrix4f flat;
         if (standing) {
            float end = outside < 0.0F ? slotSize / 2.0F : outside + font.width(text) * scale;
            poseStack.translate(-end, 0.12F, -0.35F);
            flat = new Matrix4f(-scale, 0.0F, 0.0F, 0.0F, 0.0F, -scale, 0.0F, 0.0F, 0.0F, 0.0F, -scale, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F);
         } else {
            poseStack.translate(-slotSize / 2.0F, 0.12F, -slotSize / 2.0F);
            flat = new Matrix4f(-scale, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -scale, 0.0F, 0.0F, scale, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F);
         }

         Matrix4f matrix = new Matrix4f(poseStack.last().pose()).mul(flat);
         Matrix4f pose = poseStack.last().pose();
         float unit = new Vector3f(pose.m00(), pose.m01(), pose.m02()).length();
         if (camera) {
            Vector3f at = pose.getTranslation(new Vector3f());
            float distance = at.length();
            if (distance > 1.0E-4F) {
               at.mul(Math.max(0.0F, distance - slotSize * 0.75F * unit) / distance);
            }

            matrix = new Matrix4f()
               .translation(at)
               .rotate(Minecraft.getInstance().gameRenderer.mainCamera().rotation())
               .scale(scale * unit, -scale * unit, scale * unit);
         }

         float x = -font.width(text) + 0.5F;
         float y = -9 + 1.5F;
         Matrix4f shadow = new Matrix4f(matrix).translate(1.0F, 1.0F, 0.0F);
         Matrix4f front = new Matrix4f(matrix).translate(0.0F, 0.0F, 0.4F);
         poseStack.popPose();
         if (!ui.countsOnTop() && !camera) {
            SceneDraw.text(buffers, text, x, y, -12632257, shadow, DisplayMode.NORMAL, 15728880);
            SceneDraw.text(buffers, text, x, y, -1, front, DisplayMode.NORMAL, 15728880);
         } else {
            if (!drawnOpen && !onTopPass) {
               Matrix4f towards = towardsEye(new Matrix4f(front).getTranslation(new Vector3f()), slotSize * unit);
               PENDING_COUNTS.add(new SceneRenderer.Count(text, x, y, new Matrix4f(towards).mul(shadow), new Matrix4f(towards).mul(front), false));
            } else {
               (onTopPass ? ON_TOP_COUNTS : PENDING_COUNTS).add(new SceneRenderer.Count(text, x, y, shadow, front, true));
            }
         }
      }
   }

   private static Matrix4f towardsEye(Vector3f at, float by) {
      float distance = at.length();
      if (distance < 1.0E-4F) {
         return new Matrix4f();
      }

      float to = Math.max(distance - by, Math.min(distance, 0.1F));
      return new Matrix4f().scaling(to / distance);
   }

   private static void renderSlotItem(
      ItemStack stack,
      SlotBinding.ItemDisplay display,
      float size,
      int index,
      float age,
      PoseStack poseStack,
      SceneBuffers buffers,
      int light,
      ClientLevel level
   ) {
      renderSlotItem(stack, display, size, index, age, poseStack, buffers, light, level, true);
   }

   @SuppressWarnings("unused")
   private static void renderSlotItem(
      ItemStack stack,
      SlotBinding.ItemDisplay display,
      float size,
      int index,
      float age,
      PoseStack poseStack,
      SceneBuffers buffers,
      int light,
      ClientLevel level,
      boolean solid
   ) {
      if (!stack.isEmpty()) {
         Minecraft minecraft = Minecraft.getInstance();
         boolean block = isBlockLike(stack, level);
         float jitter = (index * 7919 % 25 - 12) * 0.7F;
         poseStack.pushPose();
         switch (display) {
            case FLAT:
               if (block) {
                  poseStack.translate(0.0F, size * 0.25F, 0.0F);
                  poseStack.mulPose(Axis.YP.rotationDegrees(180.0F + jitter));
               } else {
                  poseStack.translate(0.0F, 0.07F, 0.0F);
                  poseStack.mulPose(Axis.YP.rotationDegrees(180.0F + jitter));
                  poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
               }
               break;
            case UPRIGHT:
               poseStack.translate(0.0F, block ? size * 0.25F : size * 0.5F, 0.0F);
               poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
               break;
            case FLOATING:
               poseStack.translate(0.0F, size * 0.55F + (float)Math.sin(age * 2.2F) * 0.35F, 0.0F);
               poseStack.mulPose(Axis.YP.rotationDegrees(age * 40.0F));
               break;
            case HIDDEN:
               poseStack.popPose();
               return;
         }

         poseStack.scale(size, size, size);
         SceneDraw.item(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, poseStack, solid ? solidItems(buffers) : buffers, level, index);
         poseStack.popPose();
      }
   }

   private static void renderBar(
      ItemStack stack, SlotBinding.ItemDisplay display, float size, float age, PoseStack poseStack, SceneBuffers buffers, ClientLevel level
   ) {
      if (ui.showBars() && display != SlotBinding.ItemDisplay.HIDDEN && !stack.isEmpty() && stack.isBarVisible()) {
         boolean block = isBlockLike(stack, level);

         float middle = switch (display) {
            case FLAT -> block ? size * 0.25F : 0.07F;
            case UPRIGHT -> block ? size * 0.25F : size * 0.5F;
            case FLOATING -> size * 0.55F + (float)Math.sin(age * 2.2F) * 0.35F;
            case HIDDEN -> 0.0F;
         };
         poseStack.pushPose();
         poseStack.translate(0.0F, middle, 0.0F);
         float drawn = block ? size * 0.5F : size;
         ItemBars.paint(stack, poseStack, drawn / 16.0F, size * 0.5F + 0.25F, buffers);
         poseStack.popPose();
      }
   }

   private static void renderGhost(NodeInstance node, SlotBinding slot, float age, PoseStack poseStack, SceneBuffers buffers, int light, ClientLevel level) {
      if (!(slot.ghostAlpha() <= 0.0F)) {
         ItemStack ghost = SlotGhosts.shown(node, slot, age);
         if (!ghost.isEmpty()) {
            SlotBinding.ItemDisplay display = slot.display() == SlotBinding.ItemDisplay.UPRIGHT
               ? SlotBinding.ItemDisplay.UPRIGHT
               : SlotBinding.ItemDisplay.FLAT;
            int argb = Math.round(255.0F * slot.ghostAlpha()) << 24 | 16777215;
            renderSlotItem(
               ghost, display, slot.shownItemSize(), slot.slot().index(), age, poseStack, StationsClient.tinted(solidItems(buffers), argb), light, level, false
            );
         }
      }
   }

   private static void renderCarried(
      ItemStack stack,
      Vector3fc at,
      Vector3fc lean,
      float size,
      PoseStack poseStack,
      SceneBuffers buffers,
      SceneBuffers shadows,
      float workPlane,
      int light,
      ClientLevel level
   ) {
      boolean block = isBlockLike(stack, level);
      Runnable place = () -> {
         poseStack.translate(at.x(), at.y(), at.z());
         poseStack.mulPose(Axis.XP.rotationDegrees(lean.x()));
         poseStack.mulPose(Axis.ZP.rotationDegrees(lean.z()));
         poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
         if (!block) {
            poseStack.mulPose(Axis.XP.rotationDegrees(-62.0F));
         }

         float scale = size * 1.08F;
         poseStack.scale(scale, scale, scale);
      };
      poseStack.pushPose();
      place.run();
      SceneDraw.item(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, poseStack, solidItems(buffers), level, 0);
      poseStack.popPose();
      ItemStack plain = new ItemStack(stack.getItem());
      projectShadow(poseStack, workPlane, at.y() - workPlane, () -> {
         place.run();
         SceneDraw.item(plain, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, poseStack, shadows, level, 0);
      });
   }

   private static void projectShadow(PoseStack poseStack, float planeY, float height, Runnable draw) {
      projectShadow(poseStack, planeY, height, 1.0F, draw);
   }

   private static void projectShadow(PoseStack poseStack, float planeY, float height, float strength, Runnable draw) {
      if (ui.shadows()) {
         float alpha = Math.max(0.0F, strength * ui.shadowOpacity() * (1.0F - Math.max(height, 0.0F) * 0.05F));
         if (!(alpha < 0.02F)) {
            SceneRenderer.ShadowBuffers.alpha = alpha;
            poseStack.last().normal().transform(SceneRenderer.ShadowBuffers.light.set(LIGHT_DIRECTION)).normalize();
            poseStack.pushPose();
            Matrix4f flatten = new Matrix4f().translate(0.0F, planeY + 0.06F, 0.0F);
            Matrix4f shear = new Matrix4f().m10(-0.22F).m11(4.0E-4F).m12(0.3F);
            flatten.mul(shear).translate(0.0F, -planeY, 0.0F);
            poseStack.last().pose().mul(flatten);
            draw.run();
            poseStack.popPose();
         }
      }
   }

   private static void renderHighlight(PoseStack poseStack, SceneBuffers buffers, float size, float strength) {
      int color = ui.highlightColor();
      int alpha = Math.round((color >>> 24) * strength);
      renderSquare(poseStack, buffers, size, alpha << 24 | color & 16777215);
   }

   private static void renderStandingHighlight(PoseStack poseStack, SceneBuffers buffers, float size, float strength) {
      int color = ui.highlightColor();
      int argb = Math.round((color >>> 24) * strength) << 24 | color & 16777215;
      TextureAtlasSprite sprite = SceneDraw.blockSprite(HIGHLIGHT_SPRITE);
      VertexConsumer consumer = buffers.getBuffer(OVERLAY);
      Pose pose = poseStack.last();
      float h = size / 2.0F;
      float z = size * 0.08F;
      standingVertex(consumer, pose, -h, 0.0F, z, sprite.getU0(), sprite.getV1(), argb);
      standingVertex(consumer, pose, -h, size, z, sprite.getU0(), sprite.getV0(), argb);
      standingVertex(consumer, pose, h, size, z, sprite.getU1(), sprite.getV0(), argb);
      standingVertex(consumer, pose, h, 0.0F, z, sprite.getU1(), sprite.getV1(), argb);
      standingVertex(consumer, pose, h, 0.0F, z, sprite.getU1(), sprite.getV1(), argb);
      standingVertex(consumer, pose, h, size, z, sprite.getU1(), sprite.getV0(), argb);
      standingVertex(consumer, pose, -h, size, z, sprite.getU0(), sprite.getV0(), argb);
      standingVertex(consumer, pose, -h, 0.0F, z, sprite.getU0(), sprite.getV1(), argb);
   }

   private static void standingVertex(VertexConsumer consumer, Pose pose, float x, float y, float z, float u, float v, int argb) {
      Vector3f point = pose.pose().transformPosition(new Vector3f(x, y, z));
      Vector3f normal = pose.normal().transform(new Vector3f(0.0F, 0.0F, -1.0F));
      consumer.addVertex(point.x, point.y, point.z, argb, u, v, OverlayTexture.NO_OVERLAY, 15728880, normal.x, normal.y, normal.z);
   }

   private static void renderSquare(PoseStack poseStack, SceneBuffers buffers, float size, int argb) {
      TextureAtlasSprite sprite = SceneDraw.blockSprite(HIGHLIGHT_SPRITE);
      VertexConsumer consumer = buffers.getBuffer(OVERLAY);
      Pose pose = poseStack.last();
      float h = size / 2.0F;
      float y = 0.04F;
      vertex(consumer, pose, -h, y, -h, sprite.getU0(), sprite.getV0(), argb);
      vertex(consumer, pose, -h, y, h, sprite.getU0(), sprite.getV1(), argb);
      vertex(consumer, pose, h, y, h, sprite.getU1(), sprite.getV1(), argb);
      vertex(consumer, pose, h, y, -h, sprite.getU1(), sprite.getV0(), argb);
   }

   private static void vertex(VertexConsumer consumer, Pose pose, float x, float y, float z, float u, float v, int argb) {
      Vector3f point = pose.pose().transformPosition(new Vector3f(x, y, z));
      Vector3f normal = pose.normal().transform(new Vector3f(0.0F, 1.0F, 0.0F));
      consumer.addVertex(point.x, point.y, point.z, argb, u, v, OverlayTexture.NO_OVERLAY, 15728880, normal.x, normal.y, normal.z);
   }

   public static SceneBuffers solidItems(SceneBuffers buffers) {
      return buffers;
   }

   private static boolean isBlockLike(ItemStack stack, ClientLevel level) {
      return SceneDraw.isGui3d(stack, ItemDisplayContext.FIXED, level, 0);
   }

   private static void renderLightPools(SceneInstance scene, PoseStack poseStack, SceneBuffers buffers, float workPlane) {
      for (NodeInstance node : scene.lightNodes()) {
         if (node.lightLevel() > 0 && node.isVisible() && !node.definition().light().isEmpty()) {
            LightDefinition light = node.definition().light().get();
            if (light.color() >>> 24 != 0) {
               Vector3f at = node.matrix().transformPosition(new Vector3f(light.offset()));
               PlacingOptions placing = scene.definition().placing().orElse(null);
               if (placing == null) {
                  renderPool(node, light, at, workPlane, null, poseStack, buffers);
               } else {
                  for (int i = 0; i < placing.surfaces().size(); i++) {
                     PlaceSurface surface = placing.surfaces().get(i);
                     Matrix4f move = scene.surfaceMove(i);
                     Vector3f local = move == null ? at : new Matrix4f(move).invert().transformPosition(new Vector3f(at));
                     if (!(local.y < surface.height()) && !(local.y > surface.height() + surface.clearance())) {
                        if (move != null) {
                           poseStack.pushPose();
                           multiply(poseStack, move);
                        }

                        renderPool(node, light, local, surface.height(), surface, poseStack, buffers);
                        surface.wall().ifPresent(wall -> renderWallPool(node, light, local, wall, surface, poseStack, buffers));
                        if (move != null) {
                           poseStack.popPose();
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void renderWallPool(
      NodeInstance node, LightDefinition light, Vector3f at, float wall, PlaceSurface surface, PoseStack poseStack, SceneBuffers buffers
   ) {
      float distance = Math.max(0.0F, wall - at.z) / light.radius();
      if (!(distance >= 1.0F)) {
         float strength = node.lightLevel() / 15.0F * flicker(node, light) / (1.0F + 6.0F * distance * distance) * (1.0F - distance);
         float size = light.radius() * (0.45F + 0.75F * distance);
         float alpha = (light.color() >>> 24) / 255.0F * strength;
         if (!(alpha <= 0.01F)) {
            int rgb = light.color();
            int color = 0xFF000000
               | Math.round((rgb >> 16 & 0xFF) * alpha) << 16
               | Math.round((rgb >> 8 & 0xFF) * alpha) << 8
               | Math.round((rgb & 0xFF) * alpha);
            float x0 = Math.max(at.x - size, surface.from().x());
            float x1 = Math.min(at.x + size, surface.to().x());
            float y0 = Math.max(at.y - size, surface.height());
            float y1 = Math.min(at.y + size, surface.height() + surface.clearance());
            if (!(x0 >= x1) && !(y0 >= y1)) {
               float u0 = (x0 - at.x + size) / (size * 2.0F);
               float u1 = (x1 - at.x + size) / (size * 2.0F);
               float v0 = (y0 - at.y + size) / (size * 2.0F);
               float v1 = (y1 - at.y + size) / (size * 2.0F);
               VertexConsumer consumer = buffers.getBuffer(poolType());
               Pose pose = poseStack.last();
               float z = wall - 0.05F;
               vertex(consumer, pose, x0, y0, z, u0, v0, color);
               vertex(consumer, pose, x0, y1, z, u0, v1, color);
               vertex(consumer, pose, x1, y1, z, u1, v1, color);
               vertex(consumer, pose, x1, y0, z, u1, v0, color);
            }
         }
      }
   }

   private static void renderPool(
      NodeInstance node, LightDefinition light, Vector3f at, float plane, PlaceSurface surface, PoseStack poseStack, SceneBuffers buffers
   ) {
      float height = Math.max(0.0F, at.y - plane) / light.radius();
      if (!(height >= 1.0F)) {
         float strength = node.lightLevel() / 15.0F * flicker(node, light) / (1.0F + 6.0F * height * height) * (1.0F - height);
         float size = light.radius() * (0.45F + 0.75F * height);
         float alpha = (light.color() >>> 24) / 255.0F * strength;
         if (!(alpha <= 0.01F)) {
            int rgb = light.color();
            int color = 0xFF000000
               | Math.round((rgb >> 16 & 0xFF) * alpha) << 16
               | Math.round((rgb >> 8 & 0xFF) * alpha) << 8
               | Math.round((rgb & 0xFF) * alpha);
            float x0 = at.x - size;
            float x1 = at.x + size;
            float z0 = at.z - size;
            float z1 = at.z + size;
            if (surface != null) {
               x0 = Math.max(x0, surface.from().x());
               x1 = Math.min(x1, surface.to().x());
               z0 = Math.max(z0, surface.from().y());
               z1 = Math.min(z1, surface.to().y());
               if (x0 >= x1 || z0 >= z1) {
                  return;
               }
            }

            float u0 = (x0 - at.x + size) / (size * 2.0F);
            float u1 = (x1 - at.x + size) / (size * 2.0F);
            float v0 = (z0 - at.z + size) / (size * 2.0F);
            float v1 = (z1 - at.z + size) / (size * 2.0F);
            VertexConsumer consumer = buffers.getBuffer(poolType());
            Pose pose = poseStack.last();
            float y = plane + 0.05F;
            vertex(consumer, pose, x0, y, z0, u0, v0, color);
            vertex(consumer, pose, x0, y, z1, u0, v1, color);
            vertex(consumer, pose, x1, y, z1, u1, v1, color);
            vertex(consumer, pose, x1, y, z0, u1, v0, color);
         }
      }
   }

   private static float flicker(NodeInstance node, LightDefinition light) {
      if (light.flicker() <= 0.0F) {
         return 1.0F;
      }

      double t = Util.getMillis() / 1000.0;
      double phase = (node.id().hashCode() & 65535) / 65536.0 * Math.PI * 2.0;
      double wave = 0.55 * Math.sin(t * 3.1 + phase) + 0.3 * Math.sin(t * 5.7 + phase * 2.0) + 0.15 * Math.sin(t * 9.3 + phase * 3.0);
      return 1.0F - light.flicker() * (float)(0.5 + 0.5 * wave);
   }

   private static RenderType poolType() {
      if (pool == null) {
         int size = 64;
         NativeImage image = new NativeImage(size, size, false);

         for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
               float distance = (float)Math.hypot(x + 0.5 - size / 2.0, y + 0.5 - size / 2.0) / (size / 2.0F);
               float falloff = Clamp.clamp(1.0F - distance, 0.0F, 1.0F);
               falloff = falloff * falloff * falloff;
               int value = Math.round(falloff * 255.0F);
               image.setPixelABGR(x, y, 0xFF000000 | value << 16 | value << 8 | value);
            }
         }

         Identifier texture = Identifier.fromNamespaceAndPath("lamplight", "dynamic/light_pool");
         Minecraft.getInstance().getTextureManager().register(texture, new DynamicTexture(() -> "Stations light pool", image));
         pool = StationsRenderTypes.lightPool(texture);
      }

      return pool;
   }

   private static List<float[]> lightsOf(SceneInstance scene) {
      List<NodeInstance> sources = scene.lightNodes();
      if (sources.isEmpty()) {
         return List.of();
      }

      List<float[]> lights = new ArrayList<>();

      for (NodeInstance node : sources) {
         if (node.lightLevel() > 0 && node.isVisible()) {
            LightDefinition light = node.definition().light().get();
            Vector3f at = node.matrix().transformPosition(new Vector3f(light.offset()));
            lights.add(new float[]{at.x, at.y, at.z, node.lightLevel() * flicker(node, light), light.radius()});
         }
      }

      return lights;
   }

   private static int lit(int light, Vector3f at, List<float[]> lights) {
      if (lights.isEmpty()) {
         return light;
      }

      float block = light & 65535;

      for (float[] source : lights) {
         if (!SceneLitConsumer.hidden(source, at, drawnSurfaces)) {
            float near = Math.max(0.0F, 1.0F - at.distance(source[0], source[1], source[2]) / source[4]);
            block = Math.max(block, source[3] * near * (2.0F - near) * 16.0F);
         }
      }

      return Math.min(240, Math.round(block)) | light & -65536;
   }

   public static int stationLight(ClientLevel level, BlockPos pos) {
      return lightAt(level, pos);
   }

   private static int lightAt(ClientLevel level, BlockPos pos) {
      int inside = LightCoordsUtil.getLightCoords(level, pos);
      int above = LightCoordsUtil.getLightCoords(level, pos.above());
      int block = Math.max(LightCoordsUtil.block(inside), LightCoordsUtil.block(above));
      int sky = Math.max(LightCoordsUtil.sky(inside), LightCoordsUtil.sky(above));
      return LightCoordsUtil.pack(block, sky);
   }

   private static void multiply(PoseStack poseStack, Matrix4f matrix) {
      Pose last = poseStack.last();
      last.pose().mul(matrix);
      last.normal().mul(matrix.normalize3x3(new Matrix3f()));
   }

   private record Count(String text, float x, float y, Matrix4f shadow, Matrix4f front, boolean overLevel) {
   }

   private static final class NoVertices implements VertexConsumer {
      static final SceneRenderer.NoVertices INSTANCE = new SceneRenderer.NoVertices();

      public VertexConsumer addVertex(float x, float y, float z) {
         return this;
      }

      public VertexConsumer setColor(int red, int green, int blue, int alpha) {
         return this;
      }

      public VertexConsumer setColor(int argb) {
         return this.setColor(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, argb >>> 24);
      }

      public VertexConsumer setUv(float u, float v) {
         return this;
      }

      public VertexConsumer setUv1(int u, int v) {
         return this;
      }

      public VertexConsumer setUv2(int u, int v) {
         return this;
      }

      public VertexConsumer setLineWidth(float width) {
         return this;
      }

      public VertexConsumer setNormal(float x, float y, float z) {
         return this;
      }

      public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float normalX, float normalY, float normalZ) {
      }
   }

   private record OutlineConsumer(VertexConsumer target, int color) implements VertexConsumer {
      public VertexConsumer addVertex(float x, float y, float z) {
         this.target.addVertex(x, y, z).setColor(this.color);
         return this;
      }

      public VertexConsumer setColor(int r, int g, int b, int a) {
         return this;
      }

      public VertexConsumer setColor(int argb) {
         return this;
      }

      public VertexConsumer setUv(float u, float v) {
         this.target.setUv(u, v);
         return this;
      }

      public VertexConsumer setUv1(int u, int v) {
         return this;
      }

      public VertexConsumer setUv2(int u, int v) {
         return this;
      }

      public VertexConsumer setNormal(float x, float y, float z) {
         return this;
      }

      public VertexConsumer setLineWidth(float width) {
         return this;
      }
   }

   private static final class ShadowBuffers implements SceneBuffers {
      private static float alpha = 0.5F;
      private static final Vector3f light = new Vector3f(SceneRenderer.LIGHT_DIRECTION);
      private final SceneBuffers buffers;

      ShadowBuffers(SceneBuffers buffers) {
         this.buffers = buffers;
      }

      @Override
      public VertexConsumer getBuffer(RenderType type) {
         RenderType shadow = SceneRenderer.ITEM_ATLAS_TYPES.contains(type) ? SceneRenderer.ITEM_OVERLAY : SceneRenderer.OVERLAY;
         if (type != shadow) {
            KeptTypes.keep(this.buffers, type);
         }

         int a = Math.round(alpha * 255.0F);
         return new LitFaces(new TintedConsumer(this.buffers.getBuffer(shadow), a << 24), light);
      }
   }
}
