package com.aura.lamplight.ambrosia.stations.impl.client.motion;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerKey;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.joml.Vector3f;

public final class MotionClip {
   private static final Map<String, Float> TRACKS = Map.ofEntries(
      Map.entry("hand.reach", 0.0F),
      Map.entry("hand.raise", 1.0F),
      Map.entry("hand.stow", 1.0F),
      Map.entry("hand.hold", 0.0F),
      Map.entry("hand.x", 0.0F),
      Map.entry("hand.y", 0.0F),
      Map.entry("hand.z", 0.0F),
      Map.entry("hand.roll", 0.0F),
      Map.entry("hand.elbow", 0.0F),
      Map.entry("target.move", 0.0F),
      Map.entry("thing.shown", 1.0F),
      Map.entry("thing.reach", 0.0F),
      Map.entry("thing.out", 0.0F),
      Map.entry("thing.pitch", 0.0F),
      Map.entry("thing.yaw", 0.0F),
      Map.entry("thing.roll", 0.0F),
      Map.entry("thing.size", 1.0F),
      Map.entry("grip.x", 0.0F),
      Map.entry("grip.y", 0.0F),
      Map.entry("grip.z", 0.0F),
      Map.entry("camera.pitch", 0.0F),
      Map.entry("camera.yaw", 0.0F),
      Map.entry("camera.roll", 0.0F),
      Map.entry("camera.forward", 0.0F),
      Map.entry("camera.up", 0.0F),
      Map.entry("camera.look", 0.0F),
      Map.entry("body.reach", 0.0F),
      Map.entry("body.weight", 0.0F),
      Map.entry("body.lean", 0.0F),
      Map.entry("body.twist", 0.0F),
      Map.entry("body.step", 0.0F),
      Map.entry("body.aim", 0.0F),
      Map.entry("body.other", 0.0F),
      Map.entry("body.head", 0.0F),
      Map.entry("body.up", 0.0F),
      Map.entry("body.held", 1.0F)
   );
   private static final String FLOW = "flow";
   private final float seconds;
   private final Map<String, Float> marks;
   private final Map<String, MotionClip.Track> tracks;

   private MotionClip(float seconds, Map<String, Float> marks, Map<String, MotionClip.Track> tracks) {
      this.seconds = seconds;
      this.marks = marks;
      this.tracks = tracks;
   }

   static MotionClip parse(JsonObject json) {
      for (String key : json.keySet()) {
         if (!Set.of("seconds", "marks", "tracks").contains(key)) {
            throw new JsonParseException("no field \"" + key + "\"");
         }
      }

      float seconds = json.get("seconds").getAsFloat();
      Map<String, Float> marks = new HashMap<>();
      if (json.has("marks")) {
         json.getAsJsonObject("marks").entrySet().forEach(mark -> marks.put((String)mark.getKey(), ((JsonElement)mark.getValue()).getAsFloat()));
      }

      Map<String, MotionClip.Track> tracks = new HashMap<>();
      json.getAsJsonObject("tracks").entrySet().forEach(entry -> {
         if (!TRACKS.containsKey(entry.getKey())) {
            throw new JsonParseException("no track \"" + (String)entry.getKey() + "\"; there are " + TRACKS.keySet().stream().sorted().toList());
         }

         tracks.put((String)entry.getKey(), MotionClip.Track.parse((String)entry.getKey(), ((JsonElement)entry.getValue()).getAsJsonArray()));
      });
      return new MotionClip(seconds, Map.copyOf(marks), Map.copyOf(tracks));
   }

   float seconds() {
      return this.seconds;
   }

   float mark(String name) {
      return this.marks.getOrDefault(name, this.seconds);
   }

   float at(String track, float time) {
      MotionClip.Track keys = this.tracks.get(track);
      return keys == null ? TRACKS.get(track) : keys.at(time);
   }

   private record Track(float[] times, float[] values, float[] slopes, PlayerKey[] eases) {
      static MotionClip.Track parse(String name, JsonArray keys) {
         int count = keys.size();
         if (count == 0) {
            throw new JsonParseException("track \"" + name + "\" has no keys");
         }

         float[] times = new float[count];
         float[] values = new float[count];
         PlayerKey[] eases = new PlayerKey[count];
         List<JsonElement> list = new ArrayList<>(keys.asList());

         for (int i = 0; i < count; i++) {
            JsonArray key = list.get(i).getAsJsonArray();
            times[i] = key.get(0).getAsFloat();
            values[i] = key.get(1).getAsFloat();
            String ease = key.size() > 2 ? key.get(2).getAsString() : "flow";
            if (!ease.equals("flow")) {
               if (!PlayerKey.EASES.contains(ease)) {
                  throw new JsonParseException("track \"" + name + "\": no ease \"" + ease + "\"; there are " + PlayerKey.EASES + " and flow");
               }

               eases[i] = new PlayerKey(0.0F, Optional.empty(), new Vector3f(), ease);
            }

            if (i > 0 && times[i] <= times[i - 1]) {
               throw new JsonParseException("track \"" + name + "\": its keys are not in the order of time");
            }
         }

         return new MotionClip.Track(times, values, slopes(times, values), eases);
      }

      private static float[] slopes(float[] times, float[] values) {
         float[] slopes = new float[times.length];

         for (int i = 1; i < times.length - 1; i++) {
            float before = (values[i] - values[i - 1]) / (times[i] - times[i - 1]);
            float after = (values[i + 1] - values[i]) / (times[i + 1] - times[i]);
            slopes[i] = before * after <= 0.0F ? 0.0F : 2.0F * before * after / (before + after);
         }

         return slopes;
      }

      float at(float time) {
         int last = this.times.length - 1;
         if (time <= this.times[0]) {
            return this.values[0];
         }

         if (time >= this.times[last]) {
            return this.values[last];
         }

         int i = 1;

         while (this.times[i] < time) {
            i++;
         }

         float span = this.times[i] - this.times[i - 1];
         float t = (time - this.times[i - 1]) / span;
         if (this.eases[i] != null) {
            return this.values[i - 1] + (this.values[i] - this.values[i - 1]) * this.eases[i].eased(t);
         }

         float t2 = t * t;
         float t3 = t2 * t;
         return (2.0F * t3 - 3.0F * t2 + 1.0F) * this.values[i - 1]
            + (t3 - 2.0F * t2 + t) * span * this.slopes[i - 1]
            + (3.0F * t2 - 2.0F * t3) * this.values[i]
            + (t3 - t2) * span * this.slopes[i];
      }
   }
}
