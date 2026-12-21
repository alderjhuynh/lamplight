package com.aura.lamplight.ambrosia.stations.impl.client.motion;

import com.google.gson.JsonParser;
import com.aura.lamplight.ambrosia.stations.StationsMod;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

public final class MotionLibrary {
   private static final String DIR = "stations/motions";
   private static volatile Map<Identifier, MotionClip> clips = Map.of();

   private MotionLibrary() {
   }

   public static Map<Identifier, MotionClip> load(ResourceManager manager) {
      Map<Identifier, MotionClip> loaded = new HashMap<>();
      manager.listResources("stations/motions", path -> path.getPath().endsWith(".json"))
         .forEach(
            (file, resource) -> {
               Identifier id = Identifier.fromNamespaceAndPath(
                  file.getNamespace(), file.getPath().substring("stations/motions".length() + 1, file.getPath().length() - ".json".length())
               );

               try (Reader reader = resource.openAsReader()) {
                  loaded.put(id, MotionClip.parse(JsonParser.parseReader(reader).getAsJsonObject()));
               } catch (Exception e) {
                  StationsMod.LOGGER.error("Motion {} ({}) is broken: {}", new Object[]{id, file, e.toString()});
               }
            }
         );
      return loaded;
   }

   public static void apply(Map<Identifier, MotionClip> loaded) {
      clips = Map.copyOf(loaded);
   }

   static MotionClip clip(Identifier id) {
      return clips.get(id);
   }
}
