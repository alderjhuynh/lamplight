package com.aura.lamplight.ambrosia.stations.impl.client.fx;

import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.scene.SceneDefinition;
import com.aura.lamplight.ambrosia.stations.api.scene.fx.EffectDefinition;
import com.aura.lamplight.ambrosia.stations.api.scene.fx.Reaction;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import org.joml.Vector3fc;

public final class Reactions {
   public static final Reactions NONE = new Reactions(new EnumMap<>(Reaction.On.class), Map.of());
   private final Map<Reaction.On, Reactions.Entry[]> byEvent;
   private final Map<String, String> controlNodes;

   private Reactions(Map<Reaction.On, Reactions.Entry[]> byEvent, Map<String, String> controlNodes) {
      this.byEvent = byEvent;
      this.controlNodes = controlNodes;
   }

   public static Reactions of(SceneDefinition scene) {
      List<Reaction> reactions = scene.feedback().reactions();
      if (reactions.isEmpty()) {
         return NONE;
      }

      Map<Reaction.On, List<Reactions.Entry>> sorted = new EnumMap<>(Reaction.On.class);

      for (Reaction reaction : reactions) {
         sorted.computeIfAbsent(reaction.on(), on -> new ArrayList<>()).add(new Reactions.Entry(reaction));
      }

      Map<Reaction.On, Reactions.Entry[]> byEvent = new EnumMap<>(Reaction.On.class);
      sorted.forEach((on, entries) -> byEvent.put(on, entries.toArray(new Reactions.Entry[0])));
      Map<String, String> controlNodes = new HashMap<>();
      scene.forEachNode(node -> node.control().ifPresent(control -> controlNodes.putIfAbsent(control.control(), node.id())));
      return new Reactions(byEvent, controlNodes);
   }

   public boolean isEmpty() {
      return this.byEvent.isEmpty();
   }

   public boolean wants(Reaction.On on) {
      return this.byEvent.containsKey(on);
   }

   public void handle(ClientStation station, SceneEvent event) {
      if (!this.byEvent.isEmpty()) {
         if (event instanceof SceneEvent.Click click) {
            this.fire(station, Reaction.On.CLICK, click.node(), null, 0.0F, null);
         } else if (event instanceof SceneEvent.Grab grab) {
            this.fire(station, Reaction.On.GRAB, grab.node(), null, 0.0F, null);
         } else if (event instanceof SceneEvent.Release release) {
            this.fire(station, Reaction.On.RELEASE, release.node(), release.target(), 0.0F, null);
         } else if (event instanceof SceneEvent.Contact contact) {
            this.fire(station, contact.touching() ? Reaction.On.CONTACT : Reaction.On.CONTACT_END, contact.node(), contact.other(), contact.speed(), null);
         } else if (event instanceof SceneEvent.Pour pour) {
            this.fire(station, pour.pouring() ? Reaction.On.POUR : Reaction.On.POUR_END, pour.node(), pour.target(), 0.0F, null);
         } else if (event instanceof SceneEvent.ControlMoved moved) {
            this.fire(station, Reaction.On.CONTROL, this.controlNodes.getOrDefault(moved.control(), moved.control()), null, 0.0F, null);
         } else if (event instanceof SceneEvent.ButtonPressed pressed) {
            this.fire(station, Reaction.On.BUTTON, this.controlNodes.getOrDefault(pressed.control(), pressed.control()), null, 0.0F, null);
         }
      }
   }

   public void fire(ClientStation station, Reaction.On on, String node, String other, float speed, Vector3fc point) {
      this.fire(station, on, node, null, other, null, speed, point);
   }

   public void fire(ClientStation station, Reaction.On on, String node, String nodeSlot, String other, String otherSlot, float speed, Vector3fc point) {
      Reactions.Entry[] entries = this.byEvent.get(on);
      if (entries != null) {
         float now = station.age();

         for (Reactions.Entry entry : entries) {
            Reaction reaction = entry.reaction;
            if (!(now < entry.readyAt)
               && !(speed < reaction.minSpeed())
               && (!reaction.node().isPresent() || reaction.node().get().equals(node) || reaction.node().get().equals(nodeSlot))
               && (!reaction.other().isPresent() || reaction.other().get().equals(other) || reaction.other().get().equals(otherSlot))
               && (!reaction.mark().isPresent() || Exposure.marks(station, other).contains(reaction.mark().get()))) {
               entry.readyAt = now + reaction.cooldown();
               CompoundTag data = EffectPlayer.data(other, point, speed);
               String at = node != null ? node : other;
               if (entry.steps != null) {
                  station.playSteps(entry.steps, at, data);
               } else {
                  Identifier effect = reaction.effect().orElseThrow();
                  if (reaction.shared()) {
                     station.shareEffect(effect, at, data);
                  } else {
                     station.playLook(effect, at, data);
                  }
               }
            }
         }
      }
   }

   private static final class Entry {
      final Reaction reaction;
      final EffectDefinition steps;
      float readyAt;

      Entry(Reaction reaction) {
         this.reaction = reaction;
         this.steps = reaction.steps().isEmpty() ? null : new EffectDefinition(reaction.steps());
      }
   }
}
