package com.aura.lamplight.ambrosia.stations.impl.client.mesh;

import com.aura.lamplight.ambrosia.stations.api.client.MeshShape;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneDraw;
import com.aura.lamplight.client.mixin.ambrosia.stations.ItemStackRenderStateAccessor;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3fc;

public final class ItemShapes {
   private static final int KEPT_SHAPES = 256;
   private static final Map<Item, ItemShapes.Entry> ITEMS = new ConcurrentHashMap<>();

   private ItemShapes() {
   }

   public static void register(Item item, Function<ItemStack, MeshShape> shape, Identifier texture) {
      ITEMS.put(item, new ItemShapes.Entry(shape, texture));
   }

   public static void apply(ItemStack stack, ItemStackRenderStateAccessor look, int firstLayer) {
      ItemShapes.Entry entry = ITEMS.isEmpty() ? null : ITEMS.get(stack.getItem());
      if (entry != null) {
         ItemShapes.Shape shape = entry.shape(stack);
         LayerRenderState[] layers = look.stations$layers();

         for (int i = firstLayer; i < look.stations$layerCount(); i++) {
            layers[i].prepareQuadList().addAll(shape.quads());
            layers[i].setExtents(shape::extents);
            layers[i].setUsesBlockLight(true);
         }
      }
   }

   public static void clearCache() {
      ITEMS.values().forEach(entry -> entry.baked.clear());
   }

   private static final class Entry {
      private final Function<ItemStack, MeshShape> shape;
      private final Identifier texture;
      private final Map<DataComponentPatch, ItemShapes.Shape> baked = new LinkedHashMap<DataComponentPatch, ItemShapes.Shape>(16, 0.75F, true) {
         @Override
         protected boolean removeEldestEntry(java.util.Map.Entry<DataComponentPatch, ItemShapes.Shape> eldest) {
            return this.size() > 256;
         }
      };

      Entry(Function<ItemStack, MeshShape> shape, Identifier texture) {
         this.shape = shape;
         this.texture = texture;
      }

      ItemShapes.Shape shape(ItemStack stack) {
         DataComponentPatch key = stack.getComponentsPatch();
         ItemShapes.Shape found = this.baked.get(key);
         if (found == null) {
            TextureAtlasSprite sprite = SceneDraw.blockSprite(this.texture);
            List<BakedQuad> quads = this.shape.apply(stack).mesh().quads(sprite);
            Set<Vector3fc> corners = new HashSet<>();

            for (BakedQuad quad : quads) {
               for (int vertex = 0; vertex < 4; vertex++) {
                  corners.add(quad.position(vertex));
               }
            }

            found = new ItemShapes.Shape(List.copyOf(quads), corners.toArray(Vector3fc[]::new));
            this.baked.put(key, found);
         }

         return found;
      }
   }

   private record Shape(List<BakedQuad> quads, Vector3fc[] extents) {
   }
}
