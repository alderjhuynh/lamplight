package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Optional;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record InventoryLayout(
   Vector3fc pos, Vector3fc rotation, float spacing, float size, Optional<BlockState> surface, int slotColor, InventoryLayout.Show show
) {
   public static final int DEFAULT_SLOT_COLOR = 1711276032;
   public static final int COLUMNS = 9;
   public static final int ROWS = 4;
   public static final float HOTBAR_GAP = 0.3F;
   public static final float MARGIN = 0.35F;
   public static final Codec<InventoryLayout> CODEC = StrictCodecs.<InventoryLayout>record(
      instance -> instance.group(
            StrictCodecs.VEC3.fieldOf("pos").forGetter(layout -> new Vector3f(layout.pos)),
            StrictCodecs.optional(StrictCodecs.VEC3, "rotation", new Vector3f()).forGetter(layout -> new Vector3f(layout.rotation)),
            StrictCodecs.optional(Codec.floatRange(0.5F, 32.0F), "spacing", 2.6F).forGetter(InventoryLayout::spacing),
            StrictCodecs.optional(Codec.floatRange(0.5F, 32.0F), "size", 2.1F).forGetter(InventoryLayout::size),
            StrictCodecs.optional(Visual.BLOCK_STATE, "surface").forGetter(InventoryLayout::surface),
            StrictCodecs.optional(Visual.COLOR, "slot_color", 1711276032).forGetter(InventoryLayout::slotColor),
            StrictCodecs.optional(InventoryLayout.Show.CODEC, "show", InventoryLayout.Show.ALWAYS).forGetter(InventoryLayout::show)
         )
         .apply(instance, InventoryLayout::new)
   );
   
   @SuppressWarnings("unused")
   public InventoryLayout {
      Vector3fc var8 = new Vector3f(pos);
      Vector3fc var9 = new Vector3f(rotation);
   }

   public Matrix4f matrix() {
      return new Matrix4f().translate(this.pos.x(), this.pos.y(), this.pos.z()).rotate(Transform.toQuaternion(this.rotation, new Quaternionf()));
   }

   public Vector3f slotOffset(int slot) {
      int column = slot % 9;
      int row = slot < 9 ? 0 : 4 - slot / 9;
      float x = 4.0F - column;
      float depth = 4.3F;
      float z = -depth / 2.0F + 0.5F + row + (row > 0 ? 0.3F : 0.0F);
      return new Vector3f(x * this.spacing, 0.0F, z * this.spacing);
   }

   public float boardWidth() {
      return 9.7F * this.spacing;
   }

   public float boardDepth() {
      return 5.0F * this.spacing;
   }

   public enum Show implements StringRepresentable {
      ALWAYS("always"),
      TOGGLE("toggle");

      public static final Codec<InventoryLayout.Show> CODEC = StringRepresentable.fromEnum(InventoryLayout.Show::values);
      private final String name;

      Show(String name) {
         this.name = name;
      }

      public String getSerializedName() {
         return this.name;
      }
   }
}
