package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Optional;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record Visual(
   Optional<Identifier> model,
   Optional<Identifier> mesh,
   Optional<Identifier> texture,
   Optional<Item> item,
   Optional<BlockState> block,
   Vector3fc anchor,
   int tint,
   boolean translucent,
   boolean emissive,
   boolean doubleSided,
   float glass,
   boolean litAsBlock,
   boolean held,
   ItemDisplayContext itemDisplay
) {
   public static final Vector3fc DEFAULT_ANCHOR = new Vector3f(8.0F, 0.0F, 8.0F);
   public static final Vector3fc MESH_ANCHOR = new Vector3f();
   public static final int WHITE = -1;
   public static final Codec<Integer> COLOR = Codec.either(Codec.INT, Codec.STRING)
      .comapFlatMap(either -> (DataResult)either.map(DataResult::success, Visual::parseColor), argb -> Either.right(String.format("#%08X", argb)));
   public static final Codec<BlockState> BLOCK_STATE = Codec.either(
         Codec.STRING.comapFlatMap(Visual::parseBlockState, BlockStateParser::serialize), BlockState.CODEC
      )
      .xmap(either -> (BlockState)either.map(state -> state, state -> state), Either::left);
   public static final Codec<Visual> CODEC = StrictCodecs.<Visual>record(
         instance -> instance.group(
               StrictCodecs.optional(Identifier.CODEC, "model").forGetter(Visual::model),
               StrictCodecs.optional(Identifier.CODEC, "mesh").forGetter(Visual::mesh),
               StrictCodecs.optional(Identifier.CODEC, "texture").forGetter(Visual::texture),
               StrictCodecs.optional(BuiltInRegistries.ITEM.byNameCodec(), "item").forGetter(Visual::item),
               StrictCodecs.optional(BLOCK_STATE, "block").forGetter(Visual::block),
               StrictCodecs.optional(StrictCodecs.VEC3, "anchor").forGetter(v -> Optional.of(new Vector3f(v.anchor))),
               StrictCodecs.optional(COLOR, "tint", -1).forGetter(Visual::tint),
               StrictCodecs.optional(Codec.BOOL, "translucent", false).forGetter(Visual::translucent),
               StrictCodecs.optional(Codec.BOOL, "emissive", false).forGetter(Visual::emissive),
               StrictCodecs.optional(Codec.BOOL, "double_sided", false).forGetter(Visual::doubleSided),
               StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "glass", 0.0F).forGetter(Visual::glass),
               StrictCodecs.optional(Codec.BOOL, "lit_as_block", false).forGetter(Visual::litAsBlock),
               StrictCodecs.optional(Codec.BOOL, "held", false).forGetter(Visual::held),
               StrictCodecs.optional(ItemDisplayContext.CODEC, "item_display", ItemDisplayContext.FIXED).forGetter(Visual::itemDisplay)
            )
            .apply(
               instance,
               (model, mesh, texture, item, block, anchor, tint, translucent, emissive, doubleSided, glass, litAsBlock, held, itemDisplay) -> new Visual(
                  model,
                  mesh,
                  texture,
                  item,
                  block,
                  anchor.<Vector3fc>map(v -> (Vector3fc)v).orElse(mesh.isPresent() ? MESH_ANCHOR : DEFAULT_ANCHOR),
                  tint,
                  translucent,
                  emissive,
                  doubleSided,
                  glass,
                  litAsBlock,
                  held,
                  itemDisplay
               )
            )
      )
      .comapFlatMap(Visual::validate, visual -> visual);

   @SuppressWarnings("unused")
   public Visual {
      Vector3fc var15 = new Vector3f(anchor);
      translucent = translucent || tint >>> 24 < 255 || glass > 0.0F;
   }

   public Visual(
      Optional<Identifier> model,
      Optional<Identifier> mesh,
      Optional<Identifier> texture,
      Optional<Item> item,
      Optional<BlockState> block,
      Vector3fc anchor,
      int tint,
      boolean translucent,
      boolean emissive,
      boolean doubleSided,
      float glass,
      boolean litAsBlock,
      boolean held
   ) {
      this(model, mesh, texture, item, block, anchor, tint, translucent, emissive, doubleSided, glass, litAsBlock, held, ItemDisplayContext.FIXED);
   }

   public Visual(
      Optional<Identifier> model,
      Optional<Identifier> mesh,
      Optional<Identifier> texture,
      Optional<Item> item,
      Optional<BlockState> block,
      Vector3fc anchor,
      int tint,
      boolean translucent,
      boolean emissive,
      boolean doubleSided,
      float glass,
      boolean litAsBlock
   ) {
      this(model, mesh, texture, item, block, anchor, tint, translucent, emissive, doubleSided, glass, litAsBlock, false);
   }

   public Visual(
      Optional<Identifier> model,
      Optional<Identifier> mesh,
      Optional<Identifier> texture,
      Optional<Item> item,
      Optional<BlockState> block,
      Vector3fc anchor,
      int tint,
      boolean translucent,
      boolean emissive,
      boolean doubleSided,
      float glass
   ) {
      this(model, mesh, texture, item, block, anchor, tint, translucent, emissive, doubleSided, glass, false);
   }

   public static Visual ofModel(Identifier model) {
      return new Visual(
         Optional.of(model), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), DEFAULT_ANCHOR, -1, false, false, false, 0.0F
      );
   }

   public static Visual ofMesh(Identifier mesh, Identifier texture) {
      return new Visual(
         Optional.empty(), Optional.of(mesh), Optional.of(texture), Optional.empty(), Optional.empty(), MESH_ANCHOR, -1, false, false, false, 0.0F
      );
   }

   public static Visual ofItem(Item item) {
      return new Visual(
         Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(item), Optional.empty(), DEFAULT_ANCHOR, -1, false, false, false, 0.0F
      );
   }

   public static Visual ofBlock(BlockState state) {
      return new Visual(
         Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(state), DEFAULT_ANCHOR, -1, false, false, false, 0.0F
      );
   }

   public Visual withTint(int argb) {
      return new Visual(
         this.model,
         this.mesh,
         this.texture,
         this.item,
         this.block,
         this.anchor,
         argb,
         this.translucent,
         this.emissive,
         this.doubleSided,
         this.glass,
         this.litAsBlock,
         this.held,
         this.itemDisplay
      );
   }

   public Visual withAnchor(Vector3fc newAnchor) {
      return new Visual(
         this.model,
         this.mesh,
         this.texture,
         this.item,
         this.block,
         newAnchor,
         this.tint,
         this.translucent,
         this.emissive,
         this.doubleSided,
         this.glass,
         this.litAsBlock,
         this.held,
         this.itemDisplay
      );
   }

   public Visual asTranslucent() {
      return new Visual(
         this.model,
         this.mesh,
         this.texture,
         this.item,
         this.block,
         this.anchor,
         this.tint,
         true,
         this.emissive,
         this.doubleSided,
         this.glass,
         this.litAsBlock,
         this.held,
         this.itemDisplay
      );
   }

   public Visual asEmissive() {
      return new Visual(
         this.model,
         this.mesh,
         this.texture,
         this.item,
         this.block,
         this.anchor,
         this.tint,
         this.translucent,
         true,
         this.doubleSided,
         this.glass,
         this.litAsBlock,
         this.held,
         this.itemDisplay
      );
   }

   public Visual asDoubleSided() {
      return new Visual(
         this.model,
         this.mesh,
         this.texture,
         this.item,
         this.block,
         this.anchor,
         this.tint,
         this.translucent,
         this.emissive,
         true,
         this.glass,
         this.litAsBlock,
         this.held,
         this.itemDisplay
      );
   }

   public Visual asGlass(float clarity) {
      return new Visual(
         this.model,
         this.mesh,
         this.texture,
         this.item,
         this.block,
         this.anchor,
         this.tint,
         true,
         this.emissive,
         this.doubleSided,
         clarity,
         this.litAsBlock,
         this.held,
         this.itemDisplay
      );
   }

   public static Visual ofHeld() {
      return new Visual(
         Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), DEFAULT_ANCHOR, -1, false, false, false, 0.0F, false, true
      );
   }

   public Visual withItemDisplay(ItemDisplayContext context) {
      return new Visual(
         this.model,
         this.mesh,
         this.texture,
         this.item,
         this.block,
         this.anchor,
         this.tint,
         this.translucent,
         this.emissive,
         this.doubleSided,
         this.glass,
         this.litAsBlock,
         this.held,
         context
      );
   }

   public Visual withTexture(Identifier sprite) {
      return new Visual(
         this.model,
         this.mesh,
         Optional.of(sprite),
         this.item,
         this.block,
         this.anchor,
         this.tint,
         this.translucent,
         this.emissive,
         this.doubleSided,
         this.glass,
         this.litAsBlock,
         this.held,
         this.itemDisplay
      );
   }

   public Visual asLitAsBlock() {
      return new Visual(
         this.model,
         this.mesh,
         this.texture,
         this.item,
         this.block,
         this.anchor,
         this.tint,
         this.translucent,
         this.emissive,
         this.doubleSided,
         this.glass,
         true,
         this.held,
         this.itemDisplay
      );
   }

   private static DataResult<Visual> validate(Visual visual) {
      int count = (visual.model.isPresent() ? 1 : 0)
         + (visual.mesh.isPresent() ? 1 : 0)
         + (visual.item.isPresent() ? 1 : 0)
         + (visual.block.isPresent() ? 1 : 0)
         + (visual.held ? 1 : 0);
      if (count != 1) {
         return DataResult.error(() -> "A visual needs exactly one of \"model\", \"mesh\", \"item\", \"block\", \"held\"");
      } else if (visual.mesh.isPresent() && visual.texture.isEmpty()) {
         return DataResult.error(() -> "A \"mesh\" needs a \"texture\"");
      } else {
         return visual.texture.isPresent() && visual.mesh.isEmpty() && visual.model.isEmpty()
            ? DataResult.error(() -> "\"texture\" goes with a \"mesh\" or a \"model\" only")
            : DataResult.success(visual);
      }
   }

   private static DataResult<BlockState> parseBlockState(String text) {
      try {
         return DataResult.success(BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, text, false).blockState());
      } catch (CommandSyntaxException e) {
         return DataResult.error(() -> "Not a block state: " + text + " (" + e.getMessage() + ")");
      }
   }

   private static DataResult<Integer> parseColor(String text) {
      String hex = text.startsWith("#") ? text.substring(1) : text;

      try {
         long value = Long.parseLong(hex, 16);
         if (hex.length() == 6) {
            return DataResult.success((int)(4278190080L | value));
         } else {
            return hex.length() == 8 ? DataResult.success((int)value) : DataResult.error(() -> "Colour must be #RRGGBB or #AARRGGBB: " + text);
         }
      } catch (NumberFormatException e) {
         return DataResult.error(() -> "Not a colour: " + text);
      }
   }
}
