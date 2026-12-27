package com.aura.lamplight.folio.client.wind;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class GalefistLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    GalefistLayer(final RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(
        final PoseStack poseStack, final SubmitNodeCollector collector, final int light,
        final AvatarRenderState state, final float yRot, final float xRot
    ) {
        Minecraft mc = Minecraft.getInstance();
        if (!GalefistClient.isAnimating(state.id) || mc.gui.screen() != null) {
            return;
        }
        poseStack.pushPose();
        getParentModel().translateToHand(state, state.mainArm, poseStack);
        float x = state.mainArm == HumanoidArm.RIGHT ? -1.0F / 16.0F : 1.0F / 16.0F;
        Vector3f elbow = poseStack.last().pose().transformPosition(new Vector3f(x, 3.0F / 16.0F, 0.0F));
        Vector3f fist = poseStack.last().pose().transformPosition(new Vector3f(x, 10.0F / 16.0F, 0.0F));
        poseStack.popPose();

        Vec3 camera = mc.gameRenderer.mainCamera().position();
        Vec3 fromOwner = camera.subtract(state.x, state.y, state.z);
        Vec3 elbowOffset = fromOwner.add(elbow.x, elbow.y, elbow.z);
        Vec3 fistOffset = fromOwner.add(fist.x, fist.y, fist.z);
        if (fistOffset.lengthSqr() < 9.0D) {
            GalefistClient.anchor(state.id, elbowOffset, fistOffset);
        }
    }
}
