package com.aura.lamplight.ambrosia.stations.impl.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.scene.CameraGlance;
import com.aura.lamplight.ambrosia.stations.api.scene.CameraRig;
import com.aura.lamplight.ambrosia.stations.api.scene.CameraShot;
import com.aura.lamplight.ambrosia.stations.api.scene.ClearViewOptions;
import com.aura.lamplight.ambrosia.stations.api.scene.PlaceSurface;
import com.aura.lamplight.ambrosia.stations.api.scene.PlacingOptions;
import com.aura.lamplight.ambrosia.stations.api.scene.SceneDefinition;
import com.aura.lamplight.ambrosia.stations.impl.SubLevels;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusController;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Util;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4d;
import org.joml.Matrix4f;
import org.joml.Vector3fc;

public final class ClearBlocks {
   private static final double ROOM = 0.3;
   private static final float RECHECK = 0.5F;
   private static final float[] GRID = new float[]{2.0F, 5.0F, 8.0F, 11.0F, 14.0F};
   private static final float BLOCK = 16.0F;
   private static final float IN_THE_WAY = 0.33333334F;
   private static final float RISE = 4.0F;
   private static final LongOpenHashSet NONE = new LongOpenHashSet();
   private static final long RETURNING_FOR = 400000000L;
   private static final float UNSEEN = 0.003921569F;
   private static final ThreadLocal<Boolean> MESHING = ThreadLocal.withInitial(() -> Boolean.FALSE);
   private static volatile LongOpenHashSet hidden = NONE;
   private static LongOpenHashSet ofStation = NONE;
   private static LongOpenHashSet ofLeaving = NONE;
   private static float stationFade;
   private static float leavingFade;
   private static final LongOpenHashSet RETURNING = new LongOpenHashSet();
   private static long returningUntil;
   private static final RecordedBuffers FADING = new RecordedBuffers();
   private static ModelBlockRenderer tesselator;
   private static boolean tesselatorSmooth;
   private static float sinceCheck;
   private static ClientStation checkedStation;
   private static ClientStation checkedLeaving;

   private ClearBlocks() {
   }

   public static boolean hides(BlockPos pos) {
      LongOpenHashSet set = hidden;
      return !set.isEmpty() && set.contains(pos.asLong());
   }

   static Object hiddenNow() {
      return hidden;
   }

   public static boolean hides(int x, int y, int z) {
      LongOpenHashSet set = hidden;
      return !set.isEmpty() && set.contains(BlockPos.asLong(x, y, z));
   }

   public static void meshing(boolean building) {
      MESHING.set(building);
   }

   public static boolean meshing() {
      return MESHING.get();
   }

   public static void keep(ClientStation station, ClientStation leaving, float dt) {
      sinceCheck += dt;
      if (station != checkedStation || leaving != checkedLeaving || !(sinceCheck < 0.5F)) {
         sinceCheck = 0.0F;
         checkedStation = station;
         checkedLeaving = leaving;
         ClientLevel level = Minecraft.getInstance().level;
         LongOpenHashSet forStation = new LongOpenHashSet();
         LongOpenHashSet forLeaving = new LongOpenHashSet();
         if (level != null) {
            collect(level, station, forStation);
            collect(level, leaving, forLeaving);
         }

         boolean faded = stationFade > 0.0F || leavingFade > 0.0F;
         ofStation = forStation;
         ofLeaving = forLeaving;
         stationFade = fadeOf(station);
         leavingFade = fadeOf(leaving);
         LongOpenHashSet found = new LongOpenHashSet(forStation);
         found.addAll(forLeaving);
         publish(level, found, faded);
      }
   }

   public static void clear() {
      checkedStation = null;
      checkedLeaving = null;
      boolean faded = stationFade > 0.0F || leavingFade > 0.0F;
      ofStation = NONE;
      ofLeaving = NONE;
      stationFade = 0.0F;
      leavingFade = 0.0F;
      publish(Minecraft.getInstance().level, NONE, faded);
   }

