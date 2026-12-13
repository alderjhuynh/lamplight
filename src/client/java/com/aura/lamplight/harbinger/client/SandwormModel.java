package com.aura.lamplight.harbinger.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class SandwormModel extends EntityModel<SandwormRenderState> {
	private static final int PETALS = 5;
	private static final float PETAL_CLOSED = -1.40F;
	private static final float PETAL_OPEN = -0.85F;

	private final ModelPart head;
	private final ModelPart[] plates = new ModelPart[PETALS];

	public SandwormModel(ModelPart root) {
		super(root);
		this.head = root.getChild("head");
		for (int i = 0; i < PETALS; i++) {
			this.plates[i] = this.head.getChild("petal_" + i).getChild("plate");
		}
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-14.0F, -12.0F, -14.0F, 28.0F, 12.0F, 28.0F)
				.texOffs(0, 96).addBox(-9.0F, -13.0F, -9.0F, 18.0F, 1.0F, 18.0F),
				PartPose.offset(0.0F, 24.0F, 0.0F));

		for (int i = 0; i < PETALS; i++) {
			PartDefinition pivot = head.addOrReplaceChild("petal_" + i, CubeListBuilder.create(),
					PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.0F, i * Mth.TWO_PI / PETALS, 0.0F));

			CubeListBuilder plate = CubeListBuilder.create()
					.texOffs(0, 0).addBox(-7.5F, -1.5F, -24.0F, 15.0F, 3.0F, 24.0F);
			plate.texOffs(0, 64);
			for (int row = 0; row < 2; row++) {
				for (int column = 0; column < 3; column++) {
					plate.addBox(-6.0F + column * 4.5F, -10.5F, -20.0F + row * 9.0F, 3.0F, 9.0F, 3.0F);
				}
			}
			pivot.addOrReplaceChild("plate", plate,
					PartPose.offsetAndRotation(0.0F, 0.0F, -10.0F, PETAL_OPEN, 0.0F, 0.0F));
		}

		return LayerDefinition.create(mesh, 128, 128);
	}

	@Override
	public void setupAnim(SandwormRenderState state) {
		super.setupAnim(state);
		this.head.y = 24.0F - state.headLift * 16.0F;

		float open = Mth.clamp((state.emergeProgress - 0.45F) / 0.4F, 0.0F, 1.0F);
		float tilt = Mth.lerp(open * open * (3.0F - 2.0F * open), PETAL_CLOSED, PETAL_OPEN);
		for (ModelPart plate : this.plates) {
			plate.xRot = tilt;
		}
	}
}
