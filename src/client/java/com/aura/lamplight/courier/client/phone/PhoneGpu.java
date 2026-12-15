package com.aura.lamplight.courier.client.phone;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.nio.IntBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.lwjgl.system.MemoryUtil;

public final class PhoneGpu {

	public static final Identifier SCREEN = Identifier.fromNamespaceAndPath("lamplight", "phone/screen");
	public static final Identifier WHITE = Identifier.fromNamespaceAndPath("lamplight", "phone/white");

	private static final class LinearTexture extends DynamicTexture {
		LinearTexture(String label, int w, int h) {
			super(label, w, h, false);
			this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
		}
	}

	private static LinearTexture screen;
	private static boolean ready;

	private PhoneGpu() {
	}

	public static void ensure(Minecraft mc) {
		if (ready) {
			return;
		}
		screen = new LinearTexture("lamplight_phone_screen", PhoneUi.W, PhoneUi.H);
		screen.getPixels().fillRect(0, 0, PhoneUi.W, PhoneUi.H, 0xFF000000);
		screen.upload();
		mc.getTextureManager().register(SCREEN, screen);

		DynamicTexture white = new DynamicTexture("lamplight_phone_white", 1, 1, false);
		white.getPixels().setPixel(0, 0, 0xFFFFFFFF);
		white.upload();
		mc.getTextureManager().register(WHITE, white);
		ready = true;
	}

	public static void upload(int[] argb) {
		if (!ready) {
			return;
		}
		NativeImage img = screen.getPixels();
		long ptr = img.getPointer();
		if (ptr == 0L) {
			return;
		}
		IntBuffer dst = MemoryUtil.memIntBuffer(ptr, PhoneUi.W * PhoneUi.H);
		for (int i = 0; i < argb.length; i++) {
			int p = argb[i];
			dst.put(i, (p & 0xFF00FF00) | ((p >> 16) & 0xFF) | ((p & 0xFF) << 16));
		}
		screen.upload();
	}
}
