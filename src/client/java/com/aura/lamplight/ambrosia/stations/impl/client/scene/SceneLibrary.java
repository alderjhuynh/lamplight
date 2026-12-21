package com.aura.lamplight.ambrosia.stations.impl.client.scene;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.scene.SceneDefinition;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientRegistry;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStations;
import com.aura.lamplight.ambrosia.stations.impl.client.fx.FxLibrary;
import com.aura.lamplight.ambrosia.stations.impl.client.mesh.ItemShapes;
import com.aura.lamplight.ambrosia.stations.impl.client.mesh.Mesh;
import com.aura.lamplight.ambrosia.stations.impl.client.mesh.MeshLibrary;
import com.aura.lamplight.ambrosia.stations.impl.client.motion.MotionClip;
import com.aura.lamplight.ambrosia.stations.impl.client.motion.MotionLibrary;
import com.aura.lamplight.ambrosia.stations.impl.scene.NodeTemplates;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

public final class SceneLibrary extends SimplePreparableReloadListener<Map<Identifier, SceneDefinition>> {
   public static final SceneLibrary INSTANCE = new SceneLibrary();
   public static final Identifier ID = StationsMod.id("scenes");
   private static final String SCENE_DIR = "stations/scenes";
   private static final String MODEL_DIR = "models/stations";
   private volatile Map<Identifier, SceneDefinition> scenes = Map.of();
   private volatile Map<Identifier, Mesh> preparedMeshes = Map.of();
   private volatile FxLibrary.Prepared preparedFx;
   private volatile Map<Identifier, MotionClip> preparedMotions = Map.of();

   private SceneLibrary() {
   }

   public SceneDefinition scene(Identifier id) {
      SceneDefinition scene = this.scenes.get(id);
      return scene != null ? scene : ClientRegistry.codeScene(id).orElse(null);
   }

   protected Map<Identifier, SceneDefinition> prepare(ResourceManager manager, ProfilerFiller profiler) {
      Map<Identifier, SceneDefinition> loaded = new HashMap<>();
      this.preparedMeshes = MeshLibrary.load(manager);
      this.preparedFx = FxLibrary.load(manager);
      this.preparedMotions = MotionLibrary.load(manager);
      Map<Identifier, JsonObject> templates = loadTemplates(manager);
      Map<Identifier, Resource> files = manager.listResources("stations/scenes", path -> path.getPath().endsWith(".json"));
      files.forEach(
         (file, resource) -> {
            String path = file.getPath().substring("stations/scenes".length() + 1, file.getPath().length() - ".json".length());
            Identifier id = Identifier.fromNamespaceAndPath(file.getNamespace(), path);

            try (Reader reader = resource.openAsReader()) {
               JsonElement json = JsonParser.parseReader(reader);
               DataResult<SceneDefinition> result = NodeTemplates.expand(json, templates::get)
                  .flatMap(expanded -> SceneDefinition.CODEC.parse(JsonOps.INSTANCE, expanded));
               result.resultOrPartial(error -> StationsMod.LOGGER.error("Scene {} ({}) is broken: {}", new Object[]{id, file, error}))
                  .filter(scene -> result.error().isEmpty())
                  .ifPresent(scene -> loaded.put(id, scene));
            } catch (Exception e) {
               StationsMod.LOGGER.error("Could not read scene {} ({})", new Object[]{id, file, e});
            }
         }
      );
      return loaded;
   }

   private static Map<Identifier, JsonObject> loadTemplates(ResourceManager manager) {
      Map<Identifier, JsonObject> templates = new HashMap<>();
      String dir = "stations/nodes";
      manager.listResources(dir, path -> path.getPath().endsWith(".json"))
         .forEach(
            (file, resource) -> {
               Identifier id = Identifier.fromNamespaceAndPath(
                  file.getNamespace(), file.getPath().substring(dir.length() + 1, file.getPath().length() - ".json".length())
               );

               try (Reader reader = resource.openAsReader()) {
                  JsonElement json = JsonParser.parseReader(reader);
                  if (json.isJsonObject()) {
                     templates.put(id, json.getAsJsonObject());
                  } else {
                     StationsMod.LOGGER.error("Node template {} ({}) is not a JSON object", id, file);
                  }
               } catch (Exception e) {
                  StationsMod.LOGGER.error("Could not read node template {} ({})", new Object[]{id, file, e});
               }
            }
         );
      return templates;
   }

