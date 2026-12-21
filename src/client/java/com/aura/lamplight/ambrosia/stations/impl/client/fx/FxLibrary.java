package com.aura.lamplight.ambrosia.stations.impl.client.fx;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.client.ParticleStyle;
import com.aura.lamplight.ambrosia.stations.api.scene.Visual;
import com.aura.lamplight.ambrosia.stations.api.scene.fx.EffectDefinition;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.io.Reader;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.stream.IntStream;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

public final class FxLibrary {
   private static final String EFFECT_DIR = "stations/effects";
   private static final String PARTICLE_DIR = "stations/particles";
   private static final Codec<List<Identifier>> SPRITES = Codec.either(Identifier.CODEC.listOf(), FxLibrary.Frames.CODEC).comapFlatMap(either -> {
      List<Identifier> sprites = (List<Identifier>)either.map(list -> list, FxLibrary.Frames::sprites);
      return sprites.isEmpty() ? DataResult.error(() -> "A particle style needs at least one sprite") : DataResult.success(sprites);
   }, Either::left);
   private static final ParticleStyle DEFAULTS = ParticleStyle.builder(Identifier.fromNamespaceAndPath("minecraft", "generic_0")).build();
   public static final Codec<ParticleStyle> PARTICLE_CODEC = StrictCodecs.<ParticleStyle>record(
      instance -> instance.group(
            SPRITES.fieldOf("sprites").forGetter(ParticleStyle::sprites),
            StrictCodecs.optional(Visual.COLOR, "color", DEFAULTS.color()).forGetter(ParticleStyle::color),
            StrictCodecs.optional(StrictCodecs.RANGE, "size", DEFAULTS.size()).forGetter(ParticleStyle::size),
            StrictCodecs.optional(StrictCodecs.RANGE, "life", DEFAULTS.life()).forGetter(ParticleStyle::life),
            StrictCodecs.optional(Codec.FLOAT, "gravity", DEFAULTS.gravity()).forGetter(ParticleStyle::gravity),
            StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "drag", DEFAULTS.drag()).forGetter(ParticleStyle::drag),
            StrictCodecs.optional(Codec.BOOL, "emissive", false).forGetter(ParticleStyle::emissive),
            StrictCodecs.optional(Codec.BOOL, "stretch", false).forGetter(ParticleStyle::stretch),
            StrictCodecs.optional(Codec.floatRange(0.0F, 20.0F), "grow", 1.0F).forGetter(ParticleStyle::grow),
            StrictCodecs.optional(Codec.BOOL, "fade", true).forGetter(ParticleStyle::fade),
            StrictCodecs.optional(Codec.floatRange(0.0F, 16.0F), "wobble", 0.0F).forGetter(ParticleStyle::wobble),
            StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "fade_in", 0.0F).forGetter(ParticleStyle::fadeIn),
            StrictCodecs.optional(Identifier.CODEC, "surface").forGetter(style -> Optional.ofNullable(style.surface()))
         )
         .apply(
            instance,
            (sprites, color, size, life, gravity, drag, emissive, stretch, grow, fade, wobble, fadeIn, surface) -> new ParticleStyle(
               sprites, color, size, life, gravity, drag, emissive, stretch, grow, fade, wobble, fadeIn, (Identifier)surface.orElse(null)
            )
         )
   );
   private static volatile Map<Identifier, EffectDefinition> effects = Map.of();
   private static volatile Map<Identifier, ParticleStyle> particles = Map.of();

   private FxLibrary() {
   }

   public static FxLibrary.Prepared load(ResourceManager manager) {
      Map<Identifier, EffectDefinition> loadedEffects = new HashMap<>();
      Map<Identifier, ParticleStyle> loadedParticles = new HashMap<>();
      read(manager, "stations/effects", EffectDefinition.CODEC, "Effect", loadedEffects::put);
      read(manager, "stations/particles", PARTICLE_CODEC, "Particle style", loadedParticles::put);
      return new FxLibrary.Prepared(Map.copyOf(loadedEffects), Map.copyOf(loadedParticles));
   }

   private static <T> void read(ResourceManager manager, String dir, Codec<T> codec, String what, BiConsumer<Identifier, T> sink) {
      Map<Identifier, Resource> files = manager.listResources(dir, path -> path.getPath().endsWith(".json"));
      files.forEach(
         (file, resource) -> {
            Identifier id = Identifier.fromNamespaceAndPath(
               file.getNamespace(), file.getPath().substring(dir.length() + 1, file.getPath().length() - ".json".length())
            );

            try (Reader reader = resource.openAsReader()) {
               JsonElement json = JsonParser.parseReader(reader);
               DataResult<T> result = codec.parse(JsonOps.INSTANCE, json);
               result.resultOrPartial(error -> StationsMod.LOGGER.error("{} {} ({}) is broken: {}", new Object[]{what, id, file, error}))
                  .filter(value -> result.error().isEmpty())
                  .ifPresent(value -> sink.accept(id, (T)value));
            } catch (Exception e) {
               StationsMod.LOGGER.error("Could not read {} {} ({})", new Object[]{what.toLowerCase(Locale.ROOT), id, file, e});
            }
         }
      );
   }

   public static void apply(FxLibrary.Prepared prepared) {
      effects = prepared.effects();
      particles = prepared.particles();
   }

   public static EffectDefinition effect(Identifier id) {
      return effects.get(id);
   }

   public static ParticleStyle particle(Identifier id) {
      return particles.get(id);
   }

   public static int effectCount() {
      return effects.size();
   }

   public static int particleCount() {
      return particles.size();
   }

   private record Frames(Identifier base, int count) {
      static final Codec<FxLibrary.Frames> CODEC = StrictCodecs.<FxLibrary.Frames>record(
         instance -> instance.group(
               Identifier.CODEC.fieldOf("base").forGetter(FxLibrary.Frames::base), Codec.intRange(1, 64).fieldOf("count").forGetter(FxLibrary.Frames::count)
            )
            .apply(instance, FxLibrary.Frames::new)
      );

      List<Identifier> sprites() {
         return IntStream.range(0, this.count).mapToObj(i -> Identifier.fromNamespaceAndPath(this.base.getNamespace(), this.base.getPath() + "_" + i)).toList();
      }
   }

   public record Prepared(Map<Identifier, EffectDefinition> effects, Map<Identifier, ParticleStyle> particles) {
   }
}
