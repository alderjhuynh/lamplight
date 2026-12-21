package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.joml.Vector2f;

public record PlacingOptions(
   String group,
   List<PlaceSurface> surfaces,
   float itemSize,
   float turnStep,
   float[] scaleRange,
   float scaleStep,
   float turnSpeed,
   boolean stacking,
   boolean blockModels,
   boolean itemLight,
   float lightRadius,
   int lightColor,
   boolean shadows,
   float snap,
   int previewColor,
   SlotBinding.Counts counts,
   Optional<PlacingPhysics> physics,
   boolean framePose,
   float hoverLift,
   PlacingOptions.Handling handling
) {
   public static final Codec<PlacingOptions> CODEC = StrictCodecs.<PlacingOptions>record(
         instance -> instance.group(
               NodeDefinition.ID_CODEC.fieldOf("group").forGetter(PlacingOptions::group),
               PlaceSurface.CODEC.listOf().fieldOf("surfaces").forGetter(PlacingOptions::surfaces),
               StrictCodecs.optional(Codec.floatRange(0.5F, 64.0F), "item_size", 6.0F).forGetter(PlacingOptions::itemSize),
               StrictCodecs.optional(Codec.floatRange(1.0F, 180.0F), "turn_step", 15.0F).forGetter(PlacingOptions::turnStep),
               StrictCodecs.optional(StrictCodecs.RANGE, "scale_range", new float[]{0.5F, 1.5F}).forGetter(PlacingOptions::scaleRange),
               StrictCodecs.optional(Codec.floatRange(0.01F, 4.0F), "scale_step", 0.1F).forGetter(PlacingOptions::scaleStep),
               StrictCodecs.optional(Codec.floatRange(0.05F, 8.0F), "turn_speed", 1.2F).forGetter(PlacingOptions::turnSpeed),
               StrictCodecs.optional(Codec.BOOL, "stacking", true).forGetter(PlacingOptions::stacking),
               StrictCodecs.optional(Codec.BOOL, "block_models", true).forGetter(PlacingOptions::blockModels),
               PlacingOptions.Light.MAP_CODEC.forGetter(placing -> new PlacingOptions.Light(placing.itemLight, placing.lightRadius, placing.lightColor)),
               PlacingOptions.Look.MAP_CODEC.forGetter(placing -> new PlacingOptions.Look(placing.shadows, placing.previewColor, placing.hoverLift)),
               StrictCodecs.optional(Codec.floatRange(0.0F, 16.0F), "snap", 0.25F).forGetter(PlacingOptions::snap),
               StrictCodecs.optional(SlotBinding.Counts.CODEC, "counts", SlotBinding.Counts.NEVER).forGetter(PlacingOptions::counts),
               StrictCodecs.optional(PlacingPhysics.CODEC, "physics").forGetter(PlacingOptions::physics),
               StrictCodecs.optional(Codec.BOOL, "frame_pose", false).forGetter(PlacingOptions::framePose),
               PlacingOptions.Handling.MAP_CODEC.forGetter(PlacingOptions::handling)
            )
            .apply(
               instance,
               (group, surfaces, itemSize, turnStep, scaleRange, scaleStep, turnSpeed, stacking, blockModels, light, look, snap, counts, physics, framePose, handling) -> new PlacingOptions(
                  group,
                  surfaces,
                  itemSize,
                  turnStep,
                  scaleRange,
                  scaleStep,
                  turnSpeed,
                  stacking,
                  blockModels,
                  light.itemLight(),
                  light.lightRadius(),
                  light.lightColor(),
                  look.shadows(),
                  snap,
                  look.previewColor(),
                  counts,
                  physics,
                  framePose,
                  look.hoverLift(),
                  handling
               )
            )
      )
      .comapFlatMap(PlacingOptions::validate, placing -> placing);

   public PlacingOptions {
      surfaces = List.copyOf(surfaces);
   }

   public PlacingOptions(
      String group,
      List<PlaceSurface> surfaces,
      float itemSize,
      float turnStep,
      float[] scaleRange,
      float scaleStep,
      float turnSpeed,
      boolean stacking,
      boolean blockModels,
      boolean itemLight,
      float lightRadius,
      int lightColor,
      boolean shadows,
      float snap,
      int previewColor,
      SlotBinding.Counts counts
   ) {
      this(
         group,
         surfaces,
         itemSize,
         turnStep,
         scaleRange,
         scaleStep,
         turnSpeed,
         stacking,
         blockModels,
         itemLight,
         lightRadius,
         lightColor,
         shadows,
         snap,
         previewColor,
         counts,
         Optional.empty(),
         false,
         0.0F,
         PlacingOptions.Handling.DEFAULT
      );
   }

   public PlacingOptions(
      String group,
      List<PlaceSurface> surfaces,
      float itemSize,
      float turnStep,
      float[] scaleRange,
      float scaleStep,
      float turnSpeed,
      boolean stacking,
      boolean blockModels,
      boolean itemLight,
      float lightRadius,
      int lightColor,
      boolean shadows,
      float snap,
      int previewColor,
      SlotBinding.Counts counts,
      Optional<PlacingPhysics> physics,
      boolean framePose,
      float hoverLift
   ) {
      this(
         group,
         surfaces,
         itemSize,
         turnStep,
         scaleRange,
         scaleStep,
         turnSpeed,
         stacking,
         blockModels,
         itemLight,
         lightRadius,
         lightColor,
         shadows,
         snap,
         previewColor,
         counts,
         physics,
         framePose,
         hoverLift,
         PlacingOptions.Handling.DEFAULT
      );
   }

   private static DataResult<PlacingOptions> validate(PlacingOptions placing) {
      if (placing.surfaces.isEmpty()) {
         return DataResult.error(() -> "\"placing\" needs at least one surface");
      } else {
         return !(placing.scaleRange[0] <= 0.0F) && !(placing.scaleRange[0] > placing.scaleRange[1])
            ? DataResult.success(placing)
            : DataResult.error(() -> "\"scale_range\" needs 0 < smallest <= largest");
      }
   }

   public static PlacingOptions.Builder builder(String group) {
      return new PlacingOptions.Builder(group);
   }

   public static final class Builder {
      private final String group;
      private final List<PlaceSurface> surfaces = new ArrayList<>();
      private float itemSize = 6.0F;
      private float turnStep = 15.0F;
      private float[] scaleRange = new float[]{0.5F, 1.5F};
      private float scaleStep = 0.1F;
      private float turnSpeed = 1.2F;
      private boolean stacking = true;
      private boolean blockModels = true;
      private boolean itemLight = true;
      private float lightRadius = 11.0F;
      private int lightColor = -1056978808;
      private boolean shadows = true;
      private float snap = 0.25F;
      private int previewColor = -1593835521;
      private SlotBinding.Counts counts = SlotBinding.Counts.NEVER;
      private PlacingPhysics physics;
      private boolean framePose;
      private float hoverLift;
      private PlacingOptions.Handling handling = PlacingOptions.Handling.DEFAULT;

      private Builder(String group) {
         this.group = group;
      }

      public PlacingOptions.Builder surface(float fromX, float fromZ, float toX, float toZ, float height, float clearance, float aimHeight) {
         this.surfaces.add(new PlaceSurface(new Vector2f(fromX, fromZ), new Vector2f(toX, toZ), height, clearance, aimHeight, Optional.empty()));
         return this;
      }

      public PlacingOptions.Builder surface(float fromX, float fromZ, float toX, float toZ, float height, float clearance, float aimHeight, float wallZ) {
         this.surfaces.add(new PlaceSurface(new Vector2f(fromX, fromZ), new Vector2f(toX, toZ), height, clearance, aimHeight, Optional.of(wallZ)));
         return this;
      }

      public PlacingOptions.Builder itemSize(float pixels) {
         this.itemSize = pixels;
         return this;
      }

      public PlacingOptions.Builder turnStep(float degrees) {
         this.turnStep = degrees;
         return this;
      }

      public PlacingOptions.Builder scaleRange(float smallest, float largest) {
         this.scaleRange = new float[]{smallest, largest};
         return this;
      }

      public PlacingOptions.Builder scaleStep(float value) {
         this.scaleStep = value;
         return this;
      }

      public PlacingOptions.Builder turnSpeed(float degreesPerPixel) {
         this.turnSpeed = degreesPerPixel;
         return this;
      }

      public PlacingOptions.Builder stacking(boolean value) {
         this.stacking = value;
         return this;
      }

      public PlacingOptions.Builder blockModels(boolean value) {
         this.blockModels = value;
         return this;
      }

      public PlacingOptions.Builder itemLight(boolean value) {
         this.itemLight = value;
         return this;
      }

      public PlacingOptions.Builder lightRadius(float pixels) {
         this.lightRadius = pixels;
         return this;
      }

      public PlacingOptions.Builder lightColor(int argb) {
         this.lightColor = argb;
         return this;
      }

      public PlacingOptions.Builder shadows(boolean value) {
         this.shadows = value;
         return this;
      }

      public PlacingOptions.Builder snap(float pixels) {
         this.snap = pixels;
         return this;
      }

      public PlacingOptions.Builder previewColor(int argb) {
         this.previewColor = argb;
         return this;
      }

      public PlacingOptions.Builder counts(SlotBinding.Counts value) {
         this.counts = value;
         return this;
      }

      public PlacingOptions.Builder physics(PlacingPhysics value) {
         this.physics = value;
         return this;
      }

      public PlacingOptions.Builder framePose(boolean value) {
         this.framePose = value;
         return this;
      }

      public PlacingOptions.Builder hoverLift(float pixels) {
         this.hoverLift = pixels;
         return this;
      }

      public PlacingOptions.Builder handling(PlacingOptions.Handling value) {
         this.handling = value;
         return this;
      }

      public PlacingOptions build() {
         PlacingOptions placing = new PlacingOptions(
            this.group,
            this.surfaces,
            this.itemSize,
            this.turnStep,
            this.scaleRange,
            this.scaleStep,
            this.turnSpeed,
            this.stacking,
            this.blockModels,
            this.itemLight,
            this.lightRadius,
            this.lightColor,
            this.shadows,
            this.snap,
            this.previewColor,
            this.counts,
            Optional.ofNullable(this.physics),
            this.framePose,
            this.hoverLift,
            this.handling
         );
         return (PlacingOptions)PlacingOptions.validate(placing).getOrThrow();
      }
   }

   public record Handling(
      float stackLow,
      float stackFrom,
      float pickMin,
      float gripBlend,
      float stackSnap,
      float stackEdge,
      float stackAlign,
      float turnDetents,
      float turnDetent,
      float stackShrink,
      boolean rightPutsOne,
      float handSnap
   ) {
      public static final PlacingOptions.Handling DEFAULT = new PlacingOptions.Handling(
         0.45F, 0.5F, 0.75F, 12.0F, 0.3F, 0.0F, 12.0F, 90.0F, 3.0F, 0.75F, true, 6.0F
      );
      static final MapCodec<PlacingOptions.Handling> MAP_CODEC = RecordCodecBuilder.<PlacingOptions.Handling>mapCodec(
         instance -> instance.group(
               StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "stack_low", DEFAULT.stackLow()).forGetter(PlacingOptions.Handling::stackLow),
               StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "stack_from", DEFAULT.stackFrom()).forGetter(PlacingOptions.Handling::stackFrom),
               StrictCodecs.optional(Codec.floatRange(0.0F, 2.0F), "pick_min", DEFAULT.pickMin()).forGetter(PlacingOptions.Handling::pickMin),
               StrictCodecs.optional(Codec.floatRange(0.0F, 64.0F), "grip_blend", DEFAULT.gripBlend()).forGetter(PlacingOptions.Handling::gripBlend),
               StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "stack_snap", DEFAULT.stackSnap()).forGetter(PlacingOptions.Handling::stackSnap),
               StrictCodecs.optional(Codec.floatRange(0.0F, 0.5F), "stack_edge", DEFAULT.stackEdge()).forGetter(PlacingOptions.Handling::stackEdge),
               StrictCodecs.optional(Codec.floatRange(0.0F, 45.0F), "stack_align", DEFAULT.stackAlign()).forGetter(PlacingOptions.Handling::stackAlign),
               StrictCodecs.optional(Codec.floatRange(1.0F, 180.0F), "turn_detents", DEFAULT.turnDetents()).forGetter(PlacingOptions.Handling::turnDetents),
               StrictCodecs.optional(Codec.floatRange(0.0F, 20.0F), "turn_detent", DEFAULT.turnDetent()).forGetter(PlacingOptions.Handling::turnDetent),
               StrictCodecs.optional(Codec.floatRange(0.25F, 1.0F), "stack_shrink", DEFAULT.stackShrink()).forGetter(PlacingOptions.Handling::stackShrink),
               StrictCodecs.optional(Codec.BOOL, "right_puts_one", DEFAULT.rightPutsOne()).forGetter(PlacingOptions.Handling::rightPutsOne),
               StrictCodecs.optional(Codec.floatRange(0.0F, 45.0F), "hand_snap", DEFAULT.handSnap()).forGetter(PlacingOptions.Handling::handSnap)
            )
            .apply(instance, PlacingOptions.Handling::new)
      );

      public Handling(
         float stackLow,
         float stackFrom,
         float pickMin,
         float gripBlend,
         float stackSnap,
         float stackEdge,
         float stackAlign,
         float turnDetents,
         float turnDetent,
         float stackShrink,
         boolean rightPutsOne
      ) {
         this(stackLow, stackFrom, pickMin, gripBlend, stackSnap, stackEdge, stackAlign, turnDetents, turnDetent, stackShrink, rightPutsOne, 6.0F);
      }

      public Handling(
         float stackLow,
         float stackFrom,
         float pickMin,
         float gripBlend,
         float stackSnap,
         float stackEdge,
         float stackAlign,
         float turnDetents,
         float turnDetent,
         float stackShrink
      ) {
         this(stackLow, stackFrom, pickMin, gripBlend, stackSnap, stackEdge, stackAlign, turnDetents, turnDetent, stackShrink, true);
      }
   }

   private record Light(boolean itemLight, float lightRadius, int lightColor) {
      static final MapCodec<PlacingOptions.Light> MAP_CODEC = RecordCodecBuilder.<PlacingOptions.Light>mapCodec(
         instance -> instance.group(
               StrictCodecs.optional(Codec.BOOL, "item_light", true).forGetter(PlacingOptions.Light::itemLight),
               StrictCodecs.optional(Codec.floatRange(1.0F, 256.0F), "light_radius", 11.0F).forGetter(PlacingOptions.Light::lightRadius),
               StrictCodecs.optional(Visual.COLOR, "light_color", -1056978808).forGetter(PlacingOptions.Light::lightColor)
            )
            .apply(instance, PlacingOptions.Light::new)
      );
   }

   private record Look(boolean shadows, int previewColor, float hoverLift) {
      static final MapCodec<PlacingOptions.Look> MAP_CODEC = RecordCodecBuilder.<PlacingOptions.Look>mapCodec(
         instance -> instance.group(
               StrictCodecs.optional(Codec.BOOL, "shadows", true).forGetter(PlacingOptions.Look::shadows),
               StrictCodecs.optional(Visual.COLOR, "preview_color", -1593835521).forGetter(PlacingOptions.Look::previewColor),
               StrictCodecs.optional(Codec.floatRange(0.0F, 4.0F), "hover_lift", 0.0F).forGetter(PlacingOptions.Look::hoverLift)
            )
            .apply(instance, PlacingOptions.Look::new)
      );
   }
}
