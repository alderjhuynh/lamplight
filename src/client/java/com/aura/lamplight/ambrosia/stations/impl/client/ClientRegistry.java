package com.aura.lamplight.ambrosia.stations.impl.client;

import com.aura.lamplight.ambrosia.stations.api.client.StationsParticles;
import com.aura.lamplight.ambrosia.stations.api.client.EffectHandler;
import com.aura.lamplight.ambrosia.stations.api.client.LiquidLook;
import com.aura.lamplight.ambrosia.stations.api.client.ParticleStyle;
import com.aura.lamplight.ambrosia.stations.api.client.StackSource;
import com.aura.lamplight.ambrosia.stations.api.client.StationBehavior;
import com.aura.lamplight.ambrosia.stations.api.client.puppet.ModelPuppet;
import com.aura.lamplight.ambrosia.stations.api.scene.SceneDefinition;
import com.aura.lamplight.ambrosia.stations.impl.client.fx.FxLibrary;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

public final class ClientRegistry {
   private static final Map<Identifier, StationBehavior.Factory> BEHAVIORS = new ConcurrentHashMap<>();
   private static final Map<Identifier, List<StationBehavior.Factory>> EXTRA_BEHAVIORS = new ConcurrentHashMap<>();
   private static final List<StationBehavior.Factory> EXTRA_FOR_ALL = new CopyOnWriteArrayList<>();
   private static final Map<Identifier, ModelPuppet.Factory> PUPPETS = new ConcurrentHashMap<>();
   private static final Map<Identifier, SceneDefinition> SCENES = new ConcurrentHashMap<>();
   private static final Set<Identifier> MODELS = ConcurrentHashMap.newKeySet();
   private static final Map<Identifier, EffectHandler> EFFECTS = new ConcurrentHashMap<>();
   private static final Map<Identifier, ParticleStyle> PARTICLES = new ConcurrentHashMap<>(StationsParticles.builtIn());
   private static final Map<Identifier, LiquidLook> LIQUIDS = new ConcurrentHashMap<>();
   private static final LiquidLook UNKNOWN_LIQUID = LiquidLook.of(-1331650400);
   private static final List<Predicate<Screen>> CHILD_SCREENS = new CopyOnWriteArrayList<>();
   private static final List<StackSource> STACK_SOURCES = new CopyOnWriteArrayList<>();

   private ClientRegistry() {
   }

   public static void addStackSource(StackSource source) {
      STACK_SOURCES.add(source);
   }

   public static List<StackSource> stackSources() {
      return STACK_SOURCES;
   }

   public static void registerChildScreen(Predicate<Screen> test) {
      CHILD_SCREENS.add(test);
   }

   public static boolean isChildScreen(Screen screen) {
      if (screen == null) {
         return false;
      }

      for (Predicate<Screen> test : CHILD_SCREENS) {
         try {
            if (test.test(screen)) {
               return true;
            }
         } catch (RuntimeException var4) {
         }
      }

      return false;
   }

   public static void registerParticle(Identifier id, ParticleStyle style) {
      if (PARTICLES.putIfAbsent(id, style) != null) {
         throw new IllegalStateException("Particle " + id + " is registered twice");
      }
   }

   public static void registerLiquid(Identifier id, LiquidLook look) {
      LIQUIDS.put(id, look);
   }

   public static ParticleStyle particle(Identifier id) {
      ParticleStyle file = FxLibrary.particle(id);
      return file != null ? file : PARTICLES.get(id);
   }

   public static LiquidLook liquid(Identifier id) {
      return id == null ? UNKNOWN_LIQUID : LIQUIDS.getOrDefault(id, UNKNOWN_LIQUID);
   }

   public static void registerBehavior(Identifier station, StationBehavior.Factory factory) {
      if (BEHAVIORS.putIfAbsent(station, factory) != null) {
         throw new IllegalStateException("Station " + station + " already has a behaviour");
      }
   }

   public static void addBehavior(Identifier station, StationBehavior.Factory factory) {
      if (station == null) {
         EXTRA_FOR_ALL.add(factory);
      } else {
         EXTRA_BEHAVIORS.computeIfAbsent(station, key -> new CopyOnWriteArrayList<>()).add(factory);
      }
   }

   public static List<StationBehavior.Factory> extraBehaviors(Identifier station) {
      List<StationBehavior.Factory> own = EXTRA_BEHAVIORS.get(station);
      if ((own == null || own.isEmpty()) && EXTRA_FOR_ALL.isEmpty()) {
         return List.of();
      }

      List<StationBehavior.Factory> all = new ArrayList<>();
      if (own != null) {
         all.addAll(own);
      }

      all.addAll(EXTRA_FOR_ALL);
      return all;
   }

   public static void registerScene(Identifier id, SceneDefinition scene) {
      SCENES.put(id, scene);
   }

   public static void registerModel(Identifier model) {
      MODELS.add(model);
   }

   public static void registerEffect(Identifier id, EffectHandler handler) {
      if (EFFECTS.putIfAbsent(id, handler) != null) {
         throw new IllegalStateException("Effect " + id + " is registered twice");
      }
   }

   public static Optional<StationBehavior.Factory> behavior(Identifier station) {
      return Optional.ofNullable(BEHAVIORS.get(station));
   }

   public static void registerPuppet(Identifier station, ModelPuppet.Factory factory) {
      if (PUPPETS.putIfAbsent(station, factory) != null) {
         throw new IllegalStateException("Station " + station + " already has a puppet");
      }
   }

   public static Optional<ModelPuppet.Factory> puppet(Identifier station) {
      return Optional.ofNullable(PUPPETS.get(station));
   }

   public static Optional<SceneDefinition> codeScene(Identifier id) {
      return Optional.ofNullable(SCENES.get(id));
   }

   public static Set<Identifier> extraModels() {
      return Set.copyOf(MODELS);
   }

   public static Optional<EffectHandler> effect(Identifier id) {
      return Optional.ofNullable(EFFECTS.get(id));
   }

   static {
      LIQUIDS.put(Identifier.withDefaultNamespace("water"), LiquidLook.of(-801147164));
      LIQUIDS.put(Identifier.withDefaultNamespace("lava"), new LiquidLook(-1, LiquidLook.LAVA_SPRITE, true));
      LIQUIDS.put(Identifier.withDefaultNamespace("milk"), LiquidLook.of(-252382744));
      PARTICLES.keySet()
         .forEach(id -> EFFECTS.put(id, (view, node, data) -> view.spawnParticles(id, node, data.getIntOr("count", 12), data.getIntOr("color", 0))));
   }
}
