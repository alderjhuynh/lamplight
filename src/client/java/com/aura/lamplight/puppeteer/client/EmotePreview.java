package com.aura.lamplight.puppeteer.client;

import com.aura.lamplight.puppeteer.animation.AnimationDefinition;
import com.aura.lamplight.puppeteer.animation.AnimationDefinitions;
import com.aura.lamplight.puppeteer.emote.Emote;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class EmotePreview {
    private EmotePreview() {}

    private static final float REPEAT_GAP_TICKS = 10.0F;
    private static final float HEIGHT_IN_BLOCKS = 2.7F;

    static float animatedPhase(final Emote emote, final float ticks) {
        AnimationDefinition definition = AnimationDefinitions.byId(emote.id());
        if (definition == null || definition.lengthTicks() <= 0) {
            return 0.0F;
        }
        float length = definition.lengthTicks();
        if (emote.type() == Emote.Type.ONE_SHOT) {
            return Math.min(ticks % (length + REPEAT_GAP_TICKS), length);
        }
        float loopStart = Math.max(0.0F, Math.min(definition.loopStartTick(), length - 1.0F));
        return ticks < length ? ticks : loopStart + (ticks - loopStart) % (length - loopStart);
    }

    static void draw(
        final GuiGraphicsExtractor g, final Emote emote, final float phase, final int cell,
        final int x0, final int y0, final int x1, final int y1
    ) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        EntityRenderer<? super LivingEntity, ?> renderer =
            Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player);
        EntityRenderState state = renderer.createRenderState(player, 1.0F);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        if (state instanceof HumanoidRenderState humanoid) {
            humanoid.bodyRot = emote.previewYaw();
            humanoid.yRot = 0.0F;
            humanoid.xRot = 0.0F;
            humanoid.pose = Pose.STANDING;
            humanoid.isCrouching = false;
            humanoid.isPassenger = false;
            humanoid.isFallFlying = false;
            humanoid.isVisuallySwimming = false;
            humanoid.swimAmount = 0.0F;
            humanoid.walkAnimationSpeed = 0.0F;
            humanoid.deathTime = 0.0F;
            humanoid.scale = 1.0F;
            humanoid.boundingBoxWidth = 0.6F;
            humanoid.boundingBoxHeight = 1.8F;
        }
        ((FabricRenderState) state).setData(AnimationClientState.PREVIEW,
            new AnimationClientState.Preview(emote.id(), phase, cell));
        float size = (y1 - y0) / HEIGHT_IN_BLOCKS;
        g.entity(state, size, new Vector3f(0.0F, state.boundingBoxHeight / 2.0F + 0.0625F, 0.0F),
            new Quaternionf().rotateZ((float) Math.PI), null, x0, y0, x1, y1);
    }
}
