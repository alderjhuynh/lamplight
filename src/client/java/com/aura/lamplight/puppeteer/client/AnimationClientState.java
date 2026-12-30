package com.aura.lamplight.puppeteer.client;

import com.aura.lamplight.puppeteer.Puppeteer;
import com.aura.lamplight.puppeteer.animation.AnimationDefinition;
import com.aura.lamplight.puppeteer.animation.AnimationDefinitions;
import com.aura.lamplight.puppeteer.emote.Emotes;
import com.aura.lamplight.puppeteer.network.AnimationLoopPayload;
import com.aura.lamplight.puppeteer.network.AnimationStatePayload;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public final class AnimationClientState {
    private AnimationClientState() {}

    public static final float FADE_TICKS = 3.0F;

    public record Layer(Identifier animationId, long startGameTime) {}

    public record Seen(float firstSeen, float lastPresent, float layerAnchor, long startGameTime) {}

    public record PhaseState(float phaseTicks, float lastClock) {}

    public record ActiveSet(int entityId, List<Layer> layers, float playbackRate, float measuredSpeed) {}

    public record Captured(@Nullable ActiveSet set, float clock) {}

    public static final RenderStateDataKey<Captured> ANIMATION_RENDER_DATA = RenderStateDataKey.create(
        () -> Puppeteer.id("active_animation").toString()
    );

    public static final RenderStateDataKey<Float> ROLL_YAW = RenderStateDataKey.create(
        () -> Puppeteer.id("roll_yaw").toString()
    );

    public record Preview(Identifier animationId, float phase, int cell) {}

    public static final RenderStateDataKey<Preview> PREVIEW = RenderStateDataKey.create(
        () -> Puppeteer.id("preview_animation").toString()
    );

    private static final Map<Integer, ActiveSet> BY_ENTITY_ID = new ConcurrentHashMap<>();
    private static final Map<Identifier, Integer> LOOP_OVERRIDES = new ConcurrentHashMap<>();
    private static final Map<Integer, Map<Identifier, Seen>> LAYER_SEEN = new HashMap<>();
    private static final Map<Integer, Map<Identifier, PhaseState>> LAYER_PHASE = new HashMap<>();

    public static int loopStart(final AnimationDefinition definition) {
        Integer override = LOOP_OVERRIDES.get(definition.id());
        return override != null ? override : definition.loopStartTick();
    }

    public static float fadeOutTicks(final Identifier id) {
        AnimationDefinition definition = AnimationDefinitions.byId(id);
        float ticks = definition == null ? -1.0F : definition.timing().fadeOutTicks();
        return ticks < 0.0F ? FADE_TICKS : Math.max(0.01F, ticks);
    }

    public static void initialize() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            BY_ENTITY_ID.clear();
            LAYER_SEEN.clear();
            LAYER_PHASE.clear();
        }));
        ClientPlayNetworking.registerGlobalReceiver(AnimationLoopPayload.TYPE, (payload, context) ->
            context.client().execute(() -> {
                if (payload.startTick() < 0) {
                    LOOP_OVERRIDES.remove(payload.animationId());
                } else {
                    LOOP_OVERRIDES.put(payload.animationId(), payload.startTick());
                }
            }));
        ClientPlayNetworking.registerGlobalReceiver(AnimationStatePayload.TYPE, (payload, context) -> {
            context.client().execute(() -> {
                List<Layer> layers = payload.entries().stream()
                    .map(entry -> new Layer(entry.animationId(), entry.startGameTime()))
                    .toList();
                ActiveSet set = new ActiveSet(payload.entityId(), layers, payload.playbackRate(), payload.measuredSpeed());
                BY_ENTITY_ID.put(payload.entityId(), set);
            });
        });
    }

    public static @Nullable ActiveSet get(final int entityId) {
        return BY_ENTITY_ID.get(entityId);
    }

    public static Map<Identifier, Seen> trackSeen(final ActiveSet activeSet, final float clock) {
        Map<Identifier, Seen> seen = LAYER_SEEN.computeIfAbsent(activeSet.entityId(), id -> new HashMap<>());
        Map<Identifier, PhaseState> phase = LAYER_PHASE.computeIfAbsent(activeSet.entityId(), id -> new HashMap<>());
        for (Layer layer : activeSet.layers()) {
            Seen entry = seen.get(layer.animationId());
            boolean fresh = false;
            boolean keepPhase = false;
            boolean resetPhase = false;
            if (entry == null) {
                seen.put(layer.animationId(), new Seen(clock, clock, clock, layer.startGameTime()));
                fresh = true;
            } else if (clock - entry.lastPresent() > FADE_TICKS) {
                AnimationDefinition definition = AnimationDefinitions.byId(layer.animationId());
                boolean cycling = definition != null && definition.loop() && !definition.holdLastFrame();
                seen.put(layer.animationId(), new Seen(clock, clock, cycling ? entry.layerAnchor() : clock, layer.startGameTime()));
                boolean replayIntro = cycling && definition.loopStartTick() > 0
                    && entry.startGameTime() != layer.startGameTime();
                keepPhase = cycling && !replayIntro;
                resetPhase = !keepPhase;
            } else {
                AnimationDefinition definition = AnimationDefinitions.byId(layer.animationId());
                resetPhase = entry.startGameTime() != layer.startGameTime()
                    && definition != null
                    && (Emotes.byId(layer.animationId()) != null
                        || definition.eventKind().isPresent() && !definition.loop());
                seen.put(layer.animationId(), new Seen(entry.firstSeen(), clock, entry.layerAnchor(), layer.startGameTime()));
            }

            AnimationDefinition definition = AnimationDefinitions.byId(layer.animationId());
            float effectiveRate = definition != null && definition.playbackRate().isPresent()
                ? activeSet.playbackRate() : 1.0F;
            PhaseState priorPhase = resetPhase ? null : phase.get(layer.animationId());
            float phaseTicks = 0.0F;
            if (keepPhase && priorPhase != null) {
                phaseTicks = priorPhase.phaseTicks();
            } else if (!fresh && priorPhase != null) {
                float moved = clock - priorPhase.lastClock();
                phaseTicks = moved > 0.0F && moved < 4.0F
                    ? priorPhase.phaseTicks() + moved * effectiveRate
                    : priorPhase.phaseTicks();
            }
            phase.put(layer.animationId(), new PhaseState(phaseTicks, clock));
        }
        return seen;
    }

    public static float phaseOf(final ActiveSet activeSet, final Identifier id) {
        Map<Identifier, PhaseState> phases = LAYER_PHASE.get(activeSet.entityId());
        if (phases == null) {
            return 0.0F;
        }
        PhaseState phase = phases.get(id);
        return phase == null ? 0.0F : phase.phaseTicks();
    }

    public static void setPhase(final ActiveSet activeSet, final Identifier id, final float phaseTicks, final float clock) {
        LAYER_PHASE.computeIfAbsent(activeSet.entityId(), key -> new HashMap<>())
            .put(id, new PhaseState(phaseTicks, clock));
    }

    public static void pruneSeen(final @Nullable ActiveSet activeSet, final float clock) {
        Map<Identifier, Seen> seen = activeSet == null ? null : LAYER_SEEN.get(activeSet.entityId());
        if (seen == null) {
            return;
        }
        var iterator = seen.keySet().iterator();
        while (iterator.hasNext()) {
            Identifier id = iterator.next();
            if (clock - seen.get(id).lastPresent() > Math.max(FADE_TICKS * 2.0F, fadeOutTicks(id))) {
                iterator.remove();
                Map<Identifier, PhaseState> phases = LAYER_PHASE.get(activeSet.entityId());
                if (phases != null) {
                    phases.remove(id);
                }
            }
        }
    }
}