   protected void apply(Map<Identifier, SceneDefinition> loaded, ResourceManager manager, ProfilerFiller profiler) {
      this.scenes = Map.copyOf(loaded);
      MeshLibrary.INSTANCE.apply(this.preparedMeshes);
      if (this.preparedFx != null) {
         FxLibrary.apply(this.preparedFx);
      }

      MotionLibrary.apply(this.preparedMotions);
      DefaultColliders.clearCache();
      PlacedShape.clearCache();
      ItemShapes.clearCache();
      StationsMod.LOGGER
         .info(
            "Loaded {} Stations scenes, {} meshes, {} effects, {} particle styles",
            new Object[]{loaded.size(), this.preparedMeshes.size(), FxLibrary.effectCount(), FxLibrary.particleCount()}
         );
      ClientStations.get().onScenesReloaded();
   }

   public static Set<Identifier> modelsToLoad(ResourceManager manager) {
      Map<Identifier, SceneLibrary.Names> listed = new HashMap<>();
      manager.listResources("models/stations", path -> path.getPath().endsWith(".json"))
         .forEach((file, resource) -> listed.put(modelId(file), SceneLibrary.Names.of(file, resource)));
      Map<Identifier, Boolean> found = new HashMap<>();
      Set<Identifier> models = new HashSet<>();
      int absent = 0;

      for (Identifier model : listed.keySet()) {
         if (complete(model, listed, manager, found, new HashSet<>())) {
            models.add(model);
         } else {
            absent++;
            StationsMod.LOGGER.debug("Left out scene model {}: a texture or parent model it names is not installed", model);
         }
      }

      if (absent > 0) {
         StationsMod.LOGGER.info("Left out {} scene models whose textures or parent models are not installed", absent);
      }

      models.addAll(ClientRegistry.extraModels());
      return models;
   }

   private static Identifier modelId(Identifier file) {
      return Identifier.fromNamespaceAndPath(file.getNamespace(), file.getPath().substring("models/".length(), file.getPath().length() - ".json".length()));
   }

   private static boolean complete(
      Identifier model, Map<Identifier, SceneLibrary.Names> listed, ResourceManager manager, Map<Identifier, Boolean> found, Set<Identifier> seen
   ) {
      SceneLibrary.Names names = listed.get(model);
      if (names != null && seen.add(model)) {
         for (Identifier texture : names.textures()) {
            if (!found.computeIfAbsent(texture.withPath(path -> "textures/" + path + ".png"), file -> manager.getResource(file).isPresent())) {
               return false;
            }
         }

         for (Identifier parent : names.parents()) {
            boolean there = listed.containsKey(parent)
               ? complete(parent, listed, manager, found, seen)
               : parent.getPath().startsWith("builtin/")
                  || found.computeIfAbsent(parent.withPath(path -> "models/" + path + ".json"), file -> manager.getResource(file).isPresent());
            if (!there) {
               return false;
            }
         }

         return true;
      } else {
         return true;
      }
   }

   public List<Identifier> usedModels() {
      return this.scenes.values().stream().flatMap(scene -> {
         List<Identifier> ids = new ArrayList<>();
         scene.forEachNode(node -> {
            node.visual().flatMap(v -> v.model()).ifPresent(ids::add);
            node.control().flatMap(c -> c.base()).flatMap(v -> v.model()).ifPresent(ids::add);
         });
         return ids.stream();
      }).distinct().toList();
   }

   private record Names(Set<Identifier> textures, Set<Identifier> parents) {
      private static final SceneLibrary.Names UNREAD = new SceneLibrary.Names(Set.of(), Set.of());

      static SceneLibrary.Names of(Identifier file, Resource resource) {
         SceneLibrary.Names names = new SceneLibrary.Names(new HashSet<>(), new HashSet<>());

         try (Reader reader = resource.openAsReader()) {
            names.collect(JsonParser.parseReader(reader));
            return names;
         } catch (Exception e) {
            StationsMod.LOGGER.debug("Could not read scene model {} to see which mods it needs", file, e);
            return UNREAD;
         }
      }

      private void collect(JsonElement json) {
         if (json.isJsonArray()) {
            json.getAsJsonArray().forEach(this::collect);
         } else if (json.isJsonObject()) {
            for (Entry<String, JsonElement> entry : json.getAsJsonObject().entrySet()) {
               JsonElement value = entry.getValue();
               if (entry.getKey().equals("parent") && value.isJsonPrimitive()) {
                  Identifier parent = Identifier.tryParse(value.getAsString());
                  if (parent != null) {
                     this.parents.add(parent);
                  }
               } else if (entry.getKey().equals("textures") && value.isJsonObject()) {
                  for (Entry<String, JsonElement> texture : value.getAsJsonObject().entrySet()) {
                     String name = texture.getValue().isJsonPrimitive() ? texture.getValue().getAsString() : "#";
                     Identifier id = name.startsWith("#") ? null : Identifier.tryParse(name);
                     if (id != null) {
                        this.textures.add(id);
                     }
                  }
               } else {
                  this.collect(value);
               }
            }
         }
      }
   }
}
