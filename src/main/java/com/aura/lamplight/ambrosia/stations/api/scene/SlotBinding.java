package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.api.state.SlotRef;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.StringRepresentable;

public record SlotBinding(
   SlotRef slot,
   SlotBinding.ItemDisplay display,
   float size,
   Optional<Float> itemSize,
   SlotBinding.Counts counts,
   boolean highlight,
   SlotBinding.CountFacing countFacing,
   float idleHighlight,
   List<String> ghost,
   float ghostAlpha,
   float ghostPeriod
) {
   public static final float DEFAULT_GHOST_ALPHA = 0.4F;
   public static final float DEFAULT_GHOST_PERIOD = 1.5F;
   public static final Codec<SlotBinding> CODEC = StrictCodecs.<SlotBinding>record(
      instance -> instance.group(
            SlotRef.CODEC.fieldOf("slot").forGetter(SlotBinding::slot),
            StrictCodecs.optional(SlotBinding.ItemDisplay.CODEC, "display", SlotBinding.ItemDisplay.FLAT).forGetter(SlotBinding::display),
            StrictCodecs.optional(Codec.floatRange(1.0F, 64.0F), "size", 6.0F).forGetter(SlotBinding::size),
            StrictCodecs.optional(Codec.floatRange(0.5F, 64.0F), "item_size").forGetter(SlotBinding::itemSize),
            StrictCodecs.optional(SlotBinding.Counts.CODEC, "counts", SlotBinding.Counts.ALWAYS).forGetter(SlotBinding::counts),
            StrictCodecs.optional(Codec.BOOL, "highlight", true).forGetter(SlotBinding::highlight),
            StrictCodecs.optional(SlotBinding.CountFacing.CODEC, "count_facing", SlotBinding.CountFacing.UP).forGetter(SlotBinding::countFacing),
            StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "idle_highlight", 0.0F).forGetter(SlotBinding::idleHighlight),
            StrictCodecs.optional(Codec.STRING.listOf(), "ghost", List.of()).forGetter(SlotBinding::ghost),
            StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "ghost_alpha", 0.4F).forGetter(SlotBinding::ghostAlpha),
            StrictCodecs.optional(Codec.floatRange(0.1F, 60.0F), "ghost_period", 1.5F).forGetter(SlotBinding::ghostPeriod)
         )
         .apply(instance, SlotBinding::new)
   );

   public SlotBinding(
      SlotRef slot,
      SlotBinding.ItemDisplay display,
      float size,
      Optional<Float> itemSize,
      SlotBinding.Counts counts,
      boolean highlight,
      SlotBinding.CountFacing countFacing,
      float idleHighlight
   ) {
      this(slot, display, size, itemSize, counts, highlight, countFacing, idleHighlight, List.of(), 0.4F, 1.5F);
   }

   public SlotBinding(
      SlotRef slot,
      SlotBinding.ItemDisplay display,
      float size,
      Optional<Float> itemSize,
      SlotBinding.Counts counts,
      boolean highlight,
      SlotBinding.CountFacing countFacing
   ) {
      this(slot, display, size, itemSize, counts, highlight, countFacing, 0.0F);
   }

   public SlotBinding(SlotRef slot, SlotBinding.ItemDisplay display, float size, Optional<Float> itemSize, SlotBinding.Counts counts, boolean highlight) {
      this(slot, display, size, itemSize, counts, highlight, SlotBinding.CountFacing.UP);
   }

   public static SlotBinding of(SlotRef slot) {
      return new SlotBinding(slot, SlotBinding.ItemDisplay.FLAT, 6.0F, Optional.empty(), SlotBinding.Counts.ALWAYS, true);
   }

   public float shownItemSize() {
      return this.itemSize.orElse(this.size);
   }

   public enum CountFacing implements StringRepresentable {
      UP("up"),
      FRONT("front"),
      CAMERA("camera");

      public static final Codec<SlotBinding.CountFacing> CODEC = StringRepresentable.fromEnum(SlotBinding.CountFacing::values);
      private final String name;

      CountFacing(String name) {
         this.name = name;
      }

      public String getSerializedName() {
         return this.name;
      }
   }

   public enum Counts implements StringRepresentable {
      ALWAYS("always"),
      HOVER("hover"),
      NEVER("never");

      public static final Codec<SlotBinding.Counts> CODEC = StringRepresentable.fromEnum(SlotBinding.Counts::values);
      private final String name;

      Counts(String name) {
         this.name = name;
      }

      public String getSerializedName() {
         return this.name;
      }
   }

   public enum ItemDisplay implements StringRepresentable {
      FLAT("flat"),
      UPRIGHT("upright"),
      FLOATING("floating"),
      HIDDEN("hidden");

      public static final Codec<SlotBinding.ItemDisplay> CODEC = StringRepresentable.fromEnum(SlotBinding.ItemDisplay::values);
      private final String name;

      ItemDisplay(String name) {
         this.name = name;
      }

      public String getSerializedName() {
         return this.name;
      }
   }
}
