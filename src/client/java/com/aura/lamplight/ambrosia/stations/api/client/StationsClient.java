package com.aura.lamplight.ambrosia.stations.api.client;

import com.aura.lamplight.ambrosia.stations.api.client.book.Book;
import com.aura.lamplight.ambrosia.stations.api.client.book.BookSource;
import com.aura.lamplight.ambrosia.stations.api.client.book.BookStyle;
import com.aura.lamplight.ambrosia.stations.api.client.puppet.ModelPuppet;
import com.aura.lamplight.ambrosia.stations.api.scene.SceneDefinition;
import com.aura.lamplight.ambrosia.stations.api.scene.entity.EntityGesture;
import com.aura.lamplight.ambrosia.stations.api.scene.fx.EffectStep;
import com.aura.lamplight.ambrosia.stations.api.state.TankContents;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientRegistry;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStations;
import com.aura.lamplight.ambrosia.stations.impl.client.StationsClientRuntime;
import com.aura.lamplight.ambrosia.stations.impl.client.body.BodyAnimator;
import com.aura.lamplight.ambrosia.stations.impl.client.debug.DebugView;
import com.aura.lamplight.ambrosia.stations.impl.client.entity.EntityCues;
import com.aura.lamplight.ambrosia.stations.impl.client.entity.EntityPoses;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusController;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusScreen;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.Projector;
import com.aura.lamplight.ambrosia.stations.impl.client.fx.LiquidRenderer;
import com.aura.lamplight.ambrosia.stations.impl.client.mesh.ItemShapes;
import com.aura.lamplight.ambrosia.stations.impl.client.render.StationsRenderTypes;
import com.aura.lamplight.ambrosia.stations.impl.client.render.KeptTypes;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneRenderer;
import com.aura.lamplight.ambrosia.stations.impl.client.render.TintedConsumer;
import com.aura.lamplight.ambrosia.stations.impl.client.vr.VrSupport;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus.Experimental;
import org.joml.Vector2f;

public final class StationsClient {
   private static final Set<String> OPAQUE_ENTITY_NAMES = Set.of(
      "entity_solid", "entity_solid_z_offset_forward", "entity_cutout", "entity_cutout_cull", "entity_cutout_z_offset"
   );
   private static final Pattern ENTITY_TEXTURE = Pattern.compile("Sampler0=TextureBinding\\[location=([a-z0-9_.-]+:[a-z0-9_/.-]+)");
   private static final Map<RenderType, RenderType> OPAQUE_ENTITY = new ConcurrentHashMap<>();

   private StationsClient() {
   }

   public static void registerBehavior(Identifier station, StationBehavior.Factory factory) {
      ClientRegistry.registerBehavior(station, factory);
   }

   public static void registerPuppet(Identifier station, ModelPuppet.Factory factory) {
      ClientRegistry.registerPuppet(station, factory);
   }

   @Experimental
   public static void addBehavior(Identifier station, StationBehavior.Factory factory) {
      ClientRegistry.addBehavior(Objects.requireNonNull(station, "station"), factory);
   }

   @Experimental
   public static void addBook(Identifier station, Function<StationView, BookSource> source, BookStyle style) {
      Objects.requireNonNull(source, "source");
      Objects.requireNonNull(style, "style");
      addBehavior(station, view -> new Book(source.apply(view), style).behavior());
   }

   @Experimental
   public static void addBook(Identifier station, Function<StationView, BookSource> source) {
      addBook(station, source, BookStyle.DEFAULT);
   }

   @Experimental
   public static void addStackSource(StackSource source) {
      ClientRegistry.addStackSource(Objects.requireNonNull(source, "source"));
   }

   @Experimental
   public static void addBehavior(StationBehavior.Factory factory) {
      ClientRegistry.addBehavior(null, factory);
   }

   public static void registerScene(Identifier id, SceneDefinition scene) {
      ClientRegistry.registerScene(id, scene);
   }

   public static void registerModel(Identifier model) {
      ClientRegistry.registerModel(model);
   }

   public static void registerItemShape(Item item, Function<ItemStack, MeshShape> shape, Identifier texture) {
      ItemShapes.register(item, shape, texture);
   }

   public static void registerParticle(Identifier id, ParticleStyle style) {
      ClientRegistry.registerParticle(id, style);
   }

   public static void registerLiquid(Identifier id, LiquidLook look) {
      ClientRegistry.registerLiquid(id, look);
   }

   public static int liquidColor(TankContents contents) {
      return LiquidRenderer.look(contents).color();
   }

   public static void registerEffect(Identifier id, EffectHandler handler) {
      ClientRegistry.registerEffect(id, handler);
   }

   public static void setDebugView(boolean on) {
      DebugView.set(on);
   }

   public static boolean isDebugView() {
      return DebugView.isOn();
   }

   public static boolean openHeld(InteractionHand hand) {
      LocalPlayer player = Minecraft.getInstance().player;
      return player != null && StationsClientRuntime.openHeld(player, hand, false);
   }

