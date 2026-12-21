package com.aura.lamplight.ambrosia.stations.impl.scene;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DataResult;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map.Entry;
import java.util.function.Function;
import net.minecraft.resources.Identifier;

public final class NodeTemplates {
   public static final String KEY = "template";
   public static final String DIR = "stations/nodes";
   private static final int MAX_DEPTH = 8;
   public static final String REPEAT = "repeat";
   private static final int MAX_REPEAT = 1024;

   private NodeTemplates() {
   }

   public static DataResult<JsonElement> expand(JsonElement scene, Function<Identifier, JsonObject> templates) {
      if (!scene.isJsonObject()) {
         return DataResult.success(scene);
      }

      try {
         JsonObject copy = scene.getAsJsonObject().deepCopy();
         expandList(copy, "nodes", templates);
         return DataResult.success(copy);
      } catch (NodeTemplates.TemplateException e) {
         return DataResult.error(e::getMessage);
      }
   }

   public static JsonObject merge(JsonObject base, JsonObject over) {
      JsonObject result = base.deepCopy();

      for (Entry<String, JsonElement> entry : over.entrySet()) {
         JsonElement value = entry.getValue();
         JsonElement current = result.get(entry.getKey());
         if (value.isJsonNull()) {
            result.remove(entry.getKey());
         } else if (value.isJsonObject() && current != null && current.isJsonObject()) {
            result.add(entry.getKey(), merge(current.getAsJsonObject(), value.getAsJsonObject()));
         } else {
            result.add(entry.getKey(), value.deepCopy());
         }
      }

      return result;
   }

   private static void expandList(JsonObject owner, String key, Function<Identifier, JsonObject> templates) throws NodeTemplates.TemplateException {
      JsonElement list = owner.get(key);
      if (list != null && list.isJsonArray()) {
         JsonArray expanded = new JsonArray();

         for (JsonElement node : list.getAsJsonArray()) {
            if (!node.isJsonObject()) {
               expanded.add(node);
            } else {
               JsonObject result = expandNode(node.getAsJsonObject(), templates, new ArrayDeque<>());
               if (result.has("repeat")) {
                  repeat(result, expanded);
               } else {
                  expanded.add(result);
               }
            }
         }

         owner.add(key, expanded);
      }
   }

   private static void repeat(JsonObject node, JsonArray into) throws NodeTemplates.TemplateException {
      String where = node.has("id") ? "node " + node.get("id") : "a node";
      if (node.has("id") && node.get("repeat").isJsonObject()) {
         JsonObject spec = node.getAsJsonObject("repeat");

         for (String field : spec.keySet()) {
            if (!field.equals("count") && !field.equals("step")) {
               throw new NodeTemplates.TemplateException(where + ": \"repeat\" has an unknown field \"" + field + "\"; it takes count and step");
            }
         }

         float[] count = vector(spec.get("count"), where);
         float[] step = vector(spec.get("step"), where);
         float[] start = node.has("pos") ? vector(node.get("pos"), where) : new float[3];
         int nx = (int)count[0];
         int ny = (int)count[1];
         int nz = (int)count[2];
         if (nx >= 1 && ny >= 1 && nz >= 1 && (long)nx * ny * nz <= 1024L) {
            int index = 0;

            for (int z = 0; z < nz; z++) {
               for (int y = 0; y < ny; y++) {
                  for (int x = 0; x < nx; x++) {
                     JsonObject copy = node.deepCopy();
                     copy.remove("repeat");
                     JsonArray pos = new JsonArray();
                     pos.add(start[0] + x * step[0]);
                     pos.add(start[1] + y * step[1]);
                     pos.add(start[2] + z * step[2]);
                     copy.add("pos", pos);
                     suffix(copy, "_" + index++);
                     into.add(copy);
                  }
               }
            }
         } else {
            throw new NodeTemplates.TemplateException(where + ": \"repeat\" counts must be at least 1, 1024 nodes at most");
         }
      } else {
         throw new NodeTemplates.TemplateException(where + ": \"repeat\" needs an id and {\"count\": [x, y, z], \"step\": [x, y, z]}");
      }
   }

   private static void suffix(JsonObject node, String ending) {
      if (node.has("id")) {
         node.addProperty("id", node.get("id").getAsString() + ending);
      }

      if (node.has("children") && node.get("children").isJsonArray()) {
         for (JsonElement child : node.getAsJsonArray("children")) {
            if (child.isJsonObject()) {
               suffix(child.getAsJsonObject(), ending);
            }
         }
      }
   }

   private static float[] vector(JsonElement value, String where) throws NodeTemplates.TemplateException {
      if (value != null && value.isJsonArray() && value.getAsJsonArray().size() == 3) {
         float[] result = new float[3];

         for (int i = 0; i < 3; i++) {
            result[i] = value.getAsJsonArray().get(i).getAsFloat();
         }

         return result;
      } else {
         throw new NodeTemplates.TemplateException(where + ": expected [x, y, z] in \"repeat\" or \"pos\"");
      }
   }

   private static JsonObject expandNode(JsonObject node, Function<Identifier, JsonObject> templates, Deque<Identifier> chain) throws NodeTemplates.TemplateException {
      JsonElement reference = node.get("template");
      JsonObject result;
      if (reference != null) {
         String where = node.has("id") ? "node " + node.get("id") : "a template";
         if (!reference.isJsonPrimitive() || !reference.getAsJsonPrimitive().isString()) {
            throw new NodeTemplates.TemplateException(where + ": \"template\" must be a template id like \"lamplight:control/knob\"");
         }

         Identifier id = Identifier.tryParse(reference.getAsString());
         if (id == null) {
            throw new NodeTemplates.TemplateException(where + ": not a template id: " + reference.getAsString());
         }

         if (chain.contains(id) || chain.size() >= 8) {
            throw new NodeTemplates.TemplateException(where + ": template " + id + " starts from itself (" + chain + ")");
         }

         JsonObject template = templates.apply(id);
         if (template == null) {
            throw new NodeTemplates.TemplateException(
               where + ": no node template " + id + " (assets/" + id.getNamespace() + "/stations/nodes/" + id.getPath() + ".json)"
            );
         }

         if (template.has("id")) {
            throw new NodeTemplates.TemplateException("Node template " + id + " must not have an \"id\": the scene's node gives it");
         }

         chain.push(id);
         JsonObject base = expandNode(template, templates, chain);
         chain.pop();
         JsonObject own = node.deepCopy();
         own.remove("template");
         result = merge(base, own);
      } else {
         result = node.deepCopy();
      }

      expandList(result, "children", templates);
      return result;
   }

   private static final class TemplateException extends Exception {
      TemplateException(String message) {
         super(message, null, false, false);
      }
   }
}
