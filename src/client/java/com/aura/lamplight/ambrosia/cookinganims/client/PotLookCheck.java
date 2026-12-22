package com.aura.lamplight.ambrosia.cookinganims.client;

import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneDraw;
import com.aura.lamplight.ambrosia.cookinganims.CookingAnims;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class PotLookCheck {
   private static final Identifier STATE_FILE = Identifier.fromNamespaceAndPath("lamplight", "blockstates/cooking_pot.json");
   private static final float FLOOR = 0.125F;
   private static final float EPSILON = 1.0E-4F;
   private static BlockStateModel checked;

   private PotLookCheck() {
   }

   static void check(BlockState state, BlockEntity pot) {
      Minecraft minecraft = Minecraft.getInstance();
      BlockStateModel model = SceneDraw.blockModel(state);
      if (model != checked) {
         checked = model;
         BlockEntityRenderer<BlockEntity, ?> renderer = pot == null ? null : minecraft.getBlockEntityRenderDispatcher().getRenderer(pot);
         boolean ours = hasOurFloor(model, state);
         if (!ours || renderer != null) {
            List<Resource> stack = minecraft.getResourceManager().getResourceStack(STATE_FILE);
            String pack = stack.isEmpty() ? "none" : stack.get(stack.size() - 1).sourcePackId();
            CookingAnims.LOGGER
               .warn(
                  "Baked model: {} ({}), block state from pack: {}, block entity renderer: {}. Please report this with your mod list.",
                  new Object[]{
                     model.getClass().getName(),
                     ours ? "this mod's floor found" : "this mod's floor missing",
                     pack,
                     renderer == null ? "none" : renderer.getClass().getName()
                  }
               );
         }
      }
   }

   private static boolean hasOurFloor(BlockStateModel model, BlockState state) {
      boolean[] found = new boolean[]{false};
      SceneDraw.forEachQuad(model, quad -> {
         if (quad.direction() == Direction.UP && allAt(quad, 0.125F)) {
            found[0] = true;
         }
      });
      return found[0];
   }

   private static boolean allAt(BakedQuad quad, float y) {
      for (int vertex = 0; vertex < 4; vertex++) {
         if (Math.abs(quad.position(vertex).y() - y) > 1.0E-4F) {
            return false;
         }
      }

      return true;
   }
}