   public static Optional<StationView> heldStation(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         for (ClientStation station : ClientStations.get().all()) {
            if (station.isHeld() && station.isShown() && station.heldStack() == stack) {
               return Optional.of(station);
            }
         }

         return Optional.empty();
      } else {
         return Optional.empty();
      }
   }

   public static boolean isFocused() {
      return FocusController.get().isActive();
   }

   public static float goingOver() {
      return FocusController.get().goingOver();
   }

   public static float arrival() {
      return FocusController.get().arrival();
   }

   public static void textInput(boolean wanted) {
      VrSupport.textInput(wanted);
   }

   public static void registerChildScreen(Predicate<Screen> test) {
      ClientRegistry.registerChildScreen(test);
   }

   public static Optional<Vector2f> toScreen(Vec3 world) {
      return Optional.ofNullable(Projector.toScreen(world));
   }

   public static Class<? extends Screen> stationScreenClass() {
      return FocusScreen.class;
   }

   public static boolean isStationScreen(Screen screen) {
      return screen instanceof FocusScreen;
   }

   public static ItemStack hoveredStack() {
      return FocusScreen.hoveredStack();
   }

   public static SceneBuffers items(SceneBuffers buffers) {
      return SceneRenderer.solidItems(buffers);
   }

   public static Optional<StationView> focusedStation() {
      return Optional.ofNullable(FocusController.get().station());
   }

   public static boolean queueWork(BlockPos station, UUID player, ModelWork work) {
      return BodyAnimator.get().queueWork(station, player, work);
   }

   public static boolean cancelWork(BlockPos station, UUID player, ModelWork work) {
      return BodyAnimator.get().cancelWork(station, player, work);
   }

   public static SceneBuffers tinted(SceneBuffers buffers, int argb) {
      boolean fading = argb >>> 24 < 255;
      return type -> {
         RenderType drawn = fading ? seeThrough(type) : type;
         if (drawn != type) {
            KeptTypes.keep(buffers, type);
         }

         return new TintedConsumer(buffers.getBuffer(drawn), argb);
      };
   }

   private static RenderType seeThrough(RenderType type) {
      if (type == StationsRenderTypes.cutoutBlockSheet()
         || type == StationsRenderTypes.solidBlockSheet()
         || type == RenderTypes.cutoutMovingBlock()
         || type == RenderTypes.solidMovingBlock()
         || type == Sheets.cutoutBlockItemSheet()) {
         return Sheets.translucentBlockItemSheet();
      } else {
         return type == Sheets.cutoutItemSheet() ? Sheets.translucentItemSheet() : OPAQUE_ENTITY.computeIfAbsent(type, StationsClient::seeThroughEntity);
      }
   }

   private static RenderType seeThroughEntity(RenderType type) {
      String printed = type.toString();
      int start = printed.indexOf(91);
      int end = printed.indexOf(58, start + 1);
      if (start >= 0 && end >= 0 && OPAQUE_ENTITY_NAMES.contains(printed.substring(start + 1, end))) {
         Matcher texture = ENTITY_TEXTURE.matcher(printed);
         return texture.find() ? RenderTypes.itemTranslucent(Identifier.parse(texture.group(1))) : type;
      } else {
         return type;
      }
   }

   public static Optional<StationView> station(BlockPos pos) {
      return Optional.ofNullable(ClientStations.get().at(pos));
   }

   public static boolean isSceneDrawn(BlockPos pos) {
      ClientStation station = ClientStations.get().at(pos);
      return station != null && SceneRenderer.isDrawn(station, Minecraft.getInstance().gameRenderer.mainCamera().position());
   }

   public static boolean playEntityGesture(Entity entity, String gesture) {
      Optional<EntityGesture> found = EntityGesture.preset(gesture);
      found.ifPresent(definition -> playEntityGesture(entity, gesture, definition));
      return found.isPresent();
   }

   public static void playEntityGesture(Entity entity, String name, EntityGesture gesture) {
      EntityPoses.get().play(entity, name, gesture);
      EntityCues.share(entity, new EffectStep.Gesture(name), EntityGesture.preset(name).isPresent() ? null : gesture);
   }

   public static void stopEntityGesture(Entity entity) {
      EntityPoses.get().stop(entity);
      EntityCues.share(entity, new EffectStep.Gesture("stop"), null);
   }

   public static void poseEntityLayer(Entity entity, EntityModel<?> model, float partialTick) {
   }

   public static Optional<String> entityGesture(Entity entity) {
      return Optional.ofNullable(EntityPoses.get().playingOn(entity));
   }

   public static void playEntityStep(Entity entity, EffectStep step) {
      if (EntityCues.isEntityStep(step)) {
         EntityGesture gesture = step instanceof EffectStep.Gesture named ? EntityGesture.preset(named.gesture()).orElse(null) : null;
         EntityCues.play(entity, step, gesture);
         EntityCues.share(entity, step, null);
      }
   }

   public static void lookEntityAt(Entity entity, Supplier<Vec3> target, float seconds) {
      EntityPoses.get().lookAt(entity, target, seconds);
   }
}
