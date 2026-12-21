package com.aura.lamplight.ambrosia.stations.api.scene;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.aura.lamplight.ambrosia.stations.api.scene.fx.NodeFeedback;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import net.minecraft.util.ExtraCodecs;
import org.joml.Vector3f;

public record NodeDefinition(
   String id,
   Transform transform,
   Optional<Visual> visual,
   Optional<Box> collider,
   boolean trigger,
   boolean pickable,
   boolean precise,
   boolean strokes,
   Optional<String> dropZone,
   boolean takesItems,
   Optional<String> tooltip,
   Optional<Grabbable> grabbable,
   Optional<SlotBinding> slot,
   Optional<OutputBinding> output,
   Optional<ControlBinding> control,
   Optional<TankBinding> tank,
   Optional<EmitterDefinition> emitter,
   Optional<LightDefinition> light,
   boolean hidden,
   JsonObject extra,
   List<NodeDefinition> children,
   NodeFeedback feedback,
   boolean shiftStrokes,
   Optional<JointBinding> joint
) {
   private static final Pattern ID = Pattern.compile("[a-z0-9_]+");
   public static final Codec<String> ID_CODEC = Codec.STRING
      .comapFlatMap(
         id -> ID.matcher(id).matches() ? DataResult.success(id) : DataResult.error(() -> "Node ids are lower case letters, digits and _: " + id), id -> id
      );
   private static final Codec<JsonObject> JSON_OBJECT = ExtraCodecs.JSON
      .comapFlatMap(
         json -> json.isJsonObject() ? DataResult.success(json.getAsJsonObject()) : DataResult.error(() -> "\"extra\" must be an object"), json -> json
      );
   public static final Codec<NodeDefinition> CODEC = Codec.lazyInitialized(
      () -> StrictCodecs.<NodeDefinition>record(
            instance -> instance.group(
                  ID_CODEC.fieldOf("id").forGetter(NodeDefinition::id),
                  Transform.MAP_CODEC.forGetter(NodeDefinition::transform),
                  StrictCodecs.optional(Visual.CODEC, "visual").forGetter(NodeDefinition::visual),
                  StrictCodecs.optional(Box.CODEC, "collider").forGetter(NodeDefinition::collider),
                  NodeDefinition.Flags.MAP_CODEC
                     .forGetter(
                        node -> new NodeDefinition.Flags(
                           node.trigger,
                           node.pickable,
                           node.precise,
                           node.strokes,
                           node.hidden,
                           node.tooltip,
                           node.dropZone,
                           node.takesItems,
                           node.shiftStrokes,
                           node.joint
                        )
                     ),
                  StrictCodecs.optional(Grabbable.CODEC, "grabbable").forGetter(NodeDefinition::grabbable),
                  StrictCodecs.optional(SlotBinding.CODEC, "slot").forGetter(NodeDefinition::slot),
                  StrictCodecs.optional(OutputBinding.CODEC, "output").forGetter(NodeDefinition::output),
                  StrictCodecs.optional(ControlBinding.CODEC, "control").forGetter(NodeDefinition::control),
                  StrictCodecs.optional(TankBinding.CODEC, "tank").forGetter(NodeDefinition::tank),
                  StrictCodecs.optional(EmitterDefinition.CODEC, "emitter").forGetter(NodeDefinition::emitter),
                  StrictCodecs.optional(LightDefinition.CODEC, "light").forGetter(NodeDefinition::light),
                  StrictCodecs.optional(JSON_OBJECT, "extra", new JsonObject()).forGetter(NodeDefinition::extra),
                  StrictCodecs.optional(NodeDefinition.CODEC.listOf(), "children", List.of()).forGetter(NodeDefinition::children),
                  StrictCodecs.optional(NodeFeedback.CODEC, "feedback", NodeFeedback.DEFAULT).forGetter(NodeDefinition::feedback)
               )
               .apply(
                  instance,
                  (id, transform, visual, collider, flags, grabbable, slot, output, control, tank, emitter, light, extra, children, feedback) -> new NodeDefinition(
                     id,
                     transform,
                     visual,
                     collider,
                     flags.trigger,
                     flags.pickable,
                     flags.precise,
                     flags.strokes,
                     flags.dropZone,
                     flags.takesItems,
                     flags.tooltip,
                     grabbable,
                     slot,
                     output,
                     control,
                     tank,
                     emitter,
                     light,
                     flags.hidden,
                     extra,
                     children,
                     feedback,
                     flags.shiftStrokes,
                     flags.joint
                  )
               )
         )
         .comapFlatMap(NodeDefinition::validate, node -> node)
   );

   public NodeDefinition {
      extra = extra.deepCopy();
      children = List.copyOf(children);
   }

   public NodeDefinition(
      String id,
      Transform transform,
      Optional<Visual> visual,
      Optional<Box> collider,
      boolean trigger,
      boolean pickable,
      boolean precise,
      boolean strokes,
      Optional<String> dropZone,
      boolean takesItems,
      Optional<String> tooltip,
      Optional<Grabbable> grabbable,
      Optional<SlotBinding> slot,
      Optional<OutputBinding> output,
      Optional<ControlBinding> control,
      Optional<TankBinding> tank,
      Optional<EmitterDefinition> emitter,
      Optional<LightDefinition> light,
      boolean hidden,
      JsonObject extra,
      List<NodeDefinition> children,
      NodeFeedback feedback,
      boolean shiftStrokes
   ) {
      this(
         id,
         transform,
         visual,
         collider,
         trigger,
         pickable,
         precise,
         strokes,
         dropZone,
         takesItems,
         tooltip,
         grabbable,
         slot,
         output,
         control,
         tank,
         emitter,
         light,
         hidden,
         extra,
         children,
         feedback,
         shiftStrokes,
         Optional.empty()
      );
   }

   public NodeDefinition(
      String id,
      Transform transform,
      Optional<Visual> visual,
      Optional<Box> collider,
      boolean trigger,
      boolean pickable,
      boolean precise,
      boolean strokes,
      Optional<String> dropZone,
      boolean takesItems,
      Optional<String> tooltip,
      Optional<Grabbable> grabbable,
      Optional<SlotBinding> slot,
      Optional<OutputBinding> output,
      Optional<ControlBinding> control,
      Optional<TankBinding> tank,
      Optional<EmitterDefinition> emitter,
      Optional<LightDefinition> light,
      boolean hidden,
      JsonObject extra,
      List<NodeDefinition> children,
      NodeFeedback feedback
   ) {
      this(
         id,
         transform,
         visual,
         collider,
         trigger,
         pickable,
         precise,
         strokes,
         dropZone,
         takesItems,
         tooltip,
         grabbable,
         slot,
         output,
         control,
         tank,
         emitter,
         light,
         hidden,
         extra,
         children,
         feedback,
         false
      );
   }

   public NodeDefinition(
      String id,
      Transform transform,
      Optional<Visual> visual,
      Optional<Box> collider,
      boolean trigger,
      boolean pickable,
      boolean precise,
      boolean strokes,
      Optional<String> dropZone,
      boolean takesItems,
      Optional<String> tooltip,
      Optional<Grabbable> grabbable,
      Optional<SlotBinding> slot,
      Optional<OutputBinding> output,
      Optional<ControlBinding> control,
      Optional<TankBinding> tank,
      Optional<EmitterDefinition> emitter,
      Optional<LightDefinition> light,
      boolean hidden,
      JsonObject extra,
      List<NodeDefinition> children
   ) {
      this(
         id,
         transform,
         visual,
         collider,
         trigger,
         pickable,
         precise,
         strokes,
         dropZone,
         takesItems,
         tooltip,
         grabbable,
         slot,
         output,
         control,
         tank,
         emitter,
         light,
         hidden,
         extra,
         children,
         NodeFeedback.DEFAULT
      );
   }

   public static NodeDefinition.Builder builder(String id) {
      return new NodeDefinition.Builder(id);
   }

   public boolean isInteractive() {
      return this.grabbable.isPresent() || this.slot.isPresent() || this.output.isPresent() || this.control.isPresent();
   }

   private static DataResult<NodeDefinition> validate(NodeDefinition node) {
      int roles = (node.grabbable.isPresent() ? 1 : 0)
         + (node.slot.isPresent() ? 1 : 0)
         + (node.output.isPresent() ? 1 : 0)
         + (node.control.isPresent() ? 1 : 0);
      if (roles > 1) {
         return DataResult.error(() -> "Node \"" + node.id + "\" has more than one of grabbable, slot, output, control; put the others on child nodes");
      }

      if (!node.strokes || roles <= 0 && node.pickable && !node.trigger) {
         if (node.shiftStrokes && !node.strokes) {
            return DataResult.error(() -> "Node \"" + node.id + "\" has shift_strokes but takes no strokes");
         }

         if (!node.dropZone.isPresent() || roles <= 0 && !node.strokes && node.pickable && !node.trigger) {
            if (!node.joint.isPresent() || roles <= 0 && !node.strokes && !node.dropZone.isPresent() && node.pickable && !node.trigger) {
               return node.pickable || roles <= 0 && !node.trigger
                  ? DataResult.success(node)
                  : DataResult.error(
                     () -> "Node \""
                        + node.id
                        + "\" is not pickable but has a role or is a trigger; a node the cursor or carried objects cannot reach could never be used"
                  );
            } else {
               return DataResult.error(() -> "Node \"" + node.id + "\" has a joint, so it has no role, strokes or drop zone and can be hit");
            }
         } else {
            return DataResult.error(() -> "Node \"" + node.id + "\" is a drop zone, so it has no role and can be hit");
         }
      } else {
         return DataResult.error(() -> "Node \"" + node.id + "\" takes strokes, so it has no role and can be hit");
      }
   }

   public static final class Builder {
      private final String id;
      private Transform transform = Transform.IDENTITY;
      private Visual visual;
      private Box collider;
      private Grabbable grabbable;
      private SlotBinding slot;
      private OutputBinding output;
      private ControlBinding control;
      private TankBinding tank;
      private EmitterDefinition emitter;
      private LightDefinition light;
      private boolean trigger;
      private boolean pickable = true;
      private boolean precise;
      private boolean strokes;
      private boolean shiftStrokes;
      private String dropZone;
      private boolean takesItems;
      private String tooltip;
      private boolean hidden;
      private JsonObject extra = new JsonObject();
      private final List<NodeDefinition> children = new ArrayList<>();
      private NodeFeedback feedback = NodeFeedback.DEFAULT;
      private JointBinding joint;

      private Builder(String id) {
         this.id = (String)NodeDefinition.ID_CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive(id)).getOrThrow();
      }

      public NodeDefinition.Builder at(float x, float y, float z) {
         this.transform = this.transform.withPos(new Vector3f(x, y, z));
         return this;
      }

      public NodeDefinition.Builder transform(Transform value) {
         this.transform = value;
         return this;
      }

      public NodeDefinition.Builder visual(Visual value) {
         this.visual = value;
         return this;
      }

      public NodeDefinition.Builder collider(Box value) {
         this.collider = value;
         return this;
      }

      public NodeDefinition.Builder grabbable(Grabbable value) {
         this.grabbable = value;
         return this;
      }

      public NodeDefinition.Builder slot(SlotBinding value) {
         this.slot = value;
         return this;
      }

      public NodeDefinition.Builder output(OutputBinding value) {
         this.output = value;
         return this;
      }

      public NodeDefinition.Builder control(ControlBinding value) {
         this.control = value;
         return this;
      }

      public NodeDefinition.Builder joint(JointBinding value) {
         this.joint = value;
         return this;
      }

      public NodeDefinition.Builder tank(TankBinding value) {
         this.tank = value;
         return this;
      }

      public NodeDefinition.Builder emitter(EmitterDefinition value) {
         this.emitter = value;
         return this;
      }

      public NodeDefinition.Builder light(LightDefinition value) {
         this.light = value;
         return this;
      }

      public NodeDefinition.Builder precise() {
         this.precise = true;
         return this;
      }

      public NodeDefinition.Builder strokes() {
         this.strokes = true;
         return this;
      }

      public NodeDefinition.Builder shiftStrokes() {
         this.strokes = true;
         this.shiftStrokes = true;
         return this;
      }

      public NodeDefinition.Builder dropZone(String slotGroup) {
         this.dropZone = slotGroup;
         return this;
      }

      public NodeDefinition.Builder takesItems() {
         this.takesItems = true;
         return this;
      }

      public NodeDefinition.Builder trigger() {
         this.trigger = true;
         return this;
      }

      public NodeDefinition.Builder notPickable() {
         this.pickable = false;
         return this;
      }

      public NodeDefinition.Builder tooltip(String translationKey) {
         this.tooltip = translationKey;
         return this;
      }

      public NodeDefinition.Builder hidden() {
         this.hidden = true;
         return this;
      }

      public NodeDefinition.Builder extra(JsonObject value) {
         this.extra = value;
         return this;
      }

      public NodeDefinition.Builder feedback(NodeFeedback value) {
         this.feedback = value;
         return this;
      }

      public NodeDefinition.Builder child(NodeDefinition child) {
         this.children.add(child);
         return this;
      }

      public NodeDefinition build() {
         NodeDefinition node = new NodeDefinition(
            this.id,
            this.transform,
            Optional.ofNullable(this.visual),
            Optional.ofNullable(this.collider),
            this.trigger,
            this.pickable,
            this.precise,
            this.strokes,
            Optional.ofNullable(this.dropZone),
            this.takesItems,
            Optional.ofNullable(this.tooltip),
            Optional.ofNullable(this.grabbable),
            Optional.ofNullable(this.slot),
            Optional.ofNullable(this.output),
            Optional.ofNullable(this.control),
            Optional.ofNullable(this.tank),
            Optional.ofNullable(this.emitter),
            Optional.ofNullable(this.light),
            this.hidden,
            this.extra,
            this.children,
            this.feedback,
            this.shiftStrokes,
            Optional.ofNullable(this.joint)
         );
         return (NodeDefinition)NodeDefinition.validate(node).getOrThrow();
      }
   }

   private record Flags(
      boolean trigger,
      boolean pickable,
      boolean precise,
      boolean strokes,
      boolean hidden,
      Optional<String> tooltip,
      Optional<String> dropZone,
      boolean takesItems,
      boolean shiftStrokes,
      Optional<JointBinding> joint
   ) {
      static final MapCodec<NodeDefinition.Flags> MAP_CODEC = RecordCodecBuilder.<NodeDefinition.Flags>mapCodec(
         instance -> instance.group(
               StrictCodecs.optional(Codec.BOOL, "trigger", false).forGetter(NodeDefinition.Flags::trigger),
               StrictCodecs.optional(Codec.BOOL, "pickable", true).forGetter(NodeDefinition.Flags::pickable),
               StrictCodecs.optional(Codec.BOOL, "precise", false).forGetter(NodeDefinition.Flags::precise),
               StrictCodecs.optional(Codec.BOOL, "strokes", false).forGetter(NodeDefinition.Flags::strokes),
               StrictCodecs.optional(Codec.BOOL, "hidden", false).forGetter(NodeDefinition.Flags::hidden),
               StrictCodecs.optional(Codec.STRING, "tooltip").forGetter(NodeDefinition.Flags::tooltip),
               StrictCodecs.optional(Codec.STRING, "drop_zone").forGetter(NodeDefinition.Flags::dropZone),
               StrictCodecs.optional(Codec.BOOL, "takes_items", false).forGetter(NodeDefinition.Flags::takesItems),
               StrictCodecs.optional(Codec.BOOL, "shift_strokes", false).forGetter(NodeDefinition.Flags::shiftStrokes),
               StrictCodecs.optional(JointBinding.CODEC, "joint").forGetter(NodeDefinition.Flags::joint)
            )
            .apply(instance, NodeDefinition.Flags::new)
      );
   }
}
