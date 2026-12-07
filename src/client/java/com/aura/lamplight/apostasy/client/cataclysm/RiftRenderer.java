package com.aura.lamplight.apostasy.client.cataclysm;

import com.aura.lamplight.apostasy.Apostasy;
import com.aura.lamplight.apostasy.cataclysm.CataclysmAttributes;
import com.aura.lamplight.apostasy.cataclysm.CataclysmSnapshot;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class RiftRenderer {
	private static final float SKY_DISTANCE = 100.0F;
	private static final int RING_SEGMENTS = 64;
	private static final float DISK_INNER = 1.3F;
	private static final float DISK_OUTER = 4.6F;
	private static final float GLOW_OUTER = 7.5F;
	private static final float DISK_TILT = (float) Math.toRadians(78.0);
	private static final float DISK_ROLL = 0.35F;
	private static final int WHITE = 0xFFFFFFFF;

	public static final RenderPipeline SOLID_PIPELINE = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
		.withLocation(Apostasy.id("pipeline/rift_solid"))
		.withVertexShader("core/position_color")
		.withFragmentShader("core/position_color")
		.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
		.withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
		.withPrimitiveTopology(PrimitiveTopology.QUADS)
		.withCull(true)
		.build());

	public static final RenderPipeline DISK_PIPELINE = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
		.withLocation(Apostasy.id("pipeline/rift_disk"))
		.withVertexShader(Apostasy.id("core/rift_disk"))
		.withFragmentShader(Apostasy.id("core/rift_disk"))
		.withColorTargetState(new ColorTargetState(BlendFunction.ADDITIVE))
		.withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
		.withPrimitiveTopology(PrimitiveTopology.QUADS)
		.withCull(false)
		.build());

	private record Mesh(GpuBuffer buffer, int indexCount) {
	}

	private static Mesh cube;
	private static Mesh hull;
	private static Mesh diskFar;
	private static Mesh diskNear;
	private static Mesh glow;

	private RiftRenderer() {
	}

	public static void init() {
	}

	public static void render(RenderTarget target) {
		ClientLevel level = ClientCataclysm.level();
		if (level == null) {
			return;
		}
		CataclysmSnapshot snapshot = ClientCataclysm.snapshot(level);
		if (!snapshot.riftOpen()) {
			return;
		}
		float partial = ClientCataclysm.partialTick();
		double time = ClientCataclysm.time(level, partial);
		float halfAngleDeg = snapshot.riftHalfAngleDeg(time);
		if (halfAngleDeg < 0.01F) {
			return;
		}
		ensureMeshes();

		float size = SKY_DISTANCE * (float) Math.tan(Math.toRadians(halfAngleDeg));
		float[] dir = ClientCataclysm.riftDirection(snapshot);
		Matrix4f base = baseMatrix(dir, size);
		float intensity = snapshot.riftOpenness(time);
		float phase = (float) ((time * 0.01) % 1000.0);

		float tumbleA = (float) (time * 0.004);
		float tumbleB = (float) (time * 0.0027);
		float hullScale = 1.0F + Math.max(0.075F, 0.12F / halfAngleDeg);
		Matrix4f cubeMatrix = new Matrix4f(base).rotateY(tumbleA).rotateX(tumbleB);
		Matrix4f hullMatrix = new Matrix4f(cubeMatrix).scale(hullScale);

		Vector4f white = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
		Vector4f black = new Vector4f(0.0F, 0.0F, 0.0F, 1.0F);

		draw(target, DISK_PIPELINE, glow, base, new Vector4f(phase, intensity, 1.0F, 0.0F));
		draw(target, DISK_PIPELINE, diskFar, base, new Vector4f(phase, intensity, 0.0F, 0.0F));
		draw(target, SOLID_PIPELINE, hull, hullMatrix, white);
		draw(target, SOLID_PIPELINE, cube, cubeMatrix, black);
		draw(target, DISK_PIPELINE, diskNear, base, new Vector4f(phase, intensity, 0.0F, 0.0F));
	}

	private static Matrix4f baseMatrix(float[] dir, float size) {
		Vector3f d = new Vector3f(dir[0], dir[1], dir[2]).normalize();
		Vector3f right = new Vector3f(0.0F, 1.0F, 0.0F).cross(d);
		if (right.lengthSquared() < 1.0E-6F) {
			right.set(1.0F, 0.0F, 0.0F);
		}
		right.normalize();
		Vector3f up = new Vector3f(d).cross(right).normalize();
		Matrix4f view = new Matrix4f(RenderSystem.getModelViewMatrixCopy());
		return view
			.translate(d.x * SKY_DISTANCE, d.y * SKY_DISTANCE, d.z * SKY_DISTANCE)
			.mul(new Matrix4f(
				right.x, right.y, right.z, 0.0F,
				up.x, up.y, up.z, 0.0F,
				d.x, d.y, d.z, 0.0F,
				0.0F, 0.0F, 0.0F, 1.0F))
			.scale(size);
	}

	private static void draw(RenderTarget target, RenderPipeline pipeline, Mesh mesh, Matrix4f modelView, Vector4f modulator) {
		GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().writeTransform(modelView, modulator);
		RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
		GpuBuffer indexBuffer = indices.getBuffer(mesh.indexCount());
		try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
			() -> "Rift", target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty())) {
			pass.setPipeline(pipeline);
			RenderSystem.bindDefaultUniforms(pass);
			pass.setUniform("DynamicTransforms", transforms);
			pass.setVertexBuffer(0, mesh.buffer().slice());
			pass.setIndexBuffer(indexBuffer, indices.type());
			pass.drawIndexed(mesh.indexCount(), 1, 0, 0, 0);
		}
	}

	private static synchronized void ensureMeshes() {
		if (cube != null && !cube.buffer().isClosed()) {
			return;
		}
		cube = buildCube(false);
		hull = buildCube(true);
		diskFar = buildRing(0.0F, (float) Math.PI, DISK_INNER, DISK_OUTER, true);
		diskNear = buildRing((float) Math.PI, (float) (Math.PI * 2.0), DISK_INNER, DISK_OUTER, true);
		glow = buildRing(0.0F, (float) (Math.PI * 2.0), 0.0F, GLOW_OUTER, false);
	}

	private static Mesh buildCube(boolean inverted) {
		VertexFormat format = DefaultVertexFormat.POSITION_COLOR;
		try (ByteBufferBuilder bytes = ByteBufferBuilder.exactlySized(24 * format.getVertexSize())) {
			BufferBuilder builder = new BufferBuilder(bytes, PrimitiveTopology.QUADS, format);
			float[][] normals = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
			for (float[] n : normals) {
				Vector3f normal = new Vector3f(n[0], n[1], n[2]);
				Vector3f u = Math.abs(n[1]) > 0.5F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
				Vector3f v = new Vector3f(normal).cross(u);
				u = new Vector3f(v).cross(normal);
				float[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
				for (int i = 0; i < 4; i++) {
					float[] c = corners[inverted ? 3 - i : i];
					Vector3f p = new Vector3f(normal).add(new Vector3f(u).mul(c[0])).add(new Vector3f(v).mul(c[1]));
					builder.addVertex(p.x, p.y, p.z).setColor(WHITE);
				}
			}
			return upload("Rift cube", builder, 6);
		}
	}

	private static Mesh buildRing(float from, float to, float inner, float outer, boolean tilted) {
		VertexFormat format = DefaultVertexFormat.POSITION_TEX_COLOR;
		try (ByteBufferBuilder bytes = ByteBufferBuilder.exactlySized(RING_SEGMENTS * 4 * format.getVertexSize())) {
			BufferBuilder builder = new BufferBuilder(bytes, PrimitiveTopology.QUADS, format);
			float tilt = tilted ? DISK_TILT : 0.0F;
			float roll = tilted ? DISK_ROLL : 0.0F;
			int color = CataclysmAttributes.SIGNATURE;
			for (int i = 0; i < RING_SEGMENTS; i++) {
				float a0 = from + (to - from) * i / RING_SEGMENTS;
				float a1 = from + (to - from) * (i + 1) / RING_SEGMENTS;
				ringVertex(builder, inner, 0.0F, a0, tilt, roll, color);
				ringVertex(builder, outer, 1.0F, a0, tilt, roll, color);
				ringVertex(builder, outer, 1.0F, a1, tilt, roll, color);
				ringVertex(builder, inner, 0.0F, a1, tilt, roll, color);
			}
			return upload("Rift ring", builder, RING_SEGMENTS);
		}
	}

	private static void ringVertex(BufferBuilder builder, float radius, float u, float angle, float tilt, float roll, int color) {
		float x = radius * (float) Math.cos(angle);
		float y = radius * (float) Math.sin(angle) * (float) Math.cos(tilt);
		float z = radius * (float) Math.sin(angle) * (float) Math.sin(tilt);
		float rx = x * (float) Math.cos(roll) - y * (float) Math.sin(roll);
		float ry = x * (float) Math.sin(roll) + y * (float) Math.cos(roll);
		float v = (float) (angle / (Math.PI * 2.0));
		builder.addVertex(rx, ry, z).setUv(u, v).setColor(color);
	}

	private static Mesh upload(String label, BufferBuilder builder, int quads) {
		try (MeshData mesh = builder.buildOrThrow()) {
			GpuBuffer buffer = RenderSystem.getDevice().createBuffer(() -> label, GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST, mesh.vertexBuffer());
			return new Mesh(buffer, quads * 6);
		}
	}
}
