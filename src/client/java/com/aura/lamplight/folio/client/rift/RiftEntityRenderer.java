package com.aura.lamplight.folio.client.rift;

import com.aura.lamplight.folio.entity.RiftEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class RiftEntityRenderer extends EntityRenderer<RiftEntity, RiftRenderState> {

    public RiftEntityRenderer(final EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public RiftRenderState createRenderState() {
        return new RiftRenderState();
    }

    @Override
    protected boolean affectedByCulling(final RiftEntity entity) {
        return false;
    }

    @Override
    public void extractRenderState(final RiftEntity rift, final RiftRenderState state, final float partialTicks) {
        super.extractRenderState(rift, state, partialTicks);
        state.offset = rift.shownCenter(partialTicks).subtract(state.x, state.y, state.z);
        state.size = rift.shownSize(partialTicks);
        state.intensity = 0.35F + 0.65F * rift.charge();

        int phase = rift.phase();
        if (phase == RiftEntity.OPEN) {
            float pop = Mth.clamp(rift.phaseAge(partialTicks) / 8.0F, 0.0F, 1.0F);
            state.size *= 1.0F + 0.45F * Mth.sin(pop * Mth.PI);
        } else {
            float t = Mth.clamp(rift.phaseAge(partialTicks) / RiftEntity.COLLAPSE_TICKS, 0.0F, 1.0F);
            state.size *= 1.0F - 0.85F * t * t;
        }
    }

    @Override
    public void submit(final RiftRenderState state, final PoseStack pose, final SubmitNodeCollector collector,
                       final CameraRenderState camera) {
        Vec3 center = new Vec3(state.x, state.y, state.z).add(state.offset);
        pose.pushPose();
        pose.translate(state.offset);
        RiftGeometry.rift(pose, collector, center.subtract(camera.pos), state.size, state.intensity, state.ageInTicks);
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }
}
