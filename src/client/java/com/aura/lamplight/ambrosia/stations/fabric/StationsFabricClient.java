package com.aura.lamplight.ambrosia.stations.fabric;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.aura.lamplight.ambrosia.stations.impl.client.StationsClientRuntime;
import com.aura.lamplight.ambrosia.stations.impl.client.debug.DebugView;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusController;
import com.aura.lamplight.ambrosia.stations.impl.client.hud.HudSlide;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneRenderer;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.SceneLibrary;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.CollectSubmits;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.InteractionResult;

public final class StationsFabricClient implements ClientModInitializer {
   private static final Map<Identifier, String> SLIDING = Map.ofEntries(
      Map.entry(VanillaHudElements.HOTBAR, "hotbar"),
      Map.entry(VanillaHudElements.HEALTH_BAR, "health"),
      Map.entry(VanillaHudElements.ARMOR_BAR, "health"),
      Map.entry(VanillaHudElements.FOOD_BAR, "health"),
      Map.entry(VanillaHudElements.AIR_BAR, "health"),
      Map.entry(VanillaHudElements.MOUNT_HEALTH, "vehicle_health"),
      Map.entry(VanillaHudElements.INFO_BAR, "experience"),
      Map.entry(VanillaHudElements.EXPERIENCE_LEVEL, "experience_level"),
      Map.entry(VanillaHudElements.HELD_ITEM_TOOLTIP, "item_name"),
      Map.entry(VanillaHudElements.MOB_EFFECTS, "effects"),
      Map.entry(VanillaHudElements.SCOREBOARD, "scoreboard"),
      Map.entry(VanillaHudElements.BOSS_BAR, "boss")
   );
   private static volatile Map<Identifier, ExtraModelKey<BlockStateModel>> sceneModels = Map.of();

   public void onInitializeClient() {
      StationsClientRuntime.init();
      FabricClientNetwork.register();
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> StationsClientRuntime.tick());
      Identifier openStation = Identifier.fromNamespaceAndPath("lamplight", "open_station");
      UseBlockCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, openStation);
      UseBlockCallback.EVENT.register(openStation, (UseBlockCallback)(player, level, hand, hit) -> {
         if (level.isClientSide() && player instanceof LocalPlayer local) {
            InteractionResult result = StationsClientRuntime.onUseBlock(local, hand, hit);
            return (InteractionResult)(result != null ? result : InteractionResult.PASS);
         } else {
            return InteractionResult.PASS;
         }
      });
      ClientCommandRegistrationCallback.EVENT
         .register(
            (ClientCommandRegistrationCallback)(dispatcher, context) -> dispatcher.register(
               (LiteralArgumentBuilder)ClientCommands.literal("stations").then(ClientCommands.literal("debug").executes(command -> {
                  DebugView.toggle();
                  return 1;
               }))
            )
         );
      registerHud();
      LevelRenderEvents.COLLECT_SUBMITS
         .register(
            (CollectSubmits)context -> {
               CameraRenderState camera = context.levelState().cameraRenderState;
               SceneRenderer.render(
                  context.submitNodeCollector(),
                  context.poseStack(),
                  camera.viewRotationMatrix,
                  camera.projectionMatrix,
                  Minecraft.getInstance().gameRenderer.mainCamera()
               );
            }
         );
      ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(SceneLibrary.ID, SceneLibrary.INSTANCE);
      PreparableModelLoadingPlugin.register(
         (state, executor) -> CompletableFuture.supplyAsync(() -> SceneLibrary.modelsToLoad(state.resourceManager()), executor), (models, context) -> {
            Map<Identifier, ExtraModelKey<BlockStateModel>> keys = new HashMap<>();

            for (Identifier model : models) {
               ExtraModelKey<BlockStateModel> key = ExtraModelKey.create(model::toString);
               context.addModel(key, new SimpleUnbakedExtraModel<BlockStateModel>(model, (resolved, baker) -> new SingleVariant(scenePart(resolved, baker))));
               keys.put(model, key);
            }

            sceneModels = Map.copyOf(keys);
         }
      );
   }

   private static BlockStateModelPart scenePart(ResolvedModel model, ModelBaker baker) {
      TextureSlots slots = model.getTopTextureSlots();
      return new SimpleModelWrapper(
         model.bakeTopGeometry(slots, baker, BlockModelRotation.IDENTITY), model.getTopAmbientOcclusion(), model.resolveParticleMaterial(slots, baker)
      );
   }

   static ExtraModelKey<BlockStateModel> sceneModel(Identifier id) {
      return sceneModels.get(id);
   }

   private static void registerHud() {
      SLIDING.forEach((id, key) -> HudElementRegistry.replaceElement(id, element -> sliding(key, element)));
      HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, element -> new HudElement() {
         public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
            if (!StationsFabricClient.hides()) {
               element.extractRenderState(graphics, deltaTracker);
            }
         }
      });
   }

   private static HudElement sliding(final String key, final HudElement element) {
      return new HudElement() {
         public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
            if (!StationsFabricClient.hides() || !HudSlide.gone()) {
               HudSlide.begin(key, graphics);

               try {
                  element.extractRenderState(graphics, deltaTracker);
               } finally {
                  HudSlide.end(graphics);
               }
            }
         }
      };
   }

   private static boolean hides() {
      FocusController focus = FocusController.get();
      return focus.isActive() && focus.options().hideHud();
   }
}