   private static float fadeOf(ClientStation station) {
      return station != null && station.scene() != null ? station.scene().definition().clearView().fade() : 0.0F;
   }

   private static float opacity(long packed, float away, float back) {
      float opacity = -1.0F;
      if (ofStation.contains(packed)) {
         opacity = away;
      }

      if (ofLeaving.contains(packed)) {
         opacity = opacity < 0.0F ? back : Math.min(opacity, back);
      }

      return opacity;
   }

   static void submitFading(OrderedSubmitNodeCollector collector, PoseStack poseStack, Vec3 camera) {
      LongOpenHashSet left = hidden;
      if (!RETURNING.isEmpty() && Util.getNanos() > returningUntil) {
         RETURNING.clear();
      }

      if (!left.isEmpty() || !RETURNING.isEmpty()) {
         Minecraft minecraft = Minecraft.getInstance();
         ClientLevel level = minecraft.level;
         if (level != null) {
            float time = FocusController.get().flightProgress();
            float away = stationFade > 0.0F ? 1.0F - smooth(time / stationFade) : 0.0F;
            float back = leavingFade > 0.0F ? 1.0F - smooth((1.0F - time) / leavingFade) : 0.0F;
            RenderType type = StationsRenderTypes.translucentCullBlockSheet();
            VertexConsumer buffer = FADING.getBuffer(type);
            Matrix4d world = new Matrix4d();
            boolean drawn = false;

            try {
               LongIterator it = left.iterator();

               while (it.hasNext()) {
                  long packed = it.nextLong();
                  float opacity = opacity(packed, away, back);
                  if (opacity > 0.003921569F) {
                     drawn |= draw(minecraft, level, BlockPos.of(packed), opacity, poseStack, camera, buffer, world);
                  }
               }

               it = RETURNING.iterator();

               while (it.hasNext()) {
                  long packed = it.nextLong();
                  if (!left.contains(packed)) {
                     drawn |= draw(minecraft, level, BlockPos.of(packed), 1.0F, poseStack, camera, buffer, world);
                  }
               }

               if (drawn) {
                  FADING.submit(collector, type);
               }
            } finally {
               FADING.clear();
            }
         }
      }
   }

   private static boolean draw(
      Minecraft minecraft, ClientLevel level, BlockPos pos, float opacity, PoseStack poseStack, Vec3 camera, VertexConsumer buffer, Matrix4d world
   ) {
      BlockState state = level.getBlockState(pos);
      if (state.getRenderShape() != RenderShape.MODEL) {
         return false;
      }

      try {
         SubLevels.blockToWorld(level, pos, true, world);
         world.translateLocal(-camera.x, -camera.y, -camera.z);
         Pose pose = poseStack.last().copy();
         pose.mulPose(new Matrix4f(world));
         int alpha = Math.max(1, Math.min(255, Math.round(opacity * 255.0F)));
         VertexConsumer faded = new TintedConsumer(buffer, alpha << 24 | 16777215);
         BlockStateModel model = minecraft.getModelManager().getBlockStateModelSet().get(state);
         tesselator(minecraft).tesselateBlock((offsetX, offsetY, offsetZ, quad, instance) -> {
            instance.setOverlayCoords(OverlayTexture.NO_OVERLAY);
            Pose at = pose.copy();
            at.pose().translate(offsetX, offsetY, offsetZ);
            faded.putBakedQuad(at, quad, instance);
         }, 0.0F, 0.0F, 0.0F, level, pos, state, model, state.getSeed(pos));
         return true;
      } catch (RuntimeException e) {
         StationsMod.LOGGER.debug("Fading the block at {} failed", pos, e);
         return false;
      }
   }

   private static ModelBlockRenderer tesselator(Minecraft minecraft) {
      boolean smooth = (Boolean)minecraft.options.ambientOcclusion().get();
      if (tesselator == null || tesselatorSmooth != smooth) {
         tesselator = new ModelBlockRenderer(smooth, true, minecraft.getBlockColors());
         tesselatorSmooth = smooth;
      }

      return tesselator;
   }

