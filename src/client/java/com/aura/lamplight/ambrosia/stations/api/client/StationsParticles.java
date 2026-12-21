package com.aura.lamplight.ambrosia.stations.api.client;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.resources.Identifier;

public final class StationsParticles {
   public static final Identifier SPARK = StationsMod.id("spark");
   public static final Identifier BUBBLE = StationsMod.id("bubble");
   public static final Identifier BUBBLE_POP = StationsMod.id("bubble_pop");
   public static final Identifier DROPLET = StationsMod.id("droplet");
   public static final Identifier SPLASH = StationsMod.id("splash");
   public static final Identifier STEAM = StationsMod.id("steam");
   public static final Identifier SMOKE = StationsMod.id("smoke");
   public static final Identifier GLINT = StationsMod.id("glint");
   public static final Identifier DUST = StationsMod.id("dust");
   public static final Identifier FLAME = StationsMod.id("flame");

   private StationsParticles() {
   }

   private static List<Identifier> steamFrames() {
      return IntStream.range(0, 12).mapToObj(i -> StationsMod.id("steam_" + i)).toList();
   }

   public static Map<Identifier, ParticleStyle> builtIn() {
      Map<Identifier, ParticleStyle> styles = new LinkedHashMap<>();
      styles.put(
         SPARK,
         new ParticleStyle(
            ParticleStyle.frames("spark", 8), -14224, new float[]{0.5F, 0.8F}, new float[]{0.25F, 0.6F}, 60.0F, 0.6F, true, true, 0.3F, true, 0.0F
         )
      );
      Identifier bubble = StationsMod.id("bubble");
      styles.put(
         BUBBLE,
         ParticleStyle.builder(bubble)
            .color(-570425345)
            .size(0.55F, 0.95F)
            .life(0.6F, 1.4F)
            .gravity(-6.0F)
            .drag(0.8F)
            .wobble(0.4F)
            .pop()
            .surface(BUBBLE_POP)
            .build()
      );
      List<Identifier> popping = new ArrayList<>(List.of(bubble, bubble, bubble, bubble, bubble));

      for (int i = 0; i < 5; i++) {
         popping.add(StationsMod.id("bubble_pop_" + i));
      }

      styles.put(BUBBLE_POP, ParticleStyle.builder(popping).color(-570425345).size(0.8F, 1.3F).life(0.45F, 0.85F).drag(1.0F).grow(1.3F).pop().build());
      styles.put(
         DROPLET,
         ParticleStyle.builder(Identifier.withDefaultNamespace("drip_fall"))
            .color(-12618012)
            .size(0.9F, 1.4F)
            .life(0.5F, 0.9F)
            .gravity(60.0F)
            .drag(0.1F)
            .stretch()
            .pop()
            .build()
      );
      List<Identifier> splash = IntStream.range(0, 4).mapToObj(i -> StationsMod.id("splash_" + i)).toList();
      styles.put(SPLASH, new ParticleStyle(splash, -12618012, new float[]{1.6F, 3.0F}, new float[]{0.5F, 0.9F}, 40.0F, 0.3F, false, false, 1.0F, false, 0.0F));
      styles.put(
         STEAM,
         ParticleStyle.builder(steamFrames())
            .color(1358954495)
            .size(0.6F, 1.0F)
            .life(1.0F, 1.7F)
            .gravity(-3.0F)
            .drag(0.7F)
            .grow(2.0F)
            .wobble(0.5F)
            .fadeIn(0.45F)
            .emissive()
            .build()
      );
      styles.put(
         SMOKE,
         new ParticleStyle(
            ParticleStyle.frames("big_smoke", 12), -869257168, new float[]{0.8F, 1.3F}, new float[]{1.5F, 2.5F}, -3.0F, 0.9F, false, false, 2.5F, true, 0.5F
         )
      );
      styles.put(
         GLINT,
         ParticleStyle.builder(
               List.of(
                  Identifier.withDefaultNamespace("spark_4"),
                  Identifier.withDefaultNamespace("spark_3"),
                  Identifier.withDefaultNamespace("spark_2"),
                  Identifier.withDefaultNamespace("spark_1"),
                  Identifier.withDefaultNamespace("spark_0")
               )
            )
            .color(-1)
            .size(0.4F, 0.7F)
            .life(0.3F, 0.7F)
            .drag(1.0F)
            .emissive()
            .grow(0.2F)
            .build()
      );
      styles.put(
         DUST,
         new ParticleStyle(
            ParticleStyle.frames("generic", 8), -1715425136, new float[]{0.15F, 0.3F}, new float[]{1.0F, 2.0F}, 1.0F, 0.95F, false, false, 1.0F, true, 0.3F
         )
      );
      styles.put(
         FLAME,
         ParticleStyle.builder(Identifier.withDefaultNamespace("flame"))
            .color(-1)
            .size(0.35F, 0.6F)
            .life(0.25F, 0.5F)
            .gravity(-12.0F)
            .drag(0.85F)
            .emissive()
            .grow(0.3F)
            .wobble(0.15F)
            .build()
      );
      return styles;
   }
}
