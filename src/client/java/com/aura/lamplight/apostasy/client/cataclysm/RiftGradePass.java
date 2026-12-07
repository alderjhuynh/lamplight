package com.aura.lamplight.apostasy.client.cataclysm;

import com.aura.lamplight.apostasy.cataclysm.CataclysmAttributes;
import com.aura.lamplight.apostasy.cataclysm.CataclysmSnapshot;
import com.aura.lamplight.apostasy.client.god.GodSequence;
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
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RiftGradePass {
	public static final Identifier CHAIN_ID = Identifier.fromNamespaceAndPath("lamplight", "rift_grade");

	private static final Logger LOGGER = LoggerFactory.getLogger("lamplight/rift_grade");
	private static final String UNIFORM_BLOCK = "RiftConfig";
	private static final int RETIRE_AFTER_FRAMES = 8;
	private static final int CONFIG_SIZE = new Std140SizeCalculator()
		.putMat4f().putVec4().putVec4().putVec4().putVec4().putVec4().get();

	private record Retired(GpuBuffer buffer, long frame) {
	}

	private static final Deque<Retired> RETIRED = new ArrayDeque<>();
	private static long frameCounter;
	private static boolean warned;

	private RiftGradePass() {
	}

	public static void render(Minecraft client) {
		frameCounter++;
		drain();
		ClientLevel level = ClientCataclysm.level();
		if (level == null || client.gameRenderer == null || GodSequence.suppressesWorldGrade()) {
			return;
		}
		CataclysmSnapshot snapshot = ClientCataclysm.snapshot(level);
		double time = ClientCataclysm.time(level, ClientCataclysm.partialTick());
		float flash = ClientCataclysm.flash(snapshot, time);
		float open = snapshot.riftOpenness(time);
		float growth = snapshot.riftGrowth(time);
		float grade = open * (0.12F + 0.48F * growth);
		float haze = open * (0.10F + 0.35F * growth);
		float core = open * 0.5F;
		if (grade < 0.002F && flash < 0.002F && haze < 0.002F) {
			return;
		}
		try {
			PostChain chain = client.getShaderManager().getPostChain(CHAIN_ID, LevelTargetBundle.MAIN_TARGETS);
			if (chain == null) {
				warnOnce("post chain missing or failed to compile; the rift will not tint the world");
				return;
			}
			float[] dir = ClientCataclysm.riftDirection(snapshot);
			float halfAngle = (float) Math.toRadians(snapshot.riftHalfAngleDeg(time));
			if (!pushUniforms(chain, client.gameRenderer.mainCamera(), grade, haze, core, dir, halfAngle, flash)) {
				return;
			}
			GameRendererAccessor access = (GameRendererAccessor) client.gameRenderer;
			chain.process(access.picturesque$getMainRenderTarget(), access.picturesque$getResourcePool());
			warned = false;
		} catch (RuntimeException e) {
			warnOnce("post pass failed, skipping until it works again: " + e.getMessage());
		}
	}

	private static boolean pushUniforms(PostChain chain, Camera camera, float grade, float haze, float core, float[] dir, float halfAngle, float flash) {
		Matrix4f invViewProj = camera.getViewRotationProjectionMatrix(new Matrix4f()).invert();
		boolean zeroToOne = RenderSystem.getDevice().getDeviceInfo().isZZeroToOne();
		int sig = CataclysmAttributes.SIGNATURE;

		List<PostPass> passes = ((PostChainAccessor) chain).picturesque$getPasses();
		boolean pushed = false;
		for (PostPass pass : passes) {
			Map<String, GpuBuffer> uniforms = ((PostPassAccessor) pass).picturesque$getCustomUniforms();
			GpuBuffer old = uniforms.get(UNIFORM_BLOCK);
			if (old == null || old.isClosed()) {
				continue;
			}
			if (old.size() != CONFIG_SIZE) {
				warnOnce("RiftConfig size mismatch (json=" + old.size() + ", java=" + CONFIG_SIZE
					+ "). Keep rift_grade.json, rift_grade.fsh and RiftGradePass in sync.");
				return false;
			}
			GpuBuffer next;
			try (MemoryStack stack = MemoryStack.stackPush()) {
				Std140Builder b = Std140Builder.onStack(stack, CONFIG_SIZE);
				b.putMat4f(invViewProj);
				b.putVec4(0.0F, 0.0F, 0.0F, zeroToOne ? 1.0F : 0.0F);
				b.putVec4(ARGB.red(sig) / 255.0F, ARGB.green(sig) / 255.0F, ARGB.blue(sig) / 255.0F, grade);
				b.putVec4(haze, 6.0F, core, 0.0F);
				b.putVec4(dir[0], dir[1], dir[2], halfAngle);
				b.putVec4(flash, 0.0F, 0.0F, 0.0F);
				next = RenderSystem.getDevice().createBuffer(() -> "lamplight:rift_grade " + UNIFORM_BLOCK, GpuBuffer.USAGE_UNIFORM, b.get());
			}
			uniforms.put(UNIFORM_BLOCK, next);
			RETIRED.add(new Retired(old, frameCounter));
			pushed = true;
		}
		return pushed;
	}

	private static void drain() {
		while (!RETIRED.isEmpty() && RETIRED.peek().frame() < frameCounter - RETIRE_AFTER_FRAMES) {
			GpuBuffer buffer = RETIRED.poll().buffer();
			if (!buffer.isClosed()) {
				buffer.close();
			}
		}
	}

	private static void warnOnce(String message) {
		if (!warned) {
			warned = true;
			LOGGER.warn("[rift_grade] {}", message);
		}
	}
}
