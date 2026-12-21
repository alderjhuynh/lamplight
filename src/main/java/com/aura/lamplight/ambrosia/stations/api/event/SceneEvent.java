package com.aura.lamplight.ambrosia.stations.api.event;

import com.aura.lamplight.ambrosia.stations.api.state.SlotRef;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus.Experimental;
import org.joml.Vector3fc;

public sealed interface SceneEvent
   permits SceneEvent.Hover,
   SceneEvent.Click,
   SceneEvent.Stroke,
   SceneEvent.Grab,
   SceneEvent.Release,
   SceneEvent.Contact,
   SceneEvent.Pour,
   SceneEvent.InventoryDrawer,
   SceneEvent.Glance,
   SceneEvent.ControlMoved,
   SceneEvent.ButtonPressed,
   SceneEvent.Impact,
   SceneEvent.Landed,
   SceneEvent.FellOff,
   SceneEvent.StreamLanded,
   SceneEvent.Submerge,
   SceneEvent.ItemContact,
   SceneEvent.Exposed,
   SceneEvent.Shake {
   record ButtonPressed(String control) implements SceneEvent {
   }

   record Click(String node, int button) implements SceneEvent {
   }

   record Contact(String node, String other, boolean touching, float speed) implements SceneEvent {
   }

   record ControlMoved(String control, float value) implements SceneEvent {
   }

   @Experimental
   record Exposed(String node, Identifier mark, String source, boolean exposed) implements SceneEvent {
   }

   @Experimental
   record FellOff(SlotRef slot) implements SceneEvent {
   }

   record Glance(String glance, boolean looking) implements SceneEvent {
   }

   record Grab(String node) implements SceneEvent {
   }

   record Hover(String node) implements SceneEvent {
   }

   @Experimental
   record Impact(SlotRef slot, SlotRef other, float speed, float mass, Vector3fc point) implements SceneEvent {
   }

   record InventoryDrawer(boolean open) implements SceneEvent {
   }

   @Experimental
   record ItemContact(ItemStack stack, String other, boolean touching, float speed) implements SceneEvent {
   }

   @Experimental
   record Landed(SlotRef slot, SlotRef on, float speed, float mass, boolean flat) implements SceneEvent {
   }

   record Pour(String node, String target, boolean pouring) implements SceneEvent {
   }

   record Release(String node, String target) implements SceneEvent {
   }

   record Shake(String node, float length, float speed) implements SceneEvent {
   }

   @Experimental
   record StreamLanded(String source, String target, Vector3fc point, int color) implements SceneEvent {
   }

   record Stroke(String node, SceneEvent.Stroke.Phase phase, int button, Vector3fc point) implements SceneEvent {
      public enum Phase {
         HOVER,
         START,
         MOVE,
         END;
      }
   }

   @Experimental
   record Submerge(String node, String tank, boolean under, float depth) implements SceneEvent {
   }
}
