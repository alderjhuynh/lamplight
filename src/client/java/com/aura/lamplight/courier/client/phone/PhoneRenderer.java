package com.aura.lamplight.courier.client.phone;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector4f;

public final class PhoneRenderer {

	private static final float HAND_FOV_DEG = 70.0F;
	private static final int FULL_BRIGHT = 0xF000F0;

	private static PhoneMesh mesh;

	private static final Matrix4f LAST_CAM = new Matrix4f();
	private static boolean hasCam;

	private PhoneRenderer() {
	}

	private static PhoneMesh mesh() {
		if (mesh == null) {
			mesh = PhoneMesh.load("/assets/lamplight/models/phone/phone.obj");
		}
		return mesh;
	}

	public static void submit(PoseStack ps, SubmitNodeCollector collector, boolean rightHanded, float open,
			float tiltYaw, float tiltPitch, int caseColor) {
		float side = rightHanded ? 1.0F : -1.0F;
		float tx = PhonePose.X * side;
		float ty = Mth.lerp(open, PhonePose.Y - PhonePose.RISE, PhonePose.Y);
		float tz = PhonePose.Z;

		ps.pushPose();
		ps.translate(tx, ty, tz);
		ps.mulPose(Axis.ZP.rotationDegrees(PhonePose.ROLL * side));
		ps.mulPose(Axis.YP.rotationDegrees(PhonePose.YAW * side + tiltYaw));
		ps.mulPose(Axis.XP.rotationDegrees(PhonePose.PITCH + tiltPitch));
		ps.scale(PhonePose.SCALE, PhonePose.SCALE, PhonePose.SCALE);
		ps.translate(0.0F, -PhoneMesh.BODY_CENTER_Y, 0.0F);

		LAST_CAM.set(RenderSystem.getModelViewStack()).mul(ps.last().pose());
		hasCam = Math.abs(LAST_CAM.determinant()) > 1.0E-9F;

		PhoneMesh m = mesh();
		collector.submitCustomGeometry(ps, RenderTypes.entitySolid(PhoneGpu.WHITE), (pose, buf) -> {
			for (PhoneMesh.Triangle t : m.triangles()) {
				if ("phone_screen".equals(t.part()) || "Mat_Screen".equals(t.material())) {
					continue;
				}
				int argb = partColor(t.part(), t.material(), caseColor);
				vertex(buf, pose, t.a(), argb);
				vertex(buf, pose, t.b(), argb);
				vertex(buf, pose, t.c(), argb);
				vertex(buf, pose, t.c(), argb);
			}
		});

		collector.submitCustomGeometry(ps, RenderTypes.text(PhoneGpu.SCREEN), (pose, buf) -> {
			float x0 = PhoneMesh.SCREEN_MIN_X, x1 = PhoneMesh.SCREEN_MAX_X;
			float y0 = PhoneMesh.SCREEN_MIN_Y, y1 = PhoneMesh.SCREEN_MAX_Y;
			float z = PhoneMesh.SCREEN_Z;
			buf.addVertex(pose, x0, y1, z).setColor(-1).setUv(0.0F, 0.0F).setLight(FULL_BRIGHT);
			buf.addVertex(pose, x0, y0, z).setColor(-1).setUv(0.0F, 1.0F).setLight(FULL_BRIGHT);
			buf.addVertex(pose, x1, y0, z).setColor(-1).setUv(1.0F, 1.0F).setLight(FULL_BRIGHT);
			buf.addVertex(pose, x1, y1, z).setColor(-1).setUv(1.0F, 0.0F).setLight(FULL_BRIGHT);
		});
		ps.popPose();
	}

	private static void vertex(VertexConsumer buf, com.mojang.blaze3d.vertex.PoseStack.Pose pose, PhoneMesh.Vertex v,
			int argb) {
		buf.addVertex(pose, v.x(), v.y(), v.z())
				.setColor(argb)
				.setUv(0.5F, 0.5F)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(FULL_BRIGHT)
				.setNormal(pose, v.nx(), v.ny(), v.nz());
	}

	public static Vector2f toCanvas(double mouseX, double mouseY, int guiWidth, int guiHeight) {
		Vector2f miss = new Vector2f(-1000.0F, -1000.0F);
		if (!hasCam || guiWidth <= 0 || guiHeight <= 0) {
			return miss;
		}
		Minecraft mc = Minecraft.getInstance();
		float aspect = (float) mc.getWindow().getWidth() / (float) mc.getWindow().getHeight();
		float tanHalf = (float) Math.tan(Math.toRadians(HAND_FOV_DEG) * 0.5);
		float ndcX = (float) (mouseX / guiWidth * 2.0 - 1.0);
		float ndcY = (float) (1.0 - mouseY / guiHeight * 2.0);

		Matrix4f inv = new Matrix4f(LAST_CAM).invert();
		Vector4f origin = new Vector4f(0, 0, 0, 1).mul(inv);
		Vector4f dir = new Vector4f(ndcX * tanHalf * aspect, ndcY * tanHalf, -1.0F, 0.0F).mul(inv);
		if (Math.abs(dir.z) < 1.0E-7F) {
			return miss;
		}
		float t = (PhoneMesh.SCREEN_Z - origin.z) / dir.z;
		if (t <= 0.0F) {
			return miss;
		}
		float hx = origin.x + t * dir.x;
		float hy = origin.y + t * dir.y;
		float u = (hx - PhoneMesh.SCREEN_MIN_X) / (PhoneMesh.SCREEN_MAX_X - PhoneMesh.SCREEN_MIN_X);
		float v = (PhoneMesh.SCREEN_MAX_Y - hy) / (PhoneMesh.SCREEN_MAX_Y - PhoneMesh.SCREEN_MIN_Y);
		return new Vector2f(u * PhoneUi.W, v * PhoneUi.H);
	}

	private static int partColor(String part, String material, int caseColor) {
		return switch (material) {
			case "Mat_Case" -> 0xFF000000 | (caseColor & 0xFFFFFF);
			case "Mat_Plateau" -> scale(caseColor, 0.84F, 0);
			case "Mat_BackPanel" -> {
				int r = caseColor >> 16 & 0xFF, g = caseColor >> 8 & 0xFF, b = caseColor & 0xFF;
				int luma = (r * 3 + g * 6 + b) / 10;
				yield luma > 205 ? scale(caseColor, 0.93F, 0) : scale(caseColor, 1.18F, 8);
			}
			case "Mat_CaseRing" -> scale(caseColor, 0.54F, 0);
			case "Mat_Button" -> scale(caseColor, 0.72F, 0);
			case "Mat_CameraGlass" -> 0xFF101317;
			case "Mat_CameraLens" -> 0xFF1C2230;
			case "Mat_SensorDark" -> 0xFF14161C;
			case "Mat_Flash" -> 0xFFFFF6E2;
			default -> "phone_case".equals(part) ? 0xFF000000 | (caseColor & 0xFFFFFF) : 0xFF242830;
		};
	}

	private static int scale(int rgb, float f, int lift) {
		int r = Mth.clamp(Math.round((rgb >> 16 & 0xFF) * f) + lift, 0, 255);
		int g = Mth.clamp(Math.round((rgb >> 8 & 0xFF) * f) + lift, 0, 255);
		int b = Mth.clamp(Math.round((rgb & 0xFF) * f) + lift, 0, 255);
		return 0xFF000000 | r << 16 | g << 8 | b;
	}
}
