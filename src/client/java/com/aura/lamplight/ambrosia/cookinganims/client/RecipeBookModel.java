package com.aura.lamplight.ambrosia.cookinganims.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.aura.lamplight.ambrosia.cookinganims.CookingAnims;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

final class RecipeBookModel {
   static final Identifier TEXTURE = CookingAnims.id("textures/entity/recipe_book.png");
   private static final Quaternionf FROM_EXPORT = new Quaternionf().rotationZ((float) Math.PI);
   private final ModelPart root;
   private final ModelPart frontCover;
   private final ModelPart backCover;
   private final ModelPart frontPages;
   private final ModelPart backPages;
   private final ModelPart frontFlip;
   private final ModelPart backFlip;

   private RecipeBookModel(ModelPart root) {
      this.root = root;
      this.frontCover = root.getChild("front_cover");
      this.backCover = root.getChild("back_cover");
      this.frontPages = root.getChild("front_pages");
      this.backPages = root.getChild("back_pages");
      this.frontFlip = root.getChild("front_flip");
      this.backFlip = root.getChild("back_flip");
   }

   static RecipeBookModel bake() {
      return new RecipeBookModel(createBodyLayer().bakeRoot());
   }

   private static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      root.addOrReplaceChild(
         "spine",
         CubeListBuilder.create()
            .texOffs(28, 0)
            .addBox(0.0F, -5.0F, -1.0F, 0.25F, 10.0F, 2.0F, new CubeDeformation(0.0F))
            .texOffs(0, 12)
            .addBox(0.25F, -3.25F, -1.25F, 0.25F, 0.5F, 2.5F, new CubeDeformation(0.0F))
            .texOffs(7, 12)
            .addBox(0.25F, -0.25F, -1.25F, 0.25F, 0.5F, 2.5F, new CubeDeformation(0.0F))
            .texOffs(14, 12)
            .addBox(0.25F, 2.75F, -1.25F, 0.25F, 0.5F, 2.5F, new CubeDeformation(0.0F)),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      root.addOrReplaceChild(
         "front_cover",
         CubeListBuilder.create()
            .texOffs(0, 0)
            .addBox(-6.0F, -5.0F, 0.0F, 6.25F, 10.0F, 0.25F, new CubeDeformation(0.01F))
            .texOffs(21, 12)
            .addBox(-6.0F, -5.0F, 0.0F, 1.0F, 1.0F, 0.25F, new CubeDeformation(0.05F))
            .texOffs(24, 12)
            .addBox(-6.0F, 4.0F, 0.0F, 1.0F, 1.0F, 0.25F, new CubeDeformation(0.05F)),
         PartPose.offset(0.0F, 0.0F, 1.0F)
      );
      root.addOrReplaceChild(
         "back_cover",
         CubeListBuilder.create()
            .texOffs(14, 0)
            .addBox(-6.0F, -5.0F, -0.25F, 6.25F, 10.0F, 0.25F, new CubeDeformation(0.01F))
            .texOffs(21, 14)
            .addBox(-6.0F, -5.0F, -0.25F, 1.0F, 1.0F, 0.25F, new CubeDeformation(0.05F))
            .texOffs(24, 14)
            .addBox(-6.0F, 4.0F, -0.25F, 1.0F, 1.0F, 0.25F, new CubeDeformation(0.05F)),
         PartPose.offset(0.0F, 0.0F, -1.0F)
      );
      root.addOrReplaceChild(
         "front_pages",
         CubeListBuilder.create().texOffs(34, 0).addBox(-6.0F, -4.0F, 0.0F, 6.0F, 8.0F, 1.0F, new CubeDeformation(0.0F)),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      root.addOrReplaceChild(
         "back_pages",
         CubeListBuilder.create().texOffs(49, 0).addBox(-6.0F, -4.0F, -1.0F, 6.0F, 8.0F, 1.0F, new CubeDeformation(0.0F)),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      root.addOrReplaceChild(
         "front_flip",
         CubeListBuilder.create().texOffs(34, 10).addBox(-6.0F, -4.0F, 0.0F, 6.0F, 8.0F, 0.0F, new CubeDeformation(0.0F)),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      root.addOrReplaceChild(
         "back_flip",
         CubeListBuilder.create().texOffs(49, 10).addBox(-6.0F, -4.0F, 0.0F, 6.0F, 8.0F, 0.0F, new CubeDeformation(0.0F)),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 64, 32);
   }

   void setupAnim(float angle) {
      float rise = -Mth.sin(angle);
      this.frontCover.yRot = angle;
      this.backCover.yRot = -angle;
      this.frontPages.x = rise;
      this.frontPages.yRot = angle;
      this.backPages.x = rise;
      this.backPages.yRot = -angle;
      this.frontFlip.x = rise;
      this.frontFlip.yRot = angle;
      this.backFlip.x = rise;
      this.backFlip.yRot = -angle;
   }

   void render(PoseStack poseStack, VertexConsumer consumer, int light, int overlay) {
      poseStack.pushPose();
      poseStack.mulPose(FROM_EXPORT);
      this.root.render(poseStack, consumer, light, overlay);
      poseStack.popPose();
   }
}
