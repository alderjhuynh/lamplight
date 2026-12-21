package com.aura.lamplight.ambrosia.stations.api.scene.fx;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.ApiStatus.Experimental;

@Experimental
public record Reaction(
   Reaction.On on,
   Optional<String> node,
   Optional<String> other,
   Optional<Identifier> mark,
   float minSpeed,
   Optional<Identifier> effect,
   List<EffectStep> steps,
   float cooldown,
   boolean shared
) {
   public static final Codec<Reaction> CODEC = StrictCodecs.<Reaction>record(
         instance -> instance.group(
               Reaction.On.CODEC.fieldOf("on").forGetter(Reaction::on),
               StrictCodecs.optional(Codec.STRING, "node").forGetter(Reaction::node),
               StrictCodecs.optional(Codec.STRING, "other").forGetter(Reaction::other),
               StrictCodecs.optional(Identifier.CODEC, "mark").forGetter(Reaction::mark),
               StrictCodecs.optional(Codec.floatRange(0.0F, 10000.0F), "min_speed", 0.0F).forGetter(Reaction::minSpeed),
               StrictCodecs.optional(Identifier.CODEC, "effect").forGetter(Reaction::effect),
               StrictCodecs.optional(EffectStep.CODEC.listOf(), "steps", List.of()).forGetter(Reaction::steps),
               StrictCodecs.optional(Codec.floatRange(0.0F, 60.0F), "cooldown", 0.1F).forGetter(Reaction::cooldown),
               StrictCodecs.optional(Codec.BOOL, "shared", false).forGetter(Reaction::shared)
            )
            .apply(instance, Reaction::new)
      )
      .comapFlatMap(Reaction::validate, reaction -> reaction);

   public Reaction {
      steps = List.copyOf(steps);
   }

   private static DataResult<Reaction> validate(Reaction reaction) {
      if (reaction.effect.isPresent() == !reaction.steps.isEmpty()) {
         return DataResult.error(() -> "A reaction to \"" + reaction.on.getSerializedName() + "\" names an \"effect\" or lists its \"steps\", one of the two");
      } else {
         return reaction.shared && reaction.effect.isEmpty()
            ? DataResult.error(() -> "A shared reaction names its \"effect\" by id: the others play it from their own files")
            : DataResult.success(reaction);
      }
   }

   public enum On implements StringRepresentable {
      CLICK,
      GRAB,
      RELEASE,
      CONTACT,
      CONTACT_END,
      POUR,
      POUR_END,
      CONTROL,
      BUTTON,
      IMPACT,
      LANDED,
      FELL_OFF,
      STREAM_LANDED,
      SUBMERGE,
      EMERGE,
      ITEM_CONTACT,
      ITEM_CONTACT_END,
      EXPOSED,
      UNEXPOSED;

      public static final Codec<Reaction.On> CODEC = StringRepresentable.fromEnum(Reaction.On::values);

      public String getSerializedName() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }
}
