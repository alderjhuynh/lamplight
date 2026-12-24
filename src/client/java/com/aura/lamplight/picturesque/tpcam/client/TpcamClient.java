package com.aura.lamplight.picturesque.tpcam.client;

import com.aura.lamplight.challenge.SnapToShoulderPayload;
import com.aura.lamplight.picturesque.tpcam.api.client.Perspective;
import com.aura.lamplight.picturesque.tpcam.client.gui.MapOverlayRenderer;
import com.aura.lamplight.picturesque.tpcam.config.Config;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;

public final class TpcamClient {
   private TpcamClient() {
   }

   public static void init() {
      Config.load();
      KeyMappingHelper.registerKeyMapping(InputHandler.CAMERA_LEFT);
      KeyMappingHelper.registerKeyMapping(InputHandler.CAMERA_RIGHT);
      KeyMappingHelper.registerKeyMapping(InputHandler.CAMERA_IN);
      KeyMappingHelper.registerKeyMapping(InputHandler.CAMERA_OUT);
      KeyMappingHelper.registerKeyMapping(InputHandler.CAMERA_UP);
      KeyMappingHelper.registerKeyMapping(InputHandler.CAMERA_DOWN);
      KeyMappingHelper.registerKeyMapping(InputHandler.SWAP_SHOULDER);
      KeyMappingHelper.registerKeyMapping(InputHandler.TOGGLE_FIRST_PERSON);
      KeyMappingHelper.registerKeyMapping(InputHandler.TOGGLE_THIRD_PERSON_FRONT);
      KeyMappingHelper.registerKeyMapping(InputHandler.TOGGLE_THIRD_PERSON_BACK);
      KeyMappingHelper.registerKeyMapping(InputHandler.FREE_LOOK);
      KeyMappingHelper.registerKeyMapping(InputHandler.TOGGLE_CAMERA_COUPLING);
      KeyMappingHelper.registerKeyMapping(InputHandler.TOGGLE_X_OFFSET_PRESETS);
      KeyMappingHelper.registerKeyMapping(InputHandler.TOGGLE_Y_OFFSET_PRESETS);
      KeyMappingHelper.registerKeyMapping(InputHandler.TOGGLE_Z_OFFSET_PRESETS);
      KeyMappingHelper.registerKeyMapping(InputHandler.ENTER_FIRST_PERSON);
      KeyMappingHelper.registerKeyMapping(InputHandler.ENTER_THIRD_PERSON_FRONT);
      KeyMappingHelper.registerKeyMapping(InputHandler.ENTER_THIRD_PERSON_BACK);
      KeyMappingHelper.registerKeyMapping(InputHandler.ENTER_SHOULDER_SURFING);
      ClientTickEvents.END_CLIENT_TICK.register(TpcamSync::tick);
      ClientPlayNetworking.registerGlobalReceiver(SnapToShoulderPayload.TYPE, (payload, context) ->
         context.client().execute(() -> {
            Tpcam.getInstance().changePerspective(Perspective.SHOULDER_SURFING);
            Config.CLIENT.getPerspectiveConfig().setDefaultPerspective(Perspective.SHOULDER_SURFING);
            context.client().gameRenderer.checkEntityPostEffect(null);
         }));
      HudElementRegistry.addFirst(MapOverlayRenderer.IDENTIFIER, MapOverlayRenderer::extractMapOverlay);
   }
}
