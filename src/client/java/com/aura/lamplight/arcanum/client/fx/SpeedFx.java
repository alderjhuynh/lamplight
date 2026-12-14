package com.aura.lamplight.arcanum.client.fx;

import com.aura.lamplight.client.mixin.picturesque.raytrace.GameRendererAccessor;
import com.aura.lamplight.client.mixin.picturesque.raytrace.PostChainAccessor;
import com.aura.lamplight.client.mixin.picturesque.raytrace.PostPassAccessor;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SpeedFx {
    public static final Identifier CHAIN_ID = Identifier.fromNamespaceAndPath("lamplight", "speed_streaks");
    private static final float RISE_SECONDS = 0.12F;
    private static final float FALL_SECONDS = 0.50F;
    private static final float VELOCITY_SECONDS = 0.10F;

    private static final float BURST_ACCEL = 0.08F;
    private static final float BURST_GAIN = 2.5F;
    private static final float BURST_DECAY_PER_TICK = 0.86F;

    private static final double TRAVEL_WRAP = 8192.0D;
    private static final float TICKS_PER_SECOND = 20.0F;

    private static final String UNIFORM_BLOCK = "SpeedConfig";
    private static final int RETIRE_AFTER_FRAMES = 8;
    private static final int CONFIG_SIZE = new Std140SizeCalculator().putVec4().putVec4().putVec4().get();

    private static final Logger LOGGER = LoggerFactory.getLogger("lamplight/speed_fx");

    private record Retired(GpuBuffer buffer, long frame) {
    }

    private static final Deque<Retired> RETIRED = new ArrayDeque<>();
    private static long frameCounter;
    private static boolean warned;

    private static float targetStrength;
    private static float burstPulse;
    private static float previousSpeed;
    private static Vec3 tickVelocity = Vec3.ZERO;

    private static float hold = readEnvHold();

    private static float strength;
    private static float burst;
    private static double travel;
    private static long lastNanos;
    private static final Vector3f smoothVelocity = new Vector3f();
    private static final Vector3f frameAxis = new Vector3f(1.0F, 0.0F, 0.0F);
    private static final Vector3f lastHeading = new Vector3f();
    private static boolean hasFrame;

    private SpeedFx() {
    }

    public static void init() {
        SpeedFxConfig.get();
        SpeedFxCommand.register();
    }

    private static float readEnvHold() {
        String value = System.getenv("LAMPLIGHT_SPEED_FX");
        if (value == null || value.isBlank()) {
            return 0.0F;
        }
        try {
            return Mth.clamp(Float.parseFloat(value.trim()), 0.0F, 1.5F);
        } catch (NumberFormatException ignored) {
            return 0.0F;
        }
    }

    static void setHold(final float value) {
        hold = Mth.clamp(value, 0.0F, 1.5F);
    }

    static float hold() {
        return hold;
    }

    public static void tick(final Minecraft client) {
        burstPulse *= BURST_DECAY_PER_TICK;

        LocalPlayer player = client.player;
        SpeedFxConfig config = SpeedFxConfig.get();
        if (!config.enabled || player == null || client.level == null || player.isSpectator() || player.isSleeping()) {
            targetStrength = 0.0F;
            burstPulse = 0.0F;
            previousSpeed = 0.0F;
            return;
        }

        Entity mover = player.getRootVehicle();
        Vec3 velocity = mover.getDeltaMovement();
        tickVelocity = velocity;
        float speed = (float) velocity.length();

        float accel = speed - previousSpeed;
        previousSpeed = speed;
        if (accel > BURST_ACCEL) {
            burstPulse = Math.min(1.0F, burstPulse + (accel - BURST_ACCEL) * BURST_GAIN);
        }

        if (hold > 0.0F) {
            targetStrength = hold;
            return;
        }

        float span = Math.max(config.fullSpeed - config.startSpeed, 0.05F);
        float base = Mth.clamp((speed - config.startSpeed) / span, 0.0F, 1.0F);
        float lift = speed > config.startSpeed * 0.6F ? 0.35F * burstPulse : 0.0F;
        targetStrength = Math.min(1.5F, base + lift);

        SpeedFxWind.spawn(client, player, velocity, targetStrength, config);
    }

    public static void render(final Minecraft client) {
        frameCounter++;
        drain();

        long now = System.nanoTime();
        float dt = lastNanos == 0L ? 0.0F : (float) Math.min(0.1D, (now - lastNanos) / 1.0E9D);
        lastNanos = now;
        if (client.isPaused()) {
            dt = 0.0F;
        }

        LocalPlayer player = client.player;
        SpeedFxConfig config = SpeedFxConfig.get();
        boolean screenFx = player != null
            && client.level != null
            && client.gameRenderer != null
            && config.enabled
            && client.options.getCameraType().isFirstPerson()
            && !player.isSpectator()
            && !player.isScoping()
            && !player.isSleeping();

        if (!screenFx) {
            strength = 0.0F;
            burst = 0.0F;
            resetFlow();
            return;
        }

        if (dt > 0.0F) {
            float tau = targetStrength > strength ? RISE_SECONDS : FALL_SECONDS;
            strength += (targetStrength - strength) * (1.0F - (float) Math.exp(-dt / tau));
            burst += (burstPulse - burst) * (1.0F - (float) Math.exp(-dt / 0.08F));
        }
        if (strength < 0.004F) {
            strength = 0.0F;
            burst = 0.0F;
            resetFlow();
            return;
        }

        float effective = Mth.clamp(strength * config.clampedIntensity(), 0.0F, 1.5F);

        Vec3 velocity = tickVelocity;
        if (dt > 0.0F) {
            float k = 1.0F - (float) Math.exp(-dt / VELOCITY_SECONDS);
            smoothVelocity.x += ((float) velocity.x - smoothVelocity.x) * k;
            smoothVelocity.y += ((float) velocity.y - smoothVelocity.y) * k;
            smoothVelocity.z += ((float) velocity.z - smoothVelocity.z) * k;
            float flowSpeed = smoothVelocity.length();
            if (hold > 0.0F && flowSpeed < 0.05F) {
                flowSpeed = 0.2F + 0.9F * hold;
            }
            travel += flowSpeed * dt * TICKS_PER_SECOND;
            if (travel > TRAVEL_WRAP) {
                travel %= TRAVEL_WRAP;
            }
        }

        try {
            PostChain chain = client.getShaderManager().getPostChain(CHAIN_ID, LevelTargetBundle.MAIN_TARGETS);
            if (chain == null) {
                warnOnce("post chain missing or failed to compile; speed streaks are disabled");
                return;
            }
            if (!pushUniforms(chain, client, config, effective)) {
                return;
            }
            GameRendererAccessor access = (GameRendererAccessor) client.gameRenderer;
            chain.process(access.picturesque$getMainRenderTarget(), access.picturesque$getResourcePool());
            warned = false;
        } catch (RuntimeException e) {
            warnOnce("speed streak post pass failed, skipping until it works again: " + e.getMessage());
        }
    }

    private static boolean pushUniforms(
        final PostChain chain,
        final Minecraft client,
        final SpeedFxConfig config,
        final float effective
    ) {
        Camera camera = client.gameRenderer.mainCamera();

        Quaternionf toCamera = new Quaternionf(camera.rotation()).conjugate();
        Vector3f headingCamera;
        Vector3f frameCamera;
        if (smoothVelocity.lengthSquared() > 1.0E-6F) {
            Vector3f heading = new Vector3f(smoothVelocity).normalize();
            advanceFrame(heading);
            headingCamera = toCamera.transform(new Vector3f(heading));
            frameCamera = toCamera.transform(new Vector3f(frameAxis));
        } else {
            hasFrame = false;
            headingCamera = new Vector3f(0.0F, 0.0F, -1.0F);
            frameCamera = new Vector3f(1.0F, 0.0F, 0.0F);
        }

        float focal = (float) (0.5D / Math.tan(Math.toRadians(camera.getFov()) * 0.5D));

        List<PostPass> passes = ((PostChainAccessor) chain).picturesque$getPasses();
        boolean pushed = false;
        for (PostPass pass : passes) {
            Map<String, GpuBuffer> uniforms = ((PostPassAccessor) pass).picturesque$getCustomUniforms();
            GpuBuffer old = uniforms.get(UNIFORM_BLOCK);
            if (old == null || old.isClosed()) {
                continue;
            }
            if (old.size() != CONFIG_SIZE) {
                warnOnce("SpeedConfig size mismatch (json=" + old.size() + ", java=" + CONFIG_SIZE
                    + "). Keep speed_streaks.json, speed_streaks.fsh and SpeedFx in sync.");
                return false;
            }
            GpuBuffer next;
            try (MemoryStack stack = MemoryStack.stackPush()) {
                Std140Builder builder = Std140Builder.onStack(stack, CONFIG_SIZE);
                builder.putVec4(headingCamera.x, headingCamera.y, headingCamera.z, effective);
                builder.putVec4(frameCamera.x, frameCamera.y, frameCamera.z, (float) travel);
                builder.putVec4(focal, config.streaks, config.blur, burst);
                next = RenderSystem.getDevice().createBuffer(
                    () -> "lamplight:speed_streaks " + UNIFORM_BLOCK,
                    GpuBuffer.USAGE_UNIFORM,
                    builder.get()
                );
            }
            uniforms.put(UNIFORM_BLOCK, next);
            RETIRED.add(new Retired(old, frameCounter));
            pushed = true;
        }
        return pushed;
    }

    private static void advanceFrame(final Vector3f heading) {
        if (hasFrame) {
            new Quaternionf().rotationTo(lastHeading, heading).transform(frameAxis);
        } else {
            frameAxis.set(0.0F, 1.0F, 0.0F);
            if (Math.abs(heading.y) > 0.95F) {
                frameAxis.set(1.0F, 0.0F, 0.0F);
            }
            hasFrame = true;
        }
        lastHeading.set(heading);

        frameAxis.fma(-frameAxis.dot(heading), heading);
        if (frameAxis.lengthSquared() < 1.0E-6F) {
            frameAxis.set(Math.abs(heading.x) > 0.9F ? 0.0F : 1.0F, Math.abs(heading.x) > 0.9F ? 1.0F : 0.0F, 0.0F);
            frameAxis.fma(-frameAxis.dot(heading), heading);
        }
        frameAxis.normalize();
    }

    private static void drain() {
        while (!RETIRED.isEmpty() && RETIRED.peek().frame() < frameCounter - RETIRE_AFTER_FRAMES) {
            GpuBuffer buffer = RETIRED.poll().buffer();
            if (!buffer.isClosed()) {
                buffer.close();
            }
        }
    }

    private static void resetFlow() {
        travel = 0.0D;
        hasFrame = false;
        smoothVelocity.set(0.0F, 0.0F, 0.0F);
    }

    private static void warnOnce(final String message) {
        if (!warned) {
            warned = true;
            LOGGER.warn("[speed_fx] {}", message);
        }
    }
}
