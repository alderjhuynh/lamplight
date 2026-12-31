package com.aura.lamplight.client.mixin.puppeteer;

import com.aura.lamplight.puppeteer.animation.AnimationChannel;
import com.aura.lamplight.puppeteer.animation.AnimationDefinition;
import com.aura.lamplight.puppeteer.animation.AnimationDefinitions;
import com.aura.lamplight.puppeteer.animation.BlendRotation;
import com.aura.lamplight.puppeteer.animation.BodyPart;
import com.aura.lamplight.puppeteer.animation.Vector3;
import com.aura.lamplight.puppeteer.client.AnimationClientState;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.effects.SpearAnimations;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HumanoidModelAnimationMixin<T extends HumanoidRenderState> {

    @Shadow
    public ModelPart head;
    @Shadow
    public ModelPart body;
    @Shadow
    public ModelPart rightArm;
    @Shadow
    public ModelPart leftArm;
    @Shadow
    public ModelPart rightLeg;
    @Shadow
    public ModelPart leftLeg;

    @Unique
    private static final Map<ModelPart, Vector3> BASE_SCALES = new HashMap<>();

    @Inject(method = "setupAnim", at = @At("TAIL"))
    private void puppeteer$applyAnimation(final T state, final CallbackInfo ci) {
        AnimationClientState.Preview preview = ((FabricRenderState) state).getData(AnimationClientState.PREVIEW);
        if (preview != null) {
            puppeteer$riding = false;
            body.resetPose();
            rightArm.resetPose();
            leftArm.resetPose();
            rightLeg.resetPose();
            leftLeg.resetPose();
            ((Model<?>) (Object) this).root().resetPose();
            puppeteer$applyLayer(new AnimationClientState.Layer(preview.animationId(), 0L), 1.0F, preview.phase());
            return;
        }
        AnimationClientState.Captured captured = ((FabricRenderState) state).getData(AnimationClientState.ANIMATION_RENDER_DATA);
        if (captured == null) {
            return;
        }
        AnimationClientState.ActiveSet activeSet = captured.set();
        float clock = captured.clock();
        if (activeSet == null) {
            puppeteer$restoreBaseScales();
            return;
        }
        if (activeSet.layers().isEmpty()) {
            puppeteer$restoreBaseScales();
        } else {
            for (ModelPart part : new ModelPart[] {body, head, rightArm, leftArm, rightLeg, leftLeg}) {
                BASE_SCALES.computeIfAbsent(part, key -> new Vector3(key.xScale, key.yScale, key.zScale));
            }
        }

        Map<Identifier, AnimationClientState.Seen> seen = AnimationClientState.trackSeen(activeSet, clock);
        List<AnimationClientState.Layer> layers = activeSet.layers();

        boolean willAnimate = !layers.isEmpty() || !seen.isEmpty();
        if (!willAnimate) {
            AnimationClientState.pruneSeen(activeSet, clock);
            return;
        }
        body.resetPose();
        rightArm.resetPose();
        leftArm.resetPose();
        puppeteer$riding = state.isPassenger;
        boolean sitting = layers.stream().anyMatch(layer -> puppeteer$posesRider(layer.animationId()));
        if (!puppeteer$riding || sitting) {
            rightLeg.resetPose();
            leftLeg.resetPose();
        }
        ((Model<?>) (Object) this).root().resetPose();

        for (boolean replacing : new boolean[] {false, true}) {
            if (replacing) {
                puppeteer$applyGhosts(layers, seen, clock, activeSet, state, true);
            }
            for (AnimationClientState.Layer layer : layers) {
                if (puppeteer$replaces(layer.animationId()) != replacing) {
                    continue;
                }
                AnimationClientState.Seen entry = seen.get(layer.animationId());
                float weight = puppeteer$cutsIn(layer.animationId()) ? 1.0F
                    : Math.min(1.0F, (clock - entry.firstSeen()) / puppeteer$fadeIn(layer.animationId()));
                if (weight > 0.0F) {
                    puppeteer$applyLayer(layer, weight, AnimationClientState.phaseOf(activeSet, layer.animationId()));
                    puppeteer$aimArms(layer.animationId(), state, weight);
                }
            }
            if (!replacing) {
                puppeteer$applyGhosts(layers, seen, clock, activeSet, state, false);
            }
        }

        for (AnimationClientState.Layer layer : layers) {
            AnimationDefinition definition = AnimationDefinitions.byId(layer.animationId());
            if (definition == null || definition.procedural().isEmpty()) {
                continue;
            }
            AnimationClientState.Seen entry = seen.get(layer.animationId());
            if (entry == null) {
                continue;
            }
            float weight = Math.min(1.0F, (clock - entry.firstSeen()) / AnimationClientState.FADE_TICKS);
            if (weight > 0.0F) {
                if (definition.procedural().get().equals("roll_heading")) {
                    puppeteer$applyRollHeading(state, weight, AnimationClientState.phaseOf(activeSet, layer.animationId()),
                        definition.lengthTicks());
                } else {
                    puppeteer$applyProcedural(definition.procedural().get(), state, weight);
                }
            }
        }

        AnimationClientState.pruneSeen(activeSet, clock);
    }

    @Unique
    private void puppeteer$applyGhosts(
        final List<AnimationClientState.Layer> layers,
        final Map<Identifier, AnimationClientState.Seen> seen,
        final float clock,
        final AnimationClientState.ActiveSet activeSet,
        final T state,
        final boolean replacing
    ) {
        for (Map.Entry<Identifier, AnimationClientState.Seen> ghost : seen.entrySet()) {
            boolean present = false;
            for (AnimationClientState.Layer layer : layers) {
                present |= layer.animationId().equals(ghost.getKey());
            }
            if (present || puppeteer$replaces(ghost.getKey()) != replacing
                || puppeteer$cutOff(ghost.getKey(), layers)) {
                continue;
            }
            float since = clock - ghost.getValue().lastPresent();
            float fadeOut = AnimationClientState.fadeOutTicks(ghost.getKey());
            if (since < 0.0F || since > fadeOut) {
                continue;
            }
            float weight = 1.0F - since / fadeOut;
            if (weight > 0.0F) {
                puppeteer$applyLayer(new AnimationClientState.Layer(ghost.getKey(), 0L), weight,
                    AnimationClientState.phaseOf(activeSet, ghost.getKey()));
                puppeteer$aimArms(ghost.getKey(), state, weight);
            }
        }
    }

    @Unique
    private static float puppeteer$fadeIn(final Identifier id) {
        AnimationDefinition definition = AnimationDefinitions.byId(id);
        float ticks = definition == null ? -1.0F : definition.timing().fadeInTicks();
        return ticks < 0.0F ? AnimationClientState.FADE_TICKS : Math.max(0.01F, ticks);
    }

    @Unique
    private static boolean puppeteer$cutsIn(final Identifier id) {
        return id.getPath().startsWith("cast_galefist_release");
    }

    @Unique
    private static boolean puppeteer$cutOff(final Identifier ghost, final List<AnimationClientState.Layer> layers) {
        return ghost.getPath().startsWith("cast_galefist_hold")
            && layers.stream().anyMatch(layer -> puppeteer$cutsIn(layer.animationId()));
    }

    @Unique
    private static boolean puppeteer$replaces(final Identifier id) {
        AnimationDefinition definition = AnimationDefinitions.byId(id);
        return definition != null && !definition.replaces().isEmpty();
    }

    @Unique
    private void puppeteer$aimArms(final Identifier id, final T state, final float weight) {
        AnimationDefinition definition = AnimationDefinitions.byId(id);
        if (definition == null || !definition.procedural().orElse("").equals("aim_arms")) {
            return;
        }
        float pitch = (float) Math.toRadians(state.xRot) * weight;
        for (BodyPart part : definition.replaces()) {
            ModelPart arm = part == BodyPart.RIGHT_ARM ? rightArm : part == BodyPart.LEFT_ARM ? leftArm : null;
            if (arm != null) {
                float forward = Math.max(0.0F, Math.min(1.0F, (float) (-arm.xRot / (Math.PI / 2.0D))));
                arm.xRot += pitch * forward;
            }
        }
    }

    @Unique
    private boolean puppeteer$riding;

    @Unique
    private static boolean puppeteer$posesRider(final Identifier id) {
        String path = id.getPath();
        return path.startsWith("sit") || path.equals("mount") || path.equals("dismount");
    }

    @Unique
    private static boolean puppeteer$isSeatPart(final BodyPart part) {
        return part == BodyPart.RIGHT_LEG || part == BodyPart.LEFT_LEG || part == BodyPart.ROOT;
    }

    @Unique
    private void puppeteer$restoreBaseScales() {
        for (Map.Entry<ModelPart, Vector3> entry : BASE_SCALES.entrySet()) {
            entry.getKey().xScale = entry.getValue().x();
            entry.getKey().yScale = entry.getValue().y();
            entry.getKey().zScale = entry.getValue().z();
        }
    }

    @Unique
    private void puppeteer$applyLayer(
        final AnimationClientState.Layer layer,
        final float weight,
        final float phase
    ) {
        AnimationDefinition definition = AnimationDefinitions.byId(layer.animationId());
        if (definition == null || weight <= 0.0F) {
            return;
        }

        float tick = phase;
        float length = definition.lengthTicks();
        boolean cycling = definition.loop() && !definition.holdLastFrame();
        float loopStart = AnimationClientState.loopStart(definition);
        boolean hasIntro = cycling && loopStart > 0.0F && loopStart < length;
        if (cycling) {
            if (hasIntro) {
                tick = phase < length ? phase : loopStart + (phase - loopStart) % (length - loopStart);
            } else if (length > 0.0F) {
                tick = phase % length;
            }
        } else {
            tick = Math.min(phase, length);
        }

        boolean seatLocked = puppeteer$riding && !puppeteer$posesRider(layer.animationId());

        for (BodyPart replaced : definition.replaces()) {
            if (seatLocked && puppeteer$isSeatPart(replaced)) {
                continue;
            }
            for (ModelPart part : puppeteer$partsFor(replaced)) {
                PartPose rest = part.getInitialPose();
                part.xRot = lerp(part.xRot, rest.xRot(), weight);
                part.yRot = lerp(part.yRot, rest.yRot(), weight);
                part.zRot = lerp(part.zRot, rest.zRot(), weight);
                part.x = lerp(part.x, rest.x(), weight);
                part.y = lerp(part.y, rest.y(), weight);
                part.z = lerp(part.z, rest.z(), weight);
            }
        }

        for (AnimationChannel channel : definition.channels()) {
            if (seatLocked && puppeteer$isSeatPart(channel.part())) {
                continue;
            }
            Vector3[] sampled = channel.sample(tick, cycling && !hasIntro ? definition.lengthTicks() : 0.0F);
            for (ModelPart part : puppeteer$partsFor(channel.part())) {
                if (part == null) {
                    continue;
                }
                Vector3 rotation = sampled[0];
                Vector3 translation = sampled[1];
                if (channel.part() == BodyPart.ROOT && weight < 1.0F) {
                    rotation = BlendRotation.shortest(rotation);
                }

                if (!channel.scaleKeyframes().isEmpty()) {
                    part.xScale *= lerp(1.0F, sampled[2].x(), weight);
                    part.yScale *= lerp(1.0F, sampled[2].y(), weight);
                    part.zScale *= lerp(1.0F, sampled[2].z(), weight);
                }

                part.xRot += (float) Math.toRadians(rotation.x() * weight);
                part.yRot += (float) Math.toRadians(rotation.y() * weight);
                part.zRot += (float) Math.toRadians(rotation.z() * weight);
                part.x += translation.x() * weight;
                part.y += translation.y() * weight;
                part.z += translation.z() * weight;
            }
        }
    }

    @Unique
    private void puppeteer$applyProcedural(final String name, final T state, final float weight) {
        if ("vanilla_spear_use".equals(name)) {
            puppeteer$applyVanillaSpearUse(state, weight);
        }
        if ("windbow_aim".equals(name)) {
            puppeteer$applyWindbowAim(state);
        }
    }

    @Unique
    private void puppeteer$applyRollHeading(final T state, final float weight, final float phase, final float length) {
        Float worldYaw = ((FabricRenderState) state).getData(AnimationClientState.ROLL_YAW);
        if (worldYaw == null) {
            return;
        }
        float relative = Mth.wrapDegrees(worldYaw - state.bodyRot);
        if (relative < -170.0F) {
            relative += 360.0F;
        }
        float turnIn = Mth.clamp(phase / 2.0F, 0.0F, 1.0F);
        float turnOut = Mth.clamp((length - phase) / 3.5F, 0.0F, 1.0F);
        float yaw = (float) Math.toRadians(relative * turnIn * turnOut);

        ModelPart root = ((Model<?>) (Object) this).root();
        float x = root.x;
        float z = root.z;
        root.x = x * Mth.cos(yaw) + z * Mth.sin(yaw);
        root.z = -x * Mth.sin(yaw) + z * Mth.cos(yaw);
        root.yRot += yaw;
        if (state.isCrouching) {
            root.y -= 2.1F * weight;
        }
    }

    @Unique
    private void puppeteer$applyWindbowAim(final T state) {
        float pitch = (float) Math.toRadians(state.xRot);
        float yaw = (float) Math.toRadians(state.yRot);
        for (ModelPart arm : new ModelPart[] {rightArm, leftArm}) {
            float forward = Math.max(0.0F, Math.min(1.0F, (float) (-arm.xRot / (Math.PI / 2.0D))));
            arm.xRot += pitch * forward;
            arm.yRot += yaw * forward;
        }
    }

    @Unique
    private void puppeteer$applyVanillaSpearUse(final T state, final float weight) {
        if (state.rightArmPose == HumanoidModel.ArmPose.SPEAR) {
            puppeteer$applyVanillaSpearArm(rightArm, true, state, weight);
        }
        if (state.leftArmPose == HumanoidModel.ArmPose.SPEAR) {
            puppeteer$applyVanillaSpearArm(leftArm, false, state, weight);
        }
    }

    @Unique
    private void puppeteer$applyVanillaSpearArm(
        final ModelPart arm, final boolean right, final T state, final float weight
    ) {
        float fromXRot = arm.xRot;
        float fromYRot = arm.yRot;
        float fromZRot = arm.zRot;
        float fromX = arm.x;
        float fromY = arm.y;
        float fromZ = arm.z;
        float fromXScale = arm.xScale;
        float fromYScale = arm.yScale;
        float fromZScale = arm.zScale;

        arm.xRot = 0.0F;
        arm.yRot = 0.0F;
        arm.zRot = 0.0F;
        arm.x = 0.0F;
        arm.y = 0.0F;
        arm.z = 0.0F;
        arm.xScale = 1.0F;
        arm.yScale = 1.0F;
        arm.zScale = 1.0F;

        SpearAnimations.thirdPersonHandUse(arm, head, right,
            state.getUseItemStackForArm(right ? HumanoidArm.RIGHT : HumanoidArm.LEFT), state);

        arm.xRot = lerp(fromXRot, arm.xRot, weight);
        arm.yRot = lerp(fromYRot, arm.yRot, weight);
        arm.zRot = lerp(fromZRot, arm.zRot, weight);
        arm.x = lerp(fromX, arm.x, weight);
        arm.y = lerp(fromY, arm.y, weight);
        arm.z = lerp(fromZ, arm.z, weight);
        arm.xScale = lerp(fromXScale, arm.xScale, weight);
        arm.yScale = lerp(fromYScale, arm.yScale, weight);
        arm.zScale = lerp(fromZScale, arm.zScale, weight);
    }

    @Unique
    private static float lerp(final float a, final float b, final float t) {
        return a + (b - a) * t;
    }

    @Unique
    private ModelPart @Nullable [] puppeteer$partsFor(final BodyPart part) {
        return switch (part) {
            case HEAD -> new ModelPart[] {head};
            case BODY -> new ModelPart[] {body};
            case RIGHT_ARM -> new ModelPart[] {rightArm};
            case LEFT_ARM -> new ModelPart[] {leftArm};
            case RIGHT_LEG -> new ModelPart[] {rightLeg};
            case LEFT_LEG -> new ModelPart[] {leftLeg};
            case WAIST -> new ModelPart[] {body, head, rightArm, leftArm};
            case ROOT -> new ModelPart[] {((Model<?>) (Object) this).root()};
        };
    }
}
