package com.aura.lamplight.ambrosia.stations.impl.client.scene;

import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import com.aura.lamplight.ambrosia.stations.api.scene.NodeDefinition;
import com.aura.lamplight.ambrosia.stations.api.scene.SlotBinding;
import com.aura.lamplight.ambrosia.stations.api.scene.Visual;
import com.aura.lamplight.ambrosia.stations.impl.client.mesh.Mesh;
import com.aura.lamplight.ambrosia.stations.impl.client.mesh.MeshLibrary;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneDraw;
import com.aura.lamplight.ambrosia.stations.platform.ClientPlatform;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;
import org.joml.Vector3fc;

final class DefaultColliders {
   private static final Map<Identifier, Box> MODEL_BOUNDS = new ConcurrentHashMap<>();
   private static final Map<BlockState, Box> BLOCK_BOUNDS = new ConcurrentHashMap<>();

   private DefaultColliders() {
   }

   static void clearCache() {
      MODEL_BOUNDS.clear();
      BLOCK_BOUNDS.clear();
   }

   static Box of(NodeDefinition node) {
      if (!node.slot().isPresent()) {
         if (node.output().isPresent()) {
            float size = node.output().get().size();
            return new Box(new Vector3f(-size / 2.0F, 0.0F, -size / 2.0F), new Vector3f(size / 2.0F, size * 1.4F, size / 2.0F));
         }

         if (node.visual().isEmpty()) {
            return null;
         }

         Visual visual = node.visual().get();
         Vector3fc anchor = visual.anchor();
         Box box;
         if (visual.mesh().isPresent()) {
            Mesh mesh = MeshLibrary.INSTANCE.mesh(visual.mesh().get());
            box = mesh != null ? mesh.bounds() : new Box(new Vector3f(-1.0F), new Vector3f(1.0F));
         } else if (visual.model().isPresent()) {
            box = MODEL_BOUNDS.computeIfAbsent(visual.model().get(), DefaultColliders::modelBounds);
         } else if (visual.block().isPresent()) {
            BlockState state = visual.block().get();
            box = BLOCK_BOUNDS.computeIfAbsent(state, key -> bounds(SceneDraw.blockModel(key), key));
         } else {
            box = new Box(new Vector3f(3.0F), new Vector3f(13.0F));
         }

         Box shifted = new Box(new Vector3f(box.from()).sub(anchor), new Vector3f(box.to()).sub(anchor));
         return node.control().isPresent() ? shifted.inflate(0.5F) : shifted;
      } else {
         SlotBinding slot = node.slot().get();
         float half = slot.size() / 2.0F;
         boolean lying = slot.display() == SlotBinding.ItemDisplay.FLAT || slot.display() == SlotBinding.ItemDisplay.HIDDEN;
         float height = lying ? 0.6F : slot.size();
         return new Box(new Vector3f(-half, 0.0F, -half), new Vector3f(half, height, half));
      }
   }

   private static Box modelBounds(Identifier id) {
      return bounds(ClientPlatform.INSTANCE.getModel(id), null);
   }

   private static Box bounds(BlockStateModel model, BlockState state) {
      Vector3f min = new Vector3f(Float.MAX_VALUE);
      Vector3f max = new Vector3f(-Float.MAX_VALUE);
      SceneDraw.forEachQuad(model, quad -> {
         for (int vertex = 0; vertex < 4; vertex++) {
            Vector3f point = new Vector3f(quad.position(vertex)).mul(16.0F);
            min.min(point);
            max.max(point);
         }
      });
      return min.x > max.x ? new Box(new Vector3f(0.0F), new Vector3f(16.0F)) : new Box(min, max);
   }
}
