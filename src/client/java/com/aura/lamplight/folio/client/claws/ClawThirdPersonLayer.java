package com.aura.lamplight.folio.client.claws;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;

public final class ClawThirdPersonLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    public ClawThirdPersonLayer(final RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords,
                       final AvatarRenderState state, final float yRot, final float xRot) {
        ClawVisual claws = ((FabricRenderState) state).getData(ClawVisual.KEY);
        if (claws == null || state.isInvisible) {
            return;
        }
        for (HumanoidArm arm : HumanoidArm.values()) {
            poseStack.pushPose();
            this.getParentModel().translateToHand(state, arm, poseStack);
            // translateToHand nudges slim arms; the slim mesh is already centred for that.
            ClawRenderer.submit(poseStack, collector, lightCoords, claws.slim(), arm == HumanoidArm.RIGHT, claws.grow());
            poseStack.popPose();
        }
    }
}