   private static float smooth(float t) {
      float clamped = Math.max(0.0F, Math.min(1.0F, t));
      return clamped * clamped * (3.0F - 2.0F * clamped);
   }

   private static void publish(ClientLevel level, LongOpenHashSet found, boolean faded) {
      LongOpenHashSet before = hidden;
      if (!before.equals(found)) {
         hidden = found.isEmpty() ? NONE : found;
         if (faded) {
            LongIterator it = before.iterator();

            while (it.hasNext()) {
               long packed = it.nextLong();
               if (!found.contains(packed)) {
                  RETURNING.add(packed);
                  returningUntil = Util.getNanos() + 400000000L;
               }
            }
         }

         if (level != null) {
            rebuildChanged(level, before, found);
            rebuildChanged(level, found, before);
         }
      }
   }

   private static void rebuildChanged(ClientLevel level, LongOpenHashSet from, LongOpenHashSet other) {
      LongIterator it = from.iterator();

      while (it.hasNext()) {
         long packed = it.nextLong();
         if (!other.contains(packed)) {
            BlockPos pos = BlockPos.of(packed);
            BlockState state = level.getBlockState(pos);
            level.sendBlockUpdated(pos, state, state, 8);
         }
      }
   }

   private static void collect(ClientLevel level, ClientStation station, LongOpenHashSet found) {
      if (station != null && station.scene() != null) {
         SceneDefinition definition = station.scene().definition();
         if (definition.clearView().blocks()) {
            List<PlaceSurface> surfaces = definition.clearView().surface() == ClearViewOptions.Surface.PLACING
               ? definition.placing().map(PlacingOptions::surfaces).orElse(List.of())
               : List.of();
            CameraRig rig = definition.camera();
            CollisionContext context = CollisionContext.empty();
            shot(level, station, rig.position(), rig.target(), surfaces, context, found);

            for (CameraShot seat : rig.seats().values()) {
               shot(level, station, seat.position(), seat.target(), surfaces, context, found);
            }

            rig.inventory().ifPresent(inventory -> shot(level, station, inventory.position(), inventory.target(), surfaces, context, found));

            for (CameraGlance glance : rig.glances()) {
               shot(level, station, glance.position(), glance.target(), surfaces, context, found);
            }

            LongOpenHashSet own = own(level, station);
            definition.placing().ifPresent(placing -> placing.surfaces().forEach(surface -> room(level, station, own, surface, found)));
         }
      }
   }

   private static LongOpenHashSet own(ClientLevel level, ClientStation station) {
      LongOpenHashSet own = new LongOpenHashSet();
      own.add(station.pos().asLong());
      station.type().hiddenBlocks(level, station.pos()).forEach(block -> own.add(block.asLong()));
      return own;
   }

