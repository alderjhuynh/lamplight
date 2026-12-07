package com.aura.lamplight.client.mixin.apostasy;

import com.aura.lamplight.apostasy.cataclysm.CataclysmSnapshot;
import com.aura.lamplight.apostasy.client.cataclysm.ClientCataclysm;
import com.aura.lamplight.apostasy.client.cataclysm.RiftRenderer;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.level.MoonPhase;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public abstract class SkyRendererCataclysmMixin {
	@Shadow
	@Final
	private RenderTarget renderTarget;

	@Shadow
	@Final
	private GpuBuffer sunBuffer;

	@Shadow
	@Final
	private TextureAtlas celestialsAtlas;

	@Shadow
	@Final
	private RenderSystem.AutoStorageIndexBuffer quadIndices;

	@Inject(method = "renderSun", at = @At("HEAD"), cancellable = true)
	private void apostasy$sunBlast(float rainBrightness, PoseStack poseStack, CallbackInfo ci) {
		ClientLevel level = ClientCataclysm.level();
		if (level == null) {
			return;
		}
		CataclysmSnapshot snapshot = ClientCataclysm.snapshot(level);
		double time = ClientCataclysm.time(level, ClientCataclysm.partialTick());
		float progress = ClientCataclysm.blastProgress(snapshot, time);
		if (progress < 0.0F) {
			return;
		}
		ci.cancel();
		if (progress >= 1.0F) {
			return;
		}

		float grow = 1.0F - (1.0F - progress) * (1.0F - progress);
		float scale = 1.0F + 11.0F * grow;
		float orange = Math.min(progress / 0.4F, 1.0F);
		float violet = Math.max(0.0F, (progress - 0.4F) / 0.6F);
		float r = lerp(lerp(1.0F, 1.0F, orange), 0.82F, violet);
		float g = lerp(lerp(1.0F, 0.55F, orange), 0.72F, violet);
		float b = lerp(lerp(1.0F, 0.20F, orange), 0.92F, violet);
		float alpha = progress < 0.6F ? 1.0F : 1.0F - (progress - 0.6F) / 0.4F;

		Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
		modelViewStack.pushMatrix();
		modelViewStack.mul(poseStack.last().pose());
		modelViewStack.translate(0.0F, 100.0F, 0.0F);
		modelViewStack.scale(30.0F * scale, 1.0F, 30.0F * scale);
		GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(modelViewStack), new Vector4f(r, g, b, alpha));
		GpuTextureView color = this.renderTarget.getColorTextureView();
		GpuTextureView depth = this.renderTarget.getDepthTextureView();
		GpuBuffer indexBuffer = this.quadIndices.getBuffer(6);
		try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder()
			.createRenderPass(() -> "Sky sun blast", color, Optional.empty(), depth, OptionalDouble.empty())) {
			pass.setPipeline(RenderPipelines.CELESTIAL);
			RenderSystem.bindDefaultUniforms(pass);
			pass.setUniform("DynamicTransforms", transforms);
			pass.bindTexture("Sampler0", this.celestialsAtlas.getTextureView(), this.celestialsAtlas.getSampler());
			pass.setVertexBuffer(0, this.sunBuffer.slice());
			pass.setIndexBuffer(indexBuffer, this.quadIndices.type());
			pass.drawIndexed(6, 1, 0, 0, 0);
		}
		modelViewStack.popMatrix();
	}

	@Inject(method = "renderSunMoonAndStars", at = @At("TAIL"))
	private void apostasy$rift(PoseStack poseStack, float sunAngle, float moonAngle, float starAngle, MoonPhase moonPhase,
		float rainBrightness, float starBrightness, CallbackInfo ci) {
		RiftRenderer.render(this.renderTarget);
	}

	private static float lerp(float a, float b, float t) {
		return a + (b - a) * t;
	}
}
