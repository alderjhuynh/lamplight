package com.aura.lamplight.ambrosia.stations.impl.client.render;

import com.aura.lamplight.client.mixin.ambrosia.stations.RenderTypeAccessor;
import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.platform.CompareOp;
import java.util.function.Function;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderSetup.OutlineProperty;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

public final class StationsRenderTypes {
   private static final CompareOp DEPTH_TEST = CompareOp.GREATER_THAN_OR_EQUAL;

   private static final RenderPipeline LIGHT_POOL = RenderPipeline.builder(RenderPipelines.ENTITY_EMISSIVE_SNIPPET)
      .withLocation(StationsMod.id("pipeline/stations_light_pool"))
      .withShaderDefine("ALPHA_CUTOUT", 0.1F)
      .withShaderDefine("PER_FACE_LIGHTING")
      .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
      .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.DST_COLOR, BlendFactor.ONE)))
      .withDepthStencilState(new DepthStencilState(DEPTH_TEST, false))
      .withCull(false)
      .build();
   private static final RenderPipeline TRANSLUCENT_CULL_NO_DEPTH = translucent("stations_translucent_cull_no_depth", true, DEPTH_TEST);
   private static final RenderPipeline TRANSLUCENT_NO_DEPTH = translucent("stations_translucent_no_depth", false, DEPTH_TEST);
   private static final RenderPipeline TRANSLUCENT_CULL_SEE_THROUGH = translucent("stations_translucent_see_through", true, CompareOp.ALWAYS_PASS);
   private static final Function<Identifier, RenderType> GHOST_HAND_TYPE = Util.memoize(
      texture -> create(
         "stations_ghost_hand",
         RenderSetup.builder(TRANSLUCENT_CULL_SEE_THROUGH)
            .withTexture("Sampler0", texture)
            .useLightmap()
            .useOverlay()
            .sortOnUpload()
            .createRenderSetup()
      )
   );
   private static final Function<Identifier, RenderType> LIGHT_POOL_TYPE = Util.memoize(
      texture -> create(
         "stations_light_pool",
         RenderSetup.builder(LIGHT_POOL)
            .withTexture("Sampler0", texture)
            .useOverlay()
            .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
            .createRenderSetup()
      )
   );
   private static final Function<Identifier, RenderType> GHOST_TYPE = Util.memoize(
      texture -> create(
         "stations_ghost",
         RenderSetup.builder(TRANSLUCENT_NO_DEPTH).withTexture("Sampler0", texture).useLightmap().useOverlay().sortOnUpload().createRenderSetup()
      )
   );
   private static final RenderType ITEM = create(
      "stations_item",
      RenderSetup.builder(RenderPipelines.ENTITY_TRANSLUCENT_CULL)
         .withTexture("Sampler0", TextureAtlas.LOCATION_BLOCKS)
         .useLightmap()
         .useOverlay()
         .sortOnUpload()
         .setOutline(OutlineProperty.AFFECTS_OUTLINE)
         .createRenderSetup()
   );
   private static final RenderType CLEAR = create(
      "stations_clear",
      RenderSetup.builder(TRANSLUCENT_CULL_NO_DEPTH)
         .withTexture("Sampler0", TextureAtlas.LOCATION_BLOCKS)
         .useLightmap()
         .useOverlay()
         .sortOnUpload()
         .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
         .setOutline(OutlineProperty.AFFECTS_OUTLINE)
         .createRenderSetup()
   );

   private StationsRenderTypes() {
   }

   private static RenderPipeline translucent(String name, boolean cull, CompareOp depth) {
      return RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
         .withLocation(StationsMod.id("pipeline/" + name))
         .withShaderDefine("ALPHA_CUTOUT", 0.1F)
         .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
         .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
         .withDepthStencilState(new DepthStencilState(depth, false))
         .withCull(cull)
         .build();
   }

   private static RenderType create(String name, RenderSetup setup) {
      return RenderTypeAccessor.stations$create(name, setup);
   }

   static RenderType ghostHand(Identifier texture) {
      return GHOST_HAND_TYPE.apply(texture);
   }

   static RenderType lightPool(Identifier texture) {
      return LIGHT_POOL_TYPE.apply(texture);
   }

   public static RenderType ghostEntity(Identifier texture) {
      return GHOST_TYPE.apply(texture);
   }

   static RenderType itemSheet() {
      return ITEM;
   }

   static RenderType clearBlockSheet() {
      return CLEAR;
   }

   public static RenderType cutoutBlockSheet() {
      return RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS);
   }

   public static RenderType translucentCullBlockSheet() {
      return RenderTypes.entityTranslucentCullItemTarget(TextureAtlas.LOCATION_BLOCKS);
   }

   public static RenderType solidBlockSheet() {
      return RenderTypes.entitySolid(TextureAtlas.LOCATION_BLOCKS);
   }

   static {
      ShaderPipelines.assign(LIGHT_POOL, "EMISSIVE_ENTITIES");
      ShaderPipelines.assign(TRANSLUCENT_CULL_NO_DEPTH, "ENTITIES_TRANSLUCENT");
      ShaderPipelines.assign(TRANSLUCENT_NO_DEPTH, "ENTITIES_TRANSLUCENT");
      ShaderPipelines.assign(TRANSLUCENT_CULL_SEE_THROUGH, "ENTITIES_TRANSLUCENT");
   }
}
