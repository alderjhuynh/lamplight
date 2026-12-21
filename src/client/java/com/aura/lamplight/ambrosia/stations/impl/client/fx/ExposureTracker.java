package com.aura.lamplight.ambrosia.stations.impl.client.fx;

import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.scene.fx.Reaction;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.resources.Identifier;

public final class ExposureTracker {
   private final String node;
   private final Map<Identifier, Set<String>> sources = new LinkedHashMap<>();

   public ExposureTracker(String node) {
      this.node = node;
   }

   public void touch(ClientStation station, String source) {
      for (Identifier mark : Exposure.marks(station, source)) {
         Set<String> touched = this.sources.computeIfAbsent(mark, key -> new LinkedHashSet<>());
         if (touched.isEmpty()) {
            this.tell(station, mark, source, true);
         }

         touched.add(source);
      }
   }

   public void leave(ClientStation station, String source) {
      List<Identifier> ended = new ArrayList<>();
      Iterator<Entry<Identifier, Set<String>>> iterator = this.sources.entrySet().iterator();

      while (iterator.hasNext()) {
         Entry<Identifier, Set<String>> entry = iterator.next();
         if (entry.getValue().remove(source) && entry.getValue().isEmpty()) {
            iterator.remove();
            ended.add(entry.getKey());
         }
      }

      for (Identifier mark : ended) {
         this.tell(station, mark, source, false);
      }
   }

   public void clear(ClientStation station) {
      if (!this.sources.isEmpty()) {
         List<Entry<Identifier, Set<String>>> open = new ArrayList<>(this.sources.entrySet());
         this.sources.clear();

         for (Entry<Identifier, Set<String>> entry : open) {
            String last = null;

            for (String source : entry.getValue()) {
               last = source;
            }

            this.tell(station, entry.getKey(), last, false);
         }
      }
   }

   private void tell(ClientStation station, Identifier mark, String source, boolean exposed) {
      station.onEvent(
         new SceneEvent.Exposed(this.node, mark, source, exposed),
         exposed ? Reaction.On.EXPOSED : Reaction.On.UNEXPOSED,
         this.node,
         null,
         source,
         null,
         0.0F,
         null
      );
   }
}
