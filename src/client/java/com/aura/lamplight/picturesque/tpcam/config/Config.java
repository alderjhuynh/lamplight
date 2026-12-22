package com.aura.lamplight.picturesque.tpcam.config;

import com.aura.lamplight.picturesque.tpcam.api.client.Perspective;
import com.aura.lamplight.picturesque.tpcam.api.config.IClientConfig;
import com.aura.lamplight.picturesque.tpcam.client.Tpcam;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.Builder;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.ConfigValue;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemUseAnimation;

import java.nio.file.Path;

public class Config {
   public static final ConfigSpec CLIENT_SPEC = new ConfigSpec();
   public static final Config.ClientConfig CLIENT;

   static {
      Builder builder = new Builder(CLIENT_SPEC);
      CLIENT = new Config.ClientConfig(builder);
   }

   public static void load() {
      Path path = FabricLoader.getInstance().getConfigDir().resolve("picturesque-tpcam.json");
      CLIENT_SPEC.load(path);
   }

   public static void onConfigReload() {
      Perspective currentPerspective = Perspective.current();
      PerspectiveConfig perspectiveConfig = CLIENT.getPerspectiveConfig();
      Tpcam instance = Tpcam.getInstance();
      if (!currentPerspective.isEnabled(perspectiveConfig) && (currentPerspective != Perspective.FIRST_PERSON || !instance.isTemporaryFirstPerson())) {
         instance.changePerspective(currentPerspective.next(perspectiveConfig));
      }

      if (perspectiveConfig.isPerspectivePersistent()) {
         perspectiveConfig.setDefaultPerspective(Perspective.current());
      }
   }

   public static class ClientConfig implements IClientConfig {
      private final CameraConfig cameraConfig;
      private final PerspectiveConfig perspectiveConfig;
      private final PlayerConfig playerConfig;
      private final ObjectPickerConfig objectPickerConfig;
      private final CrosshairConfig crosshairConfig;
      private final GuiConfig guiConfig;
      private final AudioConfig audioConfig;
      private final IntegrationsConfig integrationsConfig;
      private boolean requiresSaving = false;

      public ClientConfig(Builder builder) {
         this.audioConfig = new AudioConfig(builder);
         this.cameraConfig = new CameraConfig(builder);
         this.crosshairConfig = new CrosshairConfig(builder);
         this.guiConfig = new GuiConfig(builder);
         this.integrationsConfig = new IntegrationsConfig(builder);
         this.objectPickerConfig = new ObjectPickerConfig(builder);
         this.perspectiveConfig = new PerspectiveConfig(builder);
         this.playerConfig = new PlayerConfig(builder);
      }

      public CameraConfig getCameraConfig() {
         return this.cameraConfig;
      }

      public PerspectiveConfig getPerspectiveConfig() {
         return this.perspectiveConfig;
      }

      public PlayerConfig getPlayerConfig() {
         return this.playerConfig;
      }

      public ObjectPickerConfig getObjectPickerConfig() {
         return this.objectPickerConfig;
      }

      public CrosshairConfig getCrosshairConfig() {
         return this.crosshairConfig;
      }

      public GuiConfig getGuiConfig() {
         return this.guiConfig;
      }

      public AudioConfig getAudioConfig() {
         return this.audioConfig;
      }

      public IntegrationsConfig getIntegrationsConfig() {
         return this.integrationsConfig;
      }

      public boolean requiresSaving() {
         return this.requiresSaving;
      }

      public void save() {
         try {
            Config.CLIENT_SPEC.save();
            this.requiresSaving = false;
         } catch (Exception var2) {
         }
      }

      protected <T> void set(ConfigValue<T> configValue, T value) {
         if (value != null && !value.equals(configValue.get())) {
            configValue.set(value);
            this.requiresSaving = true;
         }
      }

      protected static boolean isValidItemUseAnimation(Object id) {
         if (id == null) {
            return false;
         }

         for (ItemUseAnimation itemUseAnimation : ItemUseAnimation.values()) {
            if (itemUseAnimation.getSerializedName().equals(id)) {
               return true;
            }
         }

         return false;
      }

      protected static boolean isValidDataComponentId(Object id) {
         if (id == null) {
            return false;
         }

         Identifier location = Identifier.tryParse(id.toString());
         return location == null ? false : BuiltInRegistries.DATA_COMPONENT_TYPE.containsKey(location);
      }

      protected static boolean isValidDouble(Object number) {
         if (number != null) {
            try {
               Double.parseDouble(number.toString());
            } catch (NumberFormatException e) {
               return false;
            }
         }

         return true;
      }

      protected static boolean isValidItemWithSlot(Object id) {
         if (id == null) {
            return false;
         }

         String[] split = id.toString().split("@", 2);
         return split.length < 2 ? false : Identifier.isValidNamespace(split[0]) && split[1] != null;
      }

      protected static boolean isValidDataComponentIdWithSlot(Object id) {
         if (id == null) {
            return false;
         }

         String[] split = id.toString().split("@", 2);
         return split.length < 2 ? false : Identifier.isValidNamespace(split[0]) && isValidDataComponentId(split[1]);
      }
   }
}