   private static void room(ClientLevel level, ClientStation station, LongOpenHashSet own, PlaceSurface surface, LongOpenHashSet found) {
      float bottom = Math.max(0.0F, surface.height());
      float top = Math.min(16.0F, surface.height() + surface.clearance());
      if (!(top <= bottom)) {
         AABB room = new AABB(station.toLevel(surface.from().x(), bottom, surface.from().y()), station.toLevel(surface.to().x(), top, surface.to().y()))
            .deflate(0.001);
         VoxelShape roomShape = Shapes.create(room);

         for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(room.minX, room.minY, room.minZ), BlockPos.containing(room.maxX, room.maxY, room.maxZ))) {
            if (!own.contains(pos.asLong())) {
               VoxelShape shape = level.getBlockState(pos).getShape(level, pos, CollisionContext.empty());
               if (!shape.isEmpty() && Shapes.joinIsNotEmpty(shape.move(pos.getX(), pos.getY(), pos.getZ()), roomShape, BooleanOp.AND)) {
                  found.add(pos.asLong());
               }
            }
         }
      }
   }

   private static void shot(
      ClientLevel level,
      ClientStation station,
      Vector3fc position,
      Vector3fc target,
      List<PlaceSurface> surfaces,
      CollisionContext context,
      LongOpenHashSet found
   ) {
      Vec3 camera = station.toLevel(position.x(), position.y(), position.z());
      LongOpenHashSet own = own(level, station);
      AABB room = new AABB(camera, camera).inflate(0.3);
      VoxelShape roomShape = Shapes.create(room);

      for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(room.minX, room.minY, room.minZ), BlockPos.containing(room.maxX, room.maxY, room.maxZ))) {
         if (!own.contains(pos.asLong())) {
            VoxelShape shape = level.getBlockState(pos).getVisualShape(level, pos, context);
            if (!shape.isEmpty() && Shapes.joinIsNotEmpty(shape.move(pos.getX(), pos.getY(), pos.getZ()), roomShape, BooleanOp.AND)) {
               found.add(pos.asLong());
            }
         }
      }

      sight(level, own, camera, station.toLevel(target.x(), target.y(), target.z()), context, found);
      LongOpenHashSet crossing = new LongOpenHashSet();
      if (surfaces.isEmpty()) {
         surface(level, station, own, camera, 0.0F, 0.0F, 16.0F, 16.0F, target.y(), context, found, crossing);
      } else {
         for (PlaceSurface surface : surfaces) {
            surface(
               level,
               station,
               own,
               camera,
               Math.min(surface.from().x(), surface.to().x()),
               Math.min(surface.from().y(), surface.to().y()),
               Math.abs(surface.to().x() - surface.from().x()),
               Math.abs(surface.to().y() - surface.from().y()),
               surface.height(),
               context,
               found,
               crossing
            );
         }
      }

      boolean grew = true;

      while (grew) {
         grew = false;
         LongIterator it = crossing.iterator();

         while (it.hasNext()) {
            long packed = it.nextLong();
            if (!found.contains(packed) && found.contains(BlockPos.offset(packed, 0, -1, 0))) {
               found.add(packed);
               grew = true;
            }
         }
      }
   }

   private static void surface(
      ClientLevel level,
      ClientStation station,
      LongOpenHashSet own,
      Vec3 camera,
      float x,
      float z,
      float width,
      float depth,
      float height,
      CollisionContext context,
      LongOpenHashSet found,
      LongOpenHashSet crossing
   ) {
      Long2IntOpenHashMap cut = new Long2IntOpenHashMap();
      LongOpenHashSet line = new LongOpenHashSet();
      int lines = 0;

      for (float rise : new float[]{0.0F, 4.0F}) {
         for (float across : GRID) {
            for (float along : GRID) {
               line.clear();
               sight(level, own, camera, station.toLevel(x + across / 16.0F * width, height + rise, z + along / 16.0F * depth), context, line);
               LongIterator it = line.iterator();

               while (it.hasNext()) {
                  cut.addTo(it.nextLong(), 1);
               }

               lines++;
            }
         }
      }

      int needed = (int)Math.ceil(lines * 0.33333334F);
      cut.long2IntEntrySet().forEach(entry -> {
         if (entry.getIntValue() >= needed) {
            found.add(entry.getLongKey());
         }
      });
      crossing.addAll(cut.keySet());
   }

   private static void sight(ClientLevel level, LongOpenHashSet own, Vec3 from, Vec3 to, CollisionContext context, LongOpenHashSet found) {
      BlockGetter.traverseBlocks(from, to, context, (ctx, pos) -> {
         if (!own.contains(pos.asLong())) {
            VoxelShape shape = level.getBlockState(pos).getVisualShape(level, pos, ctx);
            if (!shape.isEmpty() && shape.clip(from, to, pos) != null) {
               found.add(pos.asLong());
            }
         }

         return null;
      }, ctx -> null);
   }
}
