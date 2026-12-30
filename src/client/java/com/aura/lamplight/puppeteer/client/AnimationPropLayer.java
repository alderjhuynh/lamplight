package com.aura.lamplight.puppeteer.client;

import com.aura.lamplight.puppeteer.Puppeteer;
import com.aura.lamplight.puppeteer.animation.AnimationChannel;
import com.aura.lamplight.puppeteer.animation.AnimationDefinition;
import com.aura.lamplight.puppeteer.animation.AnimationDefinitions;
import com.aura.lamplight.puppeteer.animation.BodyPart;
import com.aura.lamplight.puppeteer.animation.ParticleEvent;
import com.aura.lamplight.puppeteer.animation.PropCube;
import com.aura.lamplight.puppeteer.animation.PropDefinition;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import org.joml.Vector3f;

final class AnimationPropLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    private static final RandomSource RANDOM = RandomSource.create();
    private static final Map<Identifier, List<PropNode>> PROP_CACHE = new HashMap<>();
    private static final Map<String, Float> LAST_PARTICLE_TICK = new HashMap<>();
    private static boolean polygonWarned;

    AnimationPropLayer(final RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    static void clearParticleMemory() {
        LAST_PARTICLE_TICK.clear();
    }

    private static final class PropNode {
        final PropDefinition def;
        final ModelPart part;
        final AnimationChannel sampler;
        final List<PropNode> children = new ArrayList<>();

        PropNode(final PropDefinition def, final ModelPart part) {
            this.def = def;
            this.part = part;
            this.sampler = new AnimationChannel(
                BodyPart.ROOT, def.keyframes(), def.scaleKeyframes());
        }
    }

    @Override
    public void submit(
        final PoseStack poseStack,
        final SubmitNodeCollector collector,
        final int light,
        final AvatarRenderState state,
        final float yRot,
        final float xRot
    ) {
        if (state.isInvisible) {
            return;
        }
        AnimationClientState.Preview preview =
            ((FabricRenderState) state).getData(AnimationClientState.PREVIEW);
        if (preview != null) {
            var definition = AnimationDefinitions.byId(preview.animationId());
            if (definition != null) {
                float tick = computeTick(definition, preview.phase());
                renderProps(definition, tick, poseStack, collector, light, state);
            }
            return;
        }
        AnimationClientState.Captured captured =
            ((FabricRenderState) state).getData(AnimationClientState.ANIMATION_RENDER_DATA);
        if (captured == null || captured.set() == null) {
            return;
        }
        for (AnimationClientState.Layer layer : captured.set().layers()) {
            var definition =
                AnimationDefinitions.byId(layer.animationId());
            if (definition == null || (definition.props().isEmpty() && definition.particles().isEmpty())) {
                continue;
            }
            float phase = AnimationClientState.phaseOf(captured.set(), layer.animationId());
            float tick = computeTick(definition, phase);
            renderProps(definition, tick, poseStack, collector, light, state);
            fireParticles(definition, tick, layer.startGameTime(), state, poseStack);
        }
    }

    private static float computeTick(
        final AnimationDefinition definition, final float phase
    ) {
        float length = definition.lengthTicks();
        boolean cycling = definition.loop() && !definition.holdLastFrame();
        float loopStart = AnimationClientState.loopStart(definition);
        boolean hasIntro = cycling && loopStart > 0.0F && loopStart < length;
        if (cycling) {
            if (hasIntro) {
                return phase < length ? phase : loopStart + (phase - loopStart) % (length - loopStart);
            }
            return length > 0.0F ? phase % length : 0.0F;
        }
        return Math.min(phase, length);
    }

    private List<PropNode> propTops(final AnimationDefinition definition) {
        List<PropNode> tops = PROP_CACHE.get(definition.id());
        if (tops != null) {
            return tops;
        }
        Map<String, PropDefinition> byName = new HashMap<>();
        for (var prop : definition.props()) {
            byName.put(prop.name(), prop);
        }
        tops = new ArrayList<>();
        Set<String> building = new HashSet<>();
        for (var prop : definition.props()) {
            if (prop.parent().isEmpty() || !byName.containsKey(prop.parent())) {
                tops.add(buildNode(prop, byName, building));
            }
        }
        PROP_CACHE.put(definition.id(), tops);
        return tops;
    }

    private PropNode buildNode(
        final PropDefinition def,
        final Map<String, PropDefinition> byName,
        final Set<String> building
    ) {
        List<ModelPart.Cube> cubes = new ArrayList<>();
        float texW = Math.max(1.0F, def.textureSize().x());
        float texH = Math.max(1.0F, def.textureSize().y());
        for (var cubeDef : def.cubes()) {
            Set<Direction> dirs = EnumSet.noneOf(Direction.class);
            for (var face : cubeDef.faces()) {
                dirs.add(face.direction());
            }
            if (dirs.isEmpty()) {
                dirs = EnumSet.allOf(Direction.class);
            }
            ModelPart.Cube cube = new ModelPart.Cube(
                0, 0,
                cubeDef.min().x(), cubeDef.min().y(), cubeDef.min().z(),
                cubeDef.size().x(), cubeDef.size().y(), cubeDef.size().z(),
                cubeDef.inflate(), cubeDef.inflate(), cubeDef.inflate(),
                cubeDef.mirror(), texW, texH, dirs);
            replacePolygons(cube, cubeDef, texW, texH);
            cubes.add(cube);
        }
        Map<String, ModelPart> children = new HashMap<>();
        PropNode node = new PropNode(def, new ModelPart(cubes, children));
        node.part.setInitialPose(PartPose.offset(def.pivot().x(), def.pivot().y(), def.pivot().z()));
        if (building.add(def.name())) {
            for (var childDef : byName.values()) {
                if (childDef.parent().equals(def.name())) {
                    PropNode child = buildNode(childDef, byName, building);
                    node.children.add(child);
                    children.put(childDef.name(), child.part);
                }
            }
            building.remove(def.name());
        }
        return node;
    }

    private static void replacePolygons(
        final ModelPart.Cube cube,
        final PropCube cubeDef,
        final float texW,
        final float texH
    ) {
        try {
            float inflate = cubeDef.inflate();
            float minX = cubeDef.min().x() - inflate;
            float minY = cubeDef.min().y() - inflate;
            float minZ = cubeDef.min().z() - inflate;
            float maxX = cubeDef.min().x() + cubeDef.size().x() + inflate;
            float maxY = cubeDef.min().y() + cubeDef.size().y() + inflate;
            float maxZ = cubeDef.min().z() + cubeDef.size().z() + inflate;
            if (cubeDef.mirror()) {
                float tmp = maxX;
                maxX = minX;
                minX = tmp;
            }
            ModelPart.Vertex t0 = new ModelPart.Vertex(minX, minY, minZ, 0.0F, 0.0F);
            ModelPart.Vertex t1 = new ModelPart.Vertex(maxX, minY, minZ, 0.0F, 0.0F);
            ModelPart.Vertex t2 = new ModelPart.Vertex(maxX, maxY, minZ, 0.0F, 0.0F);
            ModelPart.Vertex t3 = new ModelPart.Vertex(minX, maxY, minZ, 0.0F, 0.0F);
            ModelPart.Vertex l0 = new ModelPart.Vertex(minX, minY, maxZ, 0.0F, 0.0F);
            ModelPart.Vertex l1 = new ModelPart.Vertex(maxX, minY, maxZ, 0.0F, 0.0F);
            ModelPart.Vertex l2 = new ModelPart.Vertex(maxX, maxY, maxZ, 0.0F, 0.0F);
            ModelPart.Vertex l3 = new ModelPart.Vertex(minX, maxY, maxZ, 0.0F, 0.0F);
            List<ModelPart.Polygon> polygons = new ArrayList<>();
            for (var face : cubeDef.faces()) {
                ModelPart.Vertex[] verts = switch (face.direction()) {
                    case DOWN -> new ModelPart.Vertex[] {l1, l0, t0, t1};
                    case UP -> new ModelPart.Vertex[] {t2, t3, l3, l2};
                    case WEST -> new ModelPart.Vertex[] {t0, l0, l3, t3};
                    case NORTH -> new ModelPart.Vertex[] {t1, t0, t3, t2};
                    case EAST -> new ModelPart.Vertex[] {l1, t1, t2, l2};
                    case SOUTH -> new ModelPart.Vertex[] {l0, l1, l2, l3};
                };
                polygons.add(new ModelPart.Polygon(verts,
                    face.u(), face.v(), face.u() + face.w(), face.v() + face.h(),
                    texW, texH, cubeDef.mirror(), face.direction()));
            }
            Field field = ModelPart.Cube.class.getDeclaredField("polygons");
            field.setAccessible(true);
            field.set(cube, polygons.toArray(new ModelPart.Polygon[0]));
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (!polygonWarned) {
                polygonWarned = true;
                Puppeteer.LOGGER.warn(
                    "Could not install per-face UV polygons on prop cube; falling back to box UV", e);
            }
        }
    }

    private static void poseTree(final PropNode node, final float tick) {
        node.part.resetPose();
        var sampled = node.sampler.sample(tick);
        var rotation = sampled[0];
        var translation = sampled[1];
        var scale = sampled[2];
        node.part.x += translation.x();
        node.part.y += translation.y();
        node.part.z += translation.z();
        node.part.xRot = (float) Math.toRadians(rotation.x());
        node.part.yRot = (float) Math.toRadians(rotation.y());
        node.part.zRot = (float) Math.toRadians(rotation.z());
        node.part.xScale = scale.x();
        node.part.yScale = scale.y();
        node.part.zScale = scale.z();
        for (PropNode child : node.children) {
            poseTree(child, tick);
        }
    }

    private ModelPart anchorPart(
        final PlayerModel model, final BodyPart part
    ) {
        return switch (part) {
            case HEAD -> model.head;
            case BODY -> model.body;
            case LEFT_ARM -> model.leftArm;
            case RIGHT_ARM -> model.rightArm;
            case LEFT_LEG -> model.leftLeg;
            case RIGHT_LEG -> model.rightLeg;
            case WAIST, ROOT -> model.root();
        };
    }

    private void renderProps(
        final AnimationDefinition definition,
        final float tick,
        final PoseStack poseStack,
        final SubmitNodeCollector collector,
        final int light,
        final AvatarRenderState state
    ) {
        if (definition.props().isEmpty()) {
            return;
        }
        PlayerModel model = getParentModel();
        for (PropNode top : propTops(definition)) {
            poseTree(top, tick);
            poseStack.pushPose();
            model.root().translateAndRotate(poseStack);
            if (top.def.anchor() != BodyPart.ROOT) {
                anchorPart(model, top.def.anchor()).translateAndRotate(poseStack);
            }
            RenderType renderType = RenderTypes.entityCutout(top.def.texture());
            collector.submitModelPart(top.part, poseStack, renderType, light, OverlayTexture.NO_OVERLAY, null);
            if (top.def.emissiveTexture().isPresent()) {
                collector.submitModelPart(top.part, poseStack,
                    RenderTypes.entityTranslucentEmissive(top.def.emissiveTexture().orElseThrow()),
                    light, OverlayTexture.NO_OVERLAY, null);
            }
            poseStack.popPose();
        }
    }

    private void fireParticles(
        final AnimationDefinition definition,
        final float tick,
        final long startGameTime,
        final AvatarRenderState state,
        final PoseStack poseStack
    ) {
        if (definition.particles().isEmpty()) {
            return;
        }
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        String key = state.id + "|" + definition.id() + "|" + startGameTime;
        float last = LAST_PARTICLE_TICK.getOrDefault(key, -1.0F);
        float length = definition.lengthTicks();
        List<ParticleEvent> events = definition.particles();
        if (tick >= last) {
            for (var event : events) {
                if (event.tick() > last && event.tick() <= tick) {
                    spawn(event, level, poseStack, state);
                }
            }
        } else {
            float loopStart = AnimationClientState.loopStart(definition);
            for (var event : events) {
                if ((event.tick() > last && event.tick() <= length)
                    || (event.tick() >= loopStart && event.tick() <= tick)) {
                    spawn(event, level, poseStack, state);
                }
            }
        }
        if (LAST_PARTICLE_TICK.size() > 1024) {
            LAST_PARTICLE_TICK.clear();
        }
        LAST_PARTICLE_TICK.put(key, tick);
    }

    private void spawn(
        final ParticleEvent event,
        final ClientLevel level,
        final PoseStack poseStack,
        final AvatarRenderState state
    ) {
        ParticleType<?> type = BuiltInRegistries.PARTICLE_TYPE.getValue(event.particle());
        if (type == null) {
            return;
        }
        PlayerModel model = getParentModel();
        poseStack.pushPose();
        model.root().translateAndRotate(poseStack);
        if (event.part() != BodyPart.ROOT) {
            anchorPart(model, event.part()).translateAndRotate(poseStack);
        }
        poseStack.translate(event.offset().x() / 16.0F, event.offset().y() / 16.0F, event.offset().z() / 16.0F);
        Vector3f pos = poseStack.last().pose().transformPosition(new Vector3f());
        Vector3f dir = null;
        Vector3f rawDir = new Vector3f(event.direction().x(), event.direction().y(), event.direction().z());
        if (rawDir.lengthSquared() > 1.0E-6F) {
            dir = poseStack.last().transformNormal(rawDir, new Vector3f()).normalize();
        }
        poseStack.popPose();

        float speedPerTick = event.speed() / 20.0F;
        for (int i = 0; i < event.count(); i++) {
            double x = pos.x + (RANDOM.nextFloat() * 2.0F - 1.0F) * event.spread().x();
            double y = pos.y + (RANDOM.nextFloat() * 2.0F - 1.0F) * event.spread().y();
            double z = pos.z + (RANDOM.nextFloat() * 2.0F - 1.0F) * event.spread().z();
            double vx;
            double vy;
            double vz;
            if (dir != null) {
                float jitter = speedPerTick * 0.3F;
                vx = dir.x * speedPerTick + (RANDOM.nextFloat() * 2.0F - 1.0F) * jitter;
                vy = dir.y * speedPerTick + (RANDOM.nextFloat() * 2.0F - 1.0F) * jitter;
                vz = dir.z * speedPerTick + (RANDOM.nextFloat() * 2.0F - 1.0F) * jitter;
            } else {
                float dx = RANDOM.nextFloat() * 2.0F - 1.0F;
                float dy = RANDOM.nextFloat() * 2.0F - 1.0F;
                float dz = RANDOM.nextFloat() * 2.0F - 1.0F;
                float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (len < 1.0E-4F) {
                    continue;
                }
                float s = speedPerTick * (0.4F + RANDOM.nextFloat() * 0.6F) / len;
                vx = dx * s;
                vy = dy * s;
                vz = dz * s;
            }
            level.addParticle((ParticleOptions) type, x, y, z, vx, vy, vz);
        }
    }
}
