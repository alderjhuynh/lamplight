package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.client.CrimsonStepClient;
import com.aura.lamplight.folio.client.CrimsonStepRenderTypes;
import com.aura.lamplight.folio.client.fx.EntityFxRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
@SuppressWarnings("rawtypes")
public abstract class CrimsonStepGhostMixin {
    private static final String SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";

    @Inject(method = SUBMIT, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;shouldRenderLayers(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)Z"))
    private void lamplight$crimsonGhost(final LivingEntityRenderState state, final PoseStack poseStack,
                                        final SubmitNodeCollector collector, final CameraRenderState camera, final CallbackInfo ci) {
        Integer entityId = ((FabricRenderState) (Object) state).getData(EntityFxRenderState.ENTITY_ID);
        if (entityId == null) {
            return;
        }
        List<CrimsonStepClient.GhostView> views = CrimsonStepClient.ghostViews(entityId);
        if (views.isEmpty()) {
            return;
        }

        LivingEntityRenderer renderer = (LivingEntityRenderer) (Object) this;
        Identifier texture = (Identifier) renderer.getTextureLocation(state);

        Minecraft mc = Minecraft.getInstance();
        boolean localFirstPerson = mc.player != null && mc.player.getId() == entityId
            && mc.options.getCameraType().isFirstPerson();

        for (CrimsonStepClient.GhostView view : views) {
            if (view.alpha() <= 0.0F || (view.overlay() && localFirstPerson)) {
                continue;
            }
            Vec3 from = view.from();
            double dx = from.x - state.x;
            double dy = from.y - state.y;
            double dz = from.z - state.z;
            if (!view.overlay() && dx * dx + dy * dy + dz * dz < 0.0025D) {
                continue;
            }
            int tint = ((int) (view.alpha() * 255.0F) << 24) | 0xFFFFFF;

            poseStack.pushPose();
            Matrix4f shifted = new Matrix4f().translate((float) dx, (float) dy, (float) dz).mul(poseStack.last().pose());
            poseStack.last().pose().set(shifted);
            collector.submitModel((Model) renderer.getModel(), state, poseStack,
                CrimsonStepRenderTypes.ghostHull(texture), state.lightCoords, OverlayTexture.NO_OVERLAY, tint, null, 0, null);
            collector.submitModel((Model) renderer.getModel(), state, poseStack,
                CrimsonStepRenderTypes.ghost(texture), state.lightCoords, OverlayTexture.NO_OVERLAY, tint, null, 0, null);
            poseStack.popPose();
        }
    }
}
