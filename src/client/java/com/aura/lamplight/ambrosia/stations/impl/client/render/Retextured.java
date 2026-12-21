package com.aura.lamplight.ambrosia.stations.impl.client.render;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.BakedQuad.MaterialInfo;
import net.minecraft.client.resources.model.sprite.Material.Baked;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

final class Retextured implements BlockStateModel {
   private static final Map<BlockStateModel, Map<Identifier, Retextured>> MADE = new WeakHashMap<>();
   private final BlockStateModel model;
   private final TextureAtlasSprite sprite;
   private final Map<BlockStateModelPart, Retextured.Part> parts = new WeakHashMap<>();
   private final List<BlockStateModelPart> own = new ArrayList<>();

   private Retextured(BlockStateModel model, TextureAtlasSprite sprite) {
      this.model = model;
      this.sprite = sprite;
   }

   static BlockStateModel of(BlockStateModel model, Identifier texture) {
      return MADE.computeIfAbsent(model, key -> new HashMap<>()).computeIfAbsent(texture, key -> new Retextured(model, SceneDraw.blockSprite(key)));
   }

   public void collectParts(RandomSource random, List<BlockStateModelPart> into) {
      this.own.clear();
      this.model.collectParts(random, this.own);

      for (BlockStateModelPart part : this.own) {
         into.add(this.parts.computeIfAbsent(part, x$0 -> new Retextured.Part(x$0)));
      }
   }

   public Baked particleMaterial() {
      return this.model.particleMaterial();
   }

   public int materialFlags() {
      return this.model.materialFlags();
   }

   private List<BakedQuad> move(List<BakedQuad> quads) {
      List<BakedQuad> moved = new ArrayList<>(quads.size());

      for (BakedQuad quad : quads) {
         MaterialInfo material = quad.materialInfo();
         TextureAtlasSprite from = material.sprite();
         moved.add(
            new BakedQuad(
               quad.position0(),
               quad.position1(),
               quad.position2(),
               quad.position3(),
               this.move(from, quad.packedUV0()),
               this.move(from, quad.packedUV1()),
               this.move(from, quad.packedUV2()),
               this.move(from, quad.packedUV3()),
               quad.direction(),
               new MaterialInfo(
                  this.sprite,
                  material.layer(),
                  material.itemRenderType(),
                  material.tintIndex(),
                  material.shade(),
                  material.lightEmission()
               )
            )
         );
      }

      return moved;
   }

   private long move(TextureAtlasSprite from, long uv) {
      float across = (UVPair.unpackU(uv) - from.getU0()) / (from.getU1() - from.getU0());
      float down = (UVPair.unpackV(uv) - from.getV0()) / (from.getV1() - from.getV0());
      return UVPair.pack(
         this.sprite.getU0() + across * (this.sprite.getU1() - this.sprite.getU0()), this.sprite.getV0() + down * (this.sprite.getV1() - this.sprite.getV0())
      );
   }

   private final class Part implements BlockStateModelPart {
      private final BlockStateModelPart part;
      private final Object[] seen = new Object[7];
      private final Object[] drawn = new Object[7];

      private Part(BlockStateModelPart part) {
         this.part = part;
      }

      public List<BakedQuad> getQuads(@Nullable Direction side) {
         List<BakedQuad> quads = this.part.getQuads(side);
         int at = side == null ? 6 : side.get3DDataValue();
         if (this.seen[at] != quads) {
            this.seen[at] = quads;
            this.drawn[at] = Retextured.this.move(quads);
         }

         return (List<BakedQuad>)this.drawn[at];
      }

      public boolean useAmbientOcclusion() {
         return this.part.useAmbientOcclusion();
      }

      public Baked particleMaterial() {
         return this.part.particleMaterial();
      }

      public int materialFlags() {
         return this.part.materialFlags();
      }
   }
}
