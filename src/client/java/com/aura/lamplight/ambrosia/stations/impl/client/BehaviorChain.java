package com.aura.lamplight.ambrosia.stations.impl.client;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.client.MenuRefusal;
import com.aura.lamplight.ambrosia.stations.api.client.StationBehavior;
import com.aura.lamplight.ambrosia.stations.api.client.StationView;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.state.StationState;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

final class BehaviorChain implements StationBehavior {
   private static final Set<Class<?>> FAILED = ConcurrentHashMap.newKeySet();
   private final Identifier station;
   private final StationBehavior[] behaviors;

   BehaviorChain(Identifier station, StationBehavior[] behaviors) {
      this.station = station;
      this.behaviors = behaviors;
   }

   private void each(Consumer<StationBehavior> call) {
      for (StationBehavior behavior : this.behaviors) {
         try {
            call.accept(behavior);
         } catch (RuntimeException e) {
            this.failed(behavior, e);
         }
      }
   }

   private boolean first(Predicate<StationBehavior> call) {
      for (StationBehavior behavior : this.behaviors) {
         try {
            if (call.test(behavior)) {
               return true;
            }
         } catch (RuntimeException e) {
            this.failed(behavior, e);
         }
      }

      return false;
   }

   private void failed(StationBehavior behavior, RuntimeException e) {
      if (FAILED.add(behavior.getClass())) {
         StationsMod.LOGGER.error("Client code {} at station {} failed", new Object[]{behavior.getClass().getName(), this.station, e});
      }
   }

   @Override
   public void onSceneReady(StationView view) {
      this.each(behavior -> behavior.onSceneReady(view));
   }

   @Override
   public void onOpen(StationView view) {
      this.each(behavior -> behavior.onOpen(view));
   }

   @Override
   public void onClose(StationView view) {
      this.each(behavior -> behavior.onClose(view));
   }

   @Override
   public void tick(StationView view) {
      this.each(behavior -> behavior.tick(view));
   }

   @Override
   public boolean holdsBlock(StationView view) {
      return this.first(behavior -> behavior.holdsBlock(view));
   }

   @Override
   public void frame(StationView view, float deltaSeconds) {
      this.each(behavior -> behavior.frame(view, deltaSeconds));
   }

   @Override
   public void onStateChanged(StationView view, StationState.Changes changes) {
      this.each(behavior -> behavior.onStateChanged(view, changes));
   }

   @Override
   public void onEvent(StationView view, SceneEvent event) {
      this.each(behavior -> behavior.onEvent(view, event));
   }

   @Override
   public boolean onItemClick(StationView view, String node, ItemStack stack, int button, boolean shift) {
      return this.first(behavior -> behavior.onItemClick(view, node, stack, button, shift));
   }

   @Override
   public boolean onHandGrip(StationView view, InteractionHand hand, String node) {
      return this.first(behavior -> behavior.onHandGrip(view, hand, node));
   }

   @Override
   public boolean wantsHand(StationView view, InteractionHand hand) {
      return this.first(behavior -> behavior.wantsHand(view, hand));
   }

   @Override
   public boolean onHandLetGo(StationView view, InteractionHand hand, ItemStack stack) {
      return this.first(behavior -> behavior.onHandLetGo(view, hand, stack));
   }

   @Override
   public boolean onScroll(StationView view, String node, double amount) {
      return this.first(behavior -> behavior.onScroll(view, node, amount));
   }

   @Override
   public boolean onKey(StationView view, int keyCode, int scanCode, int modifiers) {
      return this.first(behavior -> behavior.onKey(view, keyCode, scanCode, modifiers));
   }

   @Override
   public boolean onChar(StationView view, char character, int modifiers) {
      return this.first(behavior -> behavior.onChar(view, character, modifiers));
   }

   @Override
   public boolean onInventoryShiftClick(StationView view, int slot, ItemStack stack) {
      return this.first(behavior -> behavior.onInventoryShiftClick(view, slot, stack));
   }

   @Override
   public boolean onInventoryClick(StationView view, int slot, ItemStack stack, int button, boolean shift) {
      return this.first(behavior -> behavior.onInventoryClick(view, slot, stack, button, shift));
   }

   @Override
   public void onEffect(StationView view, Identifier effect, String node, CompoundTag data) {
      this.each(behavior -> behavior.onEffect(view, effect, node, data));
   }

   @Override
   public void onMenuOpened(StationView view) {
      this.each(behavior -> behavior.onMenuOpened(view));
   }

   @Override
   public void onMenuRefused(StationView view, MenuRefusal why) {
      this.each(behavior -> behavior.onMenuRefused(view, why));
   }
}
