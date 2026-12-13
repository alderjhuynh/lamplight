package com.aura.lamplight.harbinger.client;

import com.aura.lamplight.harbinger.Harbinger;
import com.aura.lamplight.harbinger.sandworm.SandwormEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public class SandwormRenderer extends MobRenderer<SandwormEntity, SandwormRenderState, SandwormModel> {
	private static final Identifier TEXTURE = Harbinger.id("textures/entity/sandworm.png");
	private static final float HEAD_SEGMENT_SIZE = 1.9F;
	private static final float TAIL_SEGMENT_SIZE = 1.1F;

	private final SandwormSegmentModel segmentModel;
	private final Vec3[] sampled = new Vec3[SandwormEntity.SEGMENT_COUNT];

	public SandwormRenderer(EntityRendererProvider.Context context) {
		super(context, new SandwormModel(context.bakeLayer(SandwormModelLayers.HEAD)), 1.8F);
		this.segmentModel = new SandwormSegmentModel(context.bakeLayer(SandwormModelLayers.SEGMENT));
	}

	@Override
	public SandwormRenderState createRenderState() {
		return new SandwormRenderState();
	}

	@Override
	public void extractRenderState(SandwormEntity entity, SandwormRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.headLift = entity.getHeadLift(partialTick);
		state.emergeProgress = entity.getEmergeProgress(partialTick);

		Vec3 origin = new Vec3(state.x, state.y, state.z);
		Vec3 head = entity.getHeadPosition(partialTick);
		entity.sampleSegments(head, this.sampled);
		Vec3 ahead = head;
		for (int i = 0; i < this.sampled.length; i++) {
			Vec3 position = this.sampled[i];
			state.segmentOffsets[i] = position.subtract(origin);
			Vec3 toward = ahead.subtract(position);
			state.segmentDirections[i] = toward.lengthSqr() > 1.0E-8 ? toward.normalize() : new Vec3(0.0, 1.0, 0.0);
			ahead = position;
		}
	}

	@Override
	public void submit(SandwormRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);

		RenderType renderType = this.segmentModel.renderType(TEXTURE);
		int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
		int count = state.segmentOffsets.length;
		for (int i = 0; i < count; i++) {
			Vec3 offset = state.segmentOffsets[i];
			Vec3 direction = state.segmentDirections[i];
			float size = Mth.lerp(count > 1 ? (float) i / (count - 1) : 0.0F, HEAD_SEGMENT_SIZE, TAIL_SEGMENT_SIZE);

			poseStack.pushPose();
			poseStack.translate(offset.x, offset.y, offset.z);
			poseStack.mulPose(new Quaternionf().rotationTo(0.0F, 0.0F, 1.0F, (float) direction.x, (float) direction.y, (float) direction.z));
			poseStack.scale(size, size, size);
			collector.submitModel(this.segmentModel, state, poseStack, renderType, state.lightCoords, overlay, -1, null, state.outlineColor, null);
			poseStack.popPose();
		}
	}

	@Override
	protected AABB getBoundingBoxForCulling(SandwormEntity entity) {
		double reach = SandwormEntity.SEGMENT_COUNT * SandwormEntity.SEGMENT_SPACING;
		return super.getBoundingBoxForCulling(entity).inflate(reach, reach * 0.5, reach);
	}

	@Override
	protected float getFlipDegrees() {
		return 0.0F;
	}

	@Override
	public Identifier getTextureLocation(SandwormRenderState state) {
		return TEXTURE;
	}
}
