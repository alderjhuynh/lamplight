package com.aura.lamplight.picturesque.tpcam.event;

import com.aura.lamplight.picturesque.tpcam.TpcamCommon;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputeCameraCouplingEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputeCameraDragEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputeCameraEntityTransparencyEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputeCameraSwayEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputePlayerAimStateEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputePlayerAttackStateEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputePlayerInteractionStateEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputePlayerPickStateEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputePlayerRideBoatStateEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputePlayerUseItemStateEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputeTargetCameraOffsetEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputeTemporaryFirstPersonStateEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ForceVanillaPlayerInputEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.PerspectiveChangedEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.SetupCameraRotationEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.TickEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputeCameraCouplingEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputeCameraDragEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputeCameraEntityTransparencyEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputeCameraSwayEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputePlayerAimStateEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputePlayerAttackStateEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputePlayerInteractionStateEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputePlayerPickStateEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputePlayerRideBoatStateEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputePlayerUseItemStateEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputeTargetCameraOffsetEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputeTemporaryFirstPersonStateEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ForceVanillaPlayerInputEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.PerspectiveChangedEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.SetupCameraRotationEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.TickEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.event.CancellableEvent;
import com.aura.lamplight.picturesque.tpcam.api.event.Event;
import com.aura.lamplight.picturesque.tpcam.api.event.IEventBus;
import com.aura.lamplight.picturesque.tpcam.plugin.PluginContainer;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class EventBus implements IEventBus {
   private final Map<Class<?>, HandlerList> handlerLists = new ConcurrentHashMap<>();
   private boolean isFrozen;
   private PluginContainer activePluginContainer;

   private EventBus() {
   }

   @Override
   public void register(int priority, ComputePlayerAimStateEventHandler handler) {
      this.registerHandler(priority, handler::handle, ComputePlayerAimStateEvent.class);
   }

   @Override
   public void register(int priority, ComputeCameraCouplingEventHandler handler) {
      this.registerHandler(priority, handler::handle, ComputeCameraCouplingEvent.class);
   }

   @Override
   public void register(int priority, ComputeCameraEntityTransparencyEventHandler handler) {
      this.registerHandler(priority, handler::handle, ComputeCameraEntityTransparencyEvent.class);
   }

   @Override
   public void register(int priority, ComputePlayerAttackStateEventHandler handler) {
      this.registerHandler(priority, handler::handle, ComputePlayerAttackStateEvent.class);
   }

   @Override
   public void register(int priority, ComputePlayerInteractionStateEventHandler handler) {
      this.registerHandler(priority, handler::handle, ComputePlayerInteractionStateEvent.class);
   }

   @Override
   public void register(int priority, ComputePlayerPickStateEventHandler handler) {
      this.registerHandler(priority, handler::handle, ComputePlayerPickStateEvent.class);
   }

   @Override
   public void register(int priority, ComputePlayerRideBoatStateEventHandler handler) {
      this.registerHandler(priority, handler::handle, ComputePlayerRideBoatStateEvent.class);
   }

   @Override
   public void register(int priority, ComputePlayerUseItemStateEventHandler handler) {
      this.registerHandler(priority, handler::handle, ComputePlayerUseItemStateEvent.class);
   }

   @Override
   public void register(int priority, ComputeTargetCameraOffsetEventHandler handler) {
      this.registerHandler(priority, handler::handle, ComputeTargetCameraOffsetEvent.class);
   }

   @Override
   public void register(int priority, ForceVanillaPlayerInputEventHandler handler) {
      this.registerHandler(priority, handler::handle, ForceVanillaPlayerInputEvent.class);
   }

   @Override
   public void register(int priority, SetupCameraRotationEventHandler handler) {
      this.registerHandler(priority, handler::handle, SetupCameraRotationEvent.class);
   }

   @Override
   public void register(int priority, ComputeTemporaryFirstPersonStateEventHandler handler) {
      this.registerHandler(priority, handler::handle, ComputeTemporaryFirstPersonStateEvent.class);
   }

   @Override
   public void register(int priority, ComputeCameraSwayEventHandler handler) {
      this.registerHandler(priority, handler::handle, ComputeCameraSwayEvent.class);
   }

   @Override
   public void register(int priority, ComputeCameraDragEventHandler handler) {
      this.registerHandler(priority, handler::handle, ComputeCameraDragEvent.class);
   }

   @Override
   public void register(int priority, PerspectiveChangedEventHandler handler) {
      this.registerHandler(priority, handler::handle, PerspectiveChangedEvent.class);
   }

   @Override
   public void register(int priority, TickEventHandler handler) {
      this.registerHandler(priority, handler::handle, TickEvent.class);
   }

   private <T extends Event> void registerHandler(int priority, Consumer<T> consumer, Class<T> eventType) {
      this.checkState();
      HandlerList handlerList = this.handlerLists.computeIfAbsent(eventType, type -> new HandlerList(CancellableEvent.class.isAssignableFrom((Class<?>)type)));
      handlerList.add(priority, event -> consumer.accept(eventType.cast(event)), this.activePluginContainer);
   }

   private void checkState() {
      if (this.isFrozen) {
         throw new IllegalStateException("Unable to register event handlers outside loading stage");
      }

      if (this.activePluginContainer == null) {
         throw new IllegalStateException("No active plugin instance");
      }
   }

   void setActivePluginContainer(PluginContainer container) {
      this.activePluginContainer = container;
   }

   EventBus freeze() {
      this.isFrozen = true;
      this.activePluginContainer = null;
      return this;
   }

   @Override
   public <T extends Event> T fire(T event) {
      HandlerList handlerList = this.handlerLists.get(event.getClass());
      if (handlerList == null) {
         return event;
      }

      for (EventHandler handler : handlerList.getListeners()) {
         try {
            handler.handle(event);
            if (handlerList.isEventCancellable() && ((CancellableEvent)event).isCancelled()) {
               return event;
            }
         } catch (Throwable t) {
            throw createException(handler.plugin(), t);
         }
      }

      return event;
   }

   public static EventBus create(List<PluginContainer> plugins) {
      EventBus eventBus = new EventBus();

      for (PluginContainer plugin : plugins) {
         try {
            eventBus.setActivePluginContainer(plugin);
            plugin.instance().register(eventBus);
         } catch (Throwable throwable) {
            TpcamCommon.LOGGER.error("Failed to register event handlers for plugin provided by {} ({})", plugin.modName(), plugin.modId(), throwable);
         }
      }

      return eventBus.freeze();
   }

   private static RuntimeException createException(PluginContainer plugin, Throwable throwable) {
      return new RuntimeException(
         "Shoulder Surfing Reloaded encountered an unexpected error while trying to execute an event handler provided by "
            + plugin.modName()
            + " ("
            + plugin.modId()
            + "). Please report this crash to the respective authors.",
         throwable
      );
   }
}
