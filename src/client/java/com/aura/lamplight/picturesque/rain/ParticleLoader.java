package com.aura.lamplight.picturesque.rain;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.google.gson.reflect.TypeToken;
import java.awt.Color;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.Reader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import com.aura.lamplight.picturesque.rain.config.ParticleData;

public class ParticleLoader {
   private static final TypeToken<Map<String, ParticleData>> WEATHER_PARTICLE_TYPE = new TypeToken<Map<String, ParticleData>>() {};
   private static final String CUSTOM_PARTICLES_PATH = "config/lamplight/rain/particles.json";
   public static Map<String, ParticleData> particles;
   public static Map<String, ParticleData> packParticles;
   public static boolean resetParticleConfig = false;
   public static final Gson GSON = new GsonBuilder()
      .setPrettyPrinting()
      .registerTypeAdapter(Color.class, new ParticleLoader.ColorTypeAdapter())
      .registerTypeAdapter(ParticleData.class, new ParticleLoader.ParticleDataTypeAdapter())
      .create();

   public static void onResourceManagerReload(ResourceManager resourceManager) {
      particles = loadPackParticles(resourceManager);
      packParticles = loadPackParticles(resourceManager);
      loadCustomParticles();
      particles.forEach((id, data) -> data.updateTransientVariables());
      ParticleRain.LOGGER.info("Loaded {} particles", particles.size());
   }

   public static Map<String, ParticleData> loadPackParticles(ResourceManager resourceManager) {
      Map<String, ParticleData> map = new LinkedHashMap<>();

      for (Resource resource : resourceManager.getResourceStack(VersionUtil.getId("particles.json"))) {
         try (Reader reader = resource.openAsReader()) {
            deserializeParticles(reader, map);
         } catch (Exception e) {
            ParticleRain.LOGGER.warn("Invalid 'particles.json' in resourcepack: '{}'", resource.sourcePackId(), e);
         }
      }

      return map;
   }

   public static void loadCustomParticles() {
      if (resetParticleConfig) {
         saveCustomParticles();
      } else {
         File file = new File("config/lamplight/rain/particles.json");
         if (!file.exists()) {
            ParticleRain.LOGGER.info("Skipping loading custom particles because no file exists at: config/lamplight/rain/particles.json");
         } else {
            try (FileReader reader = new FileReader(file)) {
               deserializeParticles(reader, particles);
            } catch (Exception e) {
               ParticleRain.LOGGER.error("Unable to load custom particles:", e);
            }
         }
      }
   }

   public static void deserializeParticles(Reader reader, Map<String, ParticleData> destination) {
      Map<String, ParticleData> map = GSON.fromJson(reader, WEATHER_PARTICLE_TYPE);
      if (map != null) {
         map.forEach((id, data) -> {
            if (data != null) {
               data.id = id;
               if (destination.containsKey(id)) {
                  destination.merge(id, data, ParticleLoader::mergeParticles);
               } else {
                  destination.put(id, mergeParticles(new ParticleData(), data));
               }
            }
         });
      }
   }

   public static ParticleData mergeParticles(ParticleData mergeTo, ParticleData mergeFrom) {
      for (Field field : ParticleData.class.getDeclaredFields()) {
         try {
            Object customizedValue = field.get(mergeFrom);
            if (customizedValue != null) {
               field.set(mergeTo, customizedValue);
            }
         } catch (IllegalAccessException e) {
            ParticleRain.LOGGER.error("Couldn't access field '{}' while merging particle data", field.getName(), e);
         }
      }

      return mergeTo;
   }

   public static void saveCustomParticles() {
      Map<String, ParticleData> particlesToSave = new HashMap<>();
      particles.forEach((id, data) -> {
         particlesToSave.put(id, isolateCustomizedValues(data, packParticles.get(id)));
         data.updateTransientVariables();
      });

      try (FileWriter writer = new FileWriter("config/lamplight/rain/particles.json")) {
         GSON.toJson(particlesToSave, writer);
      } catch (Exception e) {
         ParticleRain.LOGGER.error(e.getMessage());
      }
   }

   public static ParticleData isolateCustomizedValues(ParticleData data, ParticleData defaultData) {
      if (defaultData == null) {
         return data;
      }

      ParticleData dataToSave = new ParticleData();

      for (Field field : ParticleData.class.getDeclaredFields()) {
         if (!Modifier.isTransient(field.getModifiers())) {
            try {
               field.setAccessible(true);
               Object valueToSave = field.get(data);
               Object defaultValue = field.get(defaultData);
               field.set(dataToSave, valueToSave.toString().equals(defaultValue.toString()) ? null : valueToSave);
            } catch (IllegalAccessException e) {
               ParticleRain.LOGGER.error("Couldn't access field '{}' while isolating save data", field.getName());
            }
         }
      }

      return dataToSave;
   }

   public static class ColorTypeAdapter implements JsonSerializer<Color>, JsonDeserializer<Color> {
      public static Color getColor(String string) {
         return Color.decode(string);
      }

      public static String getString(Color color) {
         return String.join("", "#", String.format("%02X", color.getRed()), String.format("%02X", color.getGreen()), String.format("%02X", color.getBlue()));
      }

      public JsonElement serialize(Color color, Type type, JsonSerializationContext context) {
         return new JsonPrimitive(getString(color));
      }

      public Color deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
         return getColor(json.getAsString());
      }
   }

   public static class ParticleDataTypeAdapter implements JsonDeserializer<ParticleData> {
      public ParticleData deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
         JsonObject object = json.getAsJsonObject();
         if (object.size() == 0) {
            return null;
         }

         ParticleData data = new ParticleData();

         for (Field field : ParticleData.class.getFields()) {
            JsonElement element = object.get(field.getName());

            try {
               if (element == null) {
                  field.set(data, null);
               } else {
                  field.set(data, context.deserialize(element, field.getGenericType()));
               }
            } catch (IllegalAccessException e) {
               ParticleRain.LOGGER.error("Couldn't access field '{}' while deserializing particle", field.getName(), e);
            }
         }

         return data;
      }
   }
}
