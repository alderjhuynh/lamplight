package com.aura.lamplight.picturesque.tpcam.event;

import com.aura.lamplight.picturesque.tpcam.api.event.Event;
import com.aura.lamplight.picturesque.tpcam.plugin.PluginContainer;
import java.util.function.Consumer;

record EventHandler(int priority, int index, PluginContainer plugin, Consumer<Event> consumer) {
   void handle(Event event) {
      this.consumer.accept(event);
   }
}
