package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.aura.lamplight.ambrosia.stations.api.scene.entity.EntityOptions;
import com.aura.lamplight.ambrosia.stations.api.scene.fx.FeedbackOptions;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerOptions;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

public record SceneDefinition(
   CameraRig camera,
   float workPlane,
   boolean idleVisible,
   List<NodeDefinition> nodes,
   Optional<InventoryLayout> inventory,
   InterfaceOptions ui,
   List<CarryPlane> carryPlanes,
   Optional<InventoryDrawer> inventoryDrawer,
   PourOptions pouring,
   CaptionOptions captions,
   Optional<PlacingOptions> placing,
   ClearViewOptions clearView,
   GainOptions gains,
   boolean putAway,
   HudOptions hud,
   FeedbackOptions feedback,
   PlayerOptions player,
   EntityOptions entity
) {
   public static final Codec<SceneDefinition> CODEC = StrictCodecs.<SceneDefinition>record(
         instance -> instance.group(
               StrictCodecs.optional(CameraRig.CODEC, "camera", CameraRig.DEFAULT).forGetter(SceneDefinition::camera),
               StrictCodecs.optional(Codec.FLOAT, "work_plane", 16.0F).forGetter(SceneDefinition::workPlane),
               StrictCodecs.optional(Codec.BOOL, "idle_visible", true).forGetter(SceneDefinition::idleVisible),
               StrictCodecs.optional(NodeDefinition.CODEC.listOf(), "nodes", List.of()).forGetter(SceneDefinition::nodes),
               StrictCodecs.optional(InventoryLayout.CODEC, "inventory").forGetter(SceneDefinition::inventory),
               StrictCodecs.optional(InterfaceOptions.CODEC, "interface", InterfaceOptions.DEFAULT).forGetter(SceneDefinition::ui),
               StrictCodecs.optional(CarryPlane.CODEC.listOf(), "carry_planes", List.of()).forGetter(SceneDefinition::carryPlanes),
               StrictCodecs.optional(InventoryDrawer.CODEC, "inventory_drawer").forGetter(SceneDefinition::inventoryDrawer),
               StrictCodecs.optional(PourOptions.CODEC, "pouring", PourOptions.DEFAULT).forGetter(SceneDefinition::pouring),
               StrictCodecs.optional(CaptionOptions.CODEC, "captions", CaptionOptions.DEFAULT).forGetter(SceneDefinition::captions),
               StrictCodecs.optional(PlacingOptions.CODEC, "placing").forGetter(SceneDefinition::placing),
               StrictCodecs.optional(ClearViewOptions.CODEC, "clear_view", ClearViewOptions.DEFAULT).forGetter(SceneDefinition::clearView),
               StrictCodecs.optional(GainOptions.CODEC, "gains", GainOptions.DEFAULT).forGetter(SceneDefinition::gains),
               StrictCodecs.optional(Codec.BOOL, "put_away", true).forGetter(SceneDefinition::putAway),
               SceneDefinition.Extras.MAP_CODEC.forGetter(scene -> new SceneDefinition.Extras(scene.hud, scene.feedback, scene.player, scene.entity))
            )
            .apply(
               instance,
               (camera, workPlane, idleVisible, nodes, inventory, ui, carryPlanes, inventoryDrawer, pouring, captions, placing, clearView, gains, putAway, extras) -> new SceneDefinition(
                  camera,
                  workPlane,
                  idleVisible,
                  nodes,
                  inventory,
                  ui,
                  carryPlanes,
                  inventoryDrawer,
                  pouring,
                  captions,
                  placing,
                  clearView,
                  gains,
                  putAway,
                  extras.hud,
                  extras.feedback,
                  extras.player,
                  extras.entity
               )
            )
      )
      .comapFlatMap(SceneDefinition::validate, scene -> scene);

   public SceneDefinition {
      nodes = List.copyOf(nodes);
      carryPlanes = List.copyOf(carryPlanes);
   }

   public SceneDefinition(
      CameraRig camera,
      float workPlane,
      boolean idleVisible,
      List<NodeDefinition> nodes,
      Optional<InventoryLayout> inventory,
      InterfaceOptions ui,
      List<CarryPlane> carryPlanes,
      Optional<InventoryDrawer> inventoryDrawer,
      PourOptions pouring,
      CaptionOptions captions,
      Optional<PlacingOptions> placing,
      ClearViewOptions clearView,
      GainOptions gains,
      boolean putAway,
      HudOptions hud,
      FeedbackOptions feedback,
      PlayerOptions player
   ) {
      this(
         camera,
         workPlane,
         idleVisible,
         nodes,
         inventory,
         ui,
         carryPlanes,
         inventoryDrawer,
         pouring,
         captions,
         placing,
         clearView,
         gains,
         putAway,
         hud,
         feedback,
         player,
         EntityOptions.DEFAULT
      );
   }

   public SceneDefinition(
      CameraRig camera,
      float workPlane,
      boolean idleVisible,
      List<NodeDefinition> nodes,
      Optional<InventoryLayout> inventory,
      InterfaceOptions ui,
      List<CarryPlane> carryPlanes,
      Optional<InventoryDrawer> inventoryDrawer,
      PourOptions pouring,
      CaptionOptions captions,
      Optional<PlacingOptions> placing,
      ClearViewOptions clearView,
      GainOptions gains,
      boolean putAway,
      HudOptions hud,
      FeedbackOptions feedback
   ) {
      this(
         camera,
         workPlane,
         idleVisible,
         nodes,
         inventory,
         ui,
         carryPlanes,
         inventoryDrawer,
         pouring,
         captions,
         placing,
         clearView,
         gains,
         putAway,
         hud,
         feedback,
         PlayerOptions.DEFAULT
      );
   }

   public SceneDefinition(
      CameraRig camera,
      float workPlane,
      boolean idleVisible,
      List<NodeDefinition> nodes,
      Optional<InventoryLayout> inventory,
      InterfaceOptions ui,
      List<CarryPlane> carryPlanes,
      Optional<InventoryDrawer> inventoryDrawer,
      PourOptions pouring,
      CaptionOptions captions,
      Optional<PlacingOptions> placing,
      ClearViewOptions clearView,
      GainOptions gains,
      boolean putAway,
      HudOptions hud
   ) {
      this(
         camera,
         workPlane,
         idleVisible,
         nodes,
         inventory,
         ui,
         carryPlanes,
         inventoryDrawer,
         pouring,
         captions,
         placing,
         clearView,
         gains,
         putAway,
         hud,
         FeedbackOptions.DEFAULT
      );
   }

   public SceneDefinition(
      CameraRig camera,
      float workPlane,
      boolean idleVisible,
      List<NodeDefinition> nodes,
      Optional<InventoryLayout> inventory,
      InterfaceOptions ui,
      List<CarryPlane> carryPlanes,
      Optional<InventoryDrawer> inventoryDrawer,
      PourOptions pouring,
      CaptionOptions captions,
      Optional<PlacingOptions> placing,
      ClearViewOptions clearView,
      GainOptions gains,
      boolean putAway
   ) {
      this(
         camera,
         workPlane,
         idleVisible,
         nodes,
         inventory,
         ui,
         carryPlanes,
         inventoryDrawer,
         pouring,
         captions,
         placing,
         clearView,
         gains,
         putAway,
         HudOptions.DEFAULT
      );
   }

   public SceneDefinition(
      CameraRig camera,
      float workPlane,
      boolean idleVisible,
      List<NodeDefinition> nodes,
      Optional<InventoryLayout> inventory,
      InterfaceOptions ui,
      List<CarryPlane> carryPlanes,
      Optional<InventoryDrawer> inventoryDrawer,
      PourOptions pouring,
      CaptionOptions captions,
      Optional<PlacingOptions> placing,
      ClearViewOptions clearView,
      GainOptions gains
   ) {
      this(camera, workPlane, idleVisible, nodes, inventory, ui, carryPlanes, inventoryDrawer, pouring, captions, placing, clearView, gains, true);
   }

   public SceneDefinition(
      CameraRig camera,
      float workPlane,
      boolean idleVisible,
      List<NodeDefinition> nodes,
      Optional<InventoryLayout> inventory,
      InterfaceOptions ui,
      List<CarryPlane> carryPlanes,
      Optional<InventoryDrawer> inventoryDrawer,
      PourOptions pouring,
      CaptionOptions captions,
      Optional<PlacingOptions> placing,
      ClearViewOptions clearView
   ) {
      this(camera, workPlane, idleVisible, nodes, inventory, ui, carryPlanes, inventoryDrawer, pouring, captions, placing, clearView, GainOptions.DEFAULT);
   }

   public float carryHeight(String node, float lift, float x, float z) {
      float base = this.workPlane + lift;
      float height = base;

      for (CarryPlane plane : this.carryPlanes) {
         if (plane.appliesTo(node)) {
            height = Math.max(height, plane.heightAt(x, z, base));
         }
      }

      return height;
   }

   public static SceneDefinition.Builder builder() {
      return new SceneDefinition.Builder();
   }

   public void forEachNode(Consumer<NodeDefinition> action) {
      this.nodes.forEach(node -> visit(node, action));
   }

   private static void visit(NodeDefinition node, Consumer<NodeDefinition> action) {
      action.accept(node);
      node.children().forEach(child -> visit(child, action));
   }

   private static DataResult<SceneDefinition> validate(SceneDefinition scene) {
      Set<String> ids = new HashSet<>();
      List<String> duplicates = new ArrayList<>();
      scene.forEachNode(nodex -> {
         if (!ids.add(nodex.id())) {
            duplicates.add(nodex.id());
         }
      });
      if (!duplicates.isEmpty()) {
         return DataResult.error(() -> "Duplicate node ids: " + duplicates);
      }

      if (scene.inventory.isPresent() && scene.inventoryDrawer.isPresent()) {
         return DataResult.error(() -> "A scene has either \"inventory\" or \"inventory_drawer\", not both");
      }

      for (String node : scene.player.grips().keySet()) {
         if (!ids.contains(node)) {
            return DataResult.error(() -> "\"player.grips\": no node \"" + node + "\" in the scene");
         }
      }

      return validateGlances(scene);
   }

   private static DataResult<SceneDefinition> validateGlances(SceneDefinition scene) {
      Set<String> glances = new HashSet<>();
      Set<InventoryDrawer.Side> edges = new HashSet<>();
      scene.inventoryDrawer.ifPresent(drawer -> edges.add(drawer.side()));

      for (CameraGlance glance : scene.camera.glances()) {
         if (!glances.add(glance.id())) {
            return DataResult.error(() -> "Duplicate glance id: " + glance.id());
         }

         if (glance.edge().isPresent() && !edges.add(glance.edge().get())) {
            return DataResult.error(
               () -> "The "
                  + glance.edge().get().getSerializedName()
                  + " edge of the screen is taken twice: glance \""
                  + glance.id()
                  + "\" needs one of its own"
            );
         }
      }

      return DataResult.success(scene);
   }

   public SceneDefinition withCamera(CameraRig rig) {
      return new SceneDefinition(
         rig,
         this.workPlane,
         this.idleVisible,
         this.nodes,
         this.inventory,
         this.ui,
         this.carryPlanes,
         this.inventoryDrawer,
         this.pouring,
         this.captions,
         this.placing,
         this.clearView,
         this.gains,
         this.putAway,
         this.hud,
         this.feedback,
         this.player,
         this.entity
      );
   }

   public static final class Builder {
      private CameraRig camera = CameraRig.DEFAULT;
      private float workPlane = 16.0F;
      private boolean idleVisible = true;
      private final List<NodeDefinition> nodes = new ArrayList<>();
      private InventoryLayout inventory;
      private InterfaceOptions ui = InterfaceOptions.DEFAULT;
      private final List<CarryPlane> carryPlanes = new ArrayList<>();
      private InventoryDrawer inventoryDrawer;
      private PourOptions pouring = PourOptions.DEFAULT;
      private CaptionOptions captions = CaptionOptions.DEFAULT;
      private PlacingOptions placing;
      private ClearViewOptions clearView = ClearViewOptions.DEFAULT;
      private GainOptions gains = GainOptions.DEFAULT;
      private boolean putAway = true;
      private HudOptions hud = HudOptions.DEFAULT;
      private FeedbackOptions feedback = FeedbackOptions.DEFAULT;
      private PlayerOptions player = PlayerOptions.DEFAULT;

      private Builder() {
      }

      public SceneDefinition.Builder player(PlayerOptions value) {
         this.player = value;
         return this;
      }

      public SceneDefinition.Builder feedback(FeedbackOptions value) {
         this.feedback = value;
         return this;
      }

      public SceneDefinition.Builder hud(HudOptions value) {
         this.hud = value;
         return this;
      }

      public SceneDefinition.Builder putAway(boolean value) {
         this.putAway = value;
         return this;
      }

      public SceneDefinition.Builder gains(GainOptions value) {
         this.gains = value;
         return this;
      }

      public SceneDefinition.Builder clearView(ClearViewOptions value) {
         this.clearView = value;
         return this;
      }

      public SceneDefinition.Builder ui(InterfaceOptions value) {
         this.ui = value;
         return this;
      }

      public SceneDefinition.Builder carryPlane(CarryPlane value) {
         this.carryPlanes.add(value);
         return this;
      }

      public SceneDefinition.Builder inventory(InventoryLayout value) {
         this.inventory = value;
         return this;
      }

      public SceneDefinition.Builder inventoryDrawer(InventoryDrawer value) {
         this.inventoryDrawer = value;
         return this;
      }

      public SceneDefinition.Builder pouring(PourOptions value) {
         this.pouring = value;
         return this;
      }

      public SceneDefinition.Builder placing(PlacingOptions value) {
         this.placing = value;
         return this;
      }

      public SceneDefinition.Builder captions(CaptionOptions value) {
         this.captions = value;
         return this;
      }

      public SceneDefinition.Builder camera(CameraRig value) {
         this.camera = value;
         return this;
      }

      public SceneDefinition.Builder workPlane(float pixels) {
         this.workPlane = pixels;
         return this;
      }

      public SceneDefinition.Builder idleVisible(boolean value) {
         this.idleVisible = value;
         return this;
      }

      public SceneDefinition.Builder node(NodeDefinition node) {
         this.nodes.add(node);
         return this;
      }

      public SceneDefinition build() {
         SceneDefinition scene = new SceneDefinition(
            this.camera,
            this.workPlane,
            this.idleVisible,
            this.nodes,
            Optional.ofNullable(this.inventory),
            this.ui,
            this.carryPlanes,
            Optional.ofNullable(this.inventoryDrawer),
            this.pouring,
            this.captions,
            Optional.ofNullable(this.placing),
            this.clearView,
            this.gains,
            this.putAway,
            this.hud,
            this.feedback,
            this.player
         );
         return (SceneDefinition)SceneDefinition.validate(scene).getOrThrow();
      }
   }

   private record Extras(HudOptions hud, FeedbackOptions feedback, PlayerOptions player, EntityOptions entity) {
      static final MapCodec<SceneDefinition.Extras> MAP_CODEC = RecordCodecBuilder.<SceneDefinition.Extras>mapCodec(
         instance -> instance.group(
               StrictCodecs.optional(HudOptions.CODEC, "hud", HudOptions.DEFAULT).forGetter(SceneDefinition.Extras::hud),
               StrictCodecs.optional(FeedbackOptions.CODEC, "feedback", FeedbackOptions.DEFAULT).forGetter(SceneDefinition.Extras::feedback),
               StrictCodecs.optional(PlayerOptions.CODEC, "player", PlayerOptions.DEFAULT).forGetter(SceneDefinition.Extras::player),
               StrictCodecs.optional(EntityOptions.CODEC, "entity", EntityOptions.DEFAULT).forGetter(SceneDefinition.Extras::entity)
            )
            .apply(instance, SceneDefinition.Extras::new)
      );
   }
}
