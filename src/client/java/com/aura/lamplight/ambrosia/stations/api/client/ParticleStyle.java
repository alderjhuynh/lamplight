package com.aura.lamplight.ambrosia.stations.api.client;

import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.resources.Identifier;

public record ParticleStyle(
   List<Identifier> sprites,
   int color,
   float[] size,
   float[] life,
   float gravity,
   float drag,
   boolean emissive,
   boolean stretch,
   float grow,
   boolean fade,
   float wobble,
   float fadeIn,
   Identifier surface
) {
   public ParticleStyle {
      if (sprites.isEmpty()) {
         throw new IllegalArgumentException("A particle style needs at least one sprite");
      }

      sprites = List.copyOf(sprites);
      size = (float[])size.clone();
      life = (float[])life.clone();
   }

   public ParticleStyle(
      List<Identifier> sprites,
      int color,
      float[] size,
      float[] life,
      float gravity,
      float drag,
      boolean emissive,
      boolean stretch,
      float grow,
      boolean fade,
      float wobble
   ) {
      this(sprites, color, size, life, gravity, drag, emissive, stretch, grow, fade, wobble, 0.0F, null);
   }

   public static ParticleStyle.Builder builder(List<Identifier> sprites) {
      return new ParticleStyle.Builder(sprites);
   }

   public static ParticleStyle.Builder builder(Identifier... sprites) {
      return new ParticleStyle.Builder(List.of(sprites));
   }

   public static List<Identifier> frames(String base, int count) {
      return IntStream.range(0, count).mapToObj(i -> Identifier.withDefaultNamespace(base + "_" + i)).toList();
   }

   public static final class Builder {
      private final List<Identifier> sprites;
      private int color = -1;
      private float[] size = new float[]{0.4F, 0.6F};
      private float[] life = new float[]{0.5F, 1.0F};
      private float gravity;
      private float drag = 0.5F;
      private boolean emissive;
      private boolean stretch;
      private float grow = 1.0F;
      private boolean fade = true;
      private float wobble;
      private float fadeIn;
      private Identifier surface;

      private Builder(List<Identifier> sprites) {
         this.sprites = sprites;
      }

      public ParticleStyle.Builder color(int argb) {
         this.color = argb;
         return this;
      }

      public ParticleStyle.Builder size(float min, float max) {
         this.size = new float[]{min, max};
         return this;
      }

      public ParticleStyle.Builder life(float minSeconds, float maxSeconds) {
         this.life = new float[]{minSeconds, maxSeconds};
         return this;
      }

      public ParticleStyle.Builder gravity(float pixelsPerSecondSquared) {
         this.gravity = pixelsPerSecondSquared;
         return this;
      }

      public ParticleStyle.Builder drag(float value) {
         this.drag = value;
         return this;
      }

      public ParticleStyle.Builder emissive() {
         this.emissive = true;
         return this;
      }

      public ParticleStyle.Builder stretch() {
         this.stretch = true;
         return this;
      }

      public ParticleStyle.Builder grow(float factor) {
         this.grow = factor;
         return this;
      }

      public ParticleStyle.Builder pop() {
         this.fade = false;
         return this;
      }

      public ParticleStyle.Builder wobble(float pixels) {
         this.wobble = pixels;
         return this;
      }

      public ParticleStyle.Builder fadeIn(float part) {
         this.fadeIn = part;
         return this;
      }

      public ParticleStyle.Builder surface(Identifier id) {
         this.surface = id;
         return this;
      }

      public ParticleStyle build() {
         return new ParticleStyle(
            this.sprites,
            this.color,
            this.size,
            this.life,
            this.gravity,
            this.drag,
            this.emissive,
            this.stretch,
            this.grow,
            this.fade,
            this.wobble,
            this.fadeIn,
            this.surface
         );
      }
   }
}
