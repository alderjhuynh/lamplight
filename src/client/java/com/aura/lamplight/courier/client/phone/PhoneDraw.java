package com.aura.lamplight.courier.client.phone;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

final class PhoneDraw {

	static final int BLUE = 0xFF007AFF;
	static final int RED = 0xFFFF3B30;
	static final int GREY = 0xFF8E8E93;
	static final int SEPARATOR = 0xFFE5E5EA;
	static final int BUBBLE_IN = 0xFFE9E9EB;
	static final int INK = 0xFF111318;
	static final int WHITE = 0xFFFFFFFF;
	static final int BLACK = 0xFF000000;

	private static final int[] AVATARS = {
			0xFF5E5CE6, 0xFFFF9F0A, 0xFF30B0C7, 0xFFFF375F, 0xFF34C759, 0xFFAF52DE
	};

	private PhoneDraw() {
	}

	static Identifier tex(String path) {
		return Identifier.fromNamespaceAndPath("lamplight", "textures/phone/" + path + ".png");
	}

	static Identifier appIcon(String name) {
		return tex("icons/" + name);
	}

	static Identifier glyph(String name) {
		return tex("ui/phone/" + name);
	}

	static int avatarColor(java.util.UUID id) {
		return AVATARS[Math.floorMod(id.hashCode(), AVATARS.length)];
	}

	static void square(GuiGraphicsExtractor gfx, Identifier id, int x, int y, int size, int argb) {
		gfx.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0.0F, 0.0F, size, size, 128, 128, 128, 128, argb);
	}

	static void scaled(GuiGraphicsExtractor gfx, Identifier id, int x, int y, int w, int h, int texW, int texH, int argb) {
		gfx.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0.0F, 0.0F, w, h, texW, texH, texW, texH, argb);
	}

	static void wallpaper(GuiGraphicsExtractor gfx, Identifier id, int x, int y, int w, int h) {
		final int texW = 720;
		final int texH = 1264;
		float want = (float) w / (float) h;
		int regionW = texW;
		int regionH = texH;
		if ((float) texW / texH > want) {
			regionW = Math.round(texH * want);
		} else {
			regionH = Math.round(texW / want);
		}
		float u = (texW - regionW) / 2.0F;
		float v = (texH - regionH) / 2.0F;
		gfx.blit(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, w, h, regionW, regionH, texW, texH, WHITE);
	}

	static void rrect(GuiGraphicsExtractor gfx, int x, int y, int w, int h, int r, int argb) {
		r = Math.min(r, Math.min(w, h) / 2);
		if (r <= 0) {
			gfx.fill(x, y, x + w, y + h, argb);
			return;
		}
		for (int i = 0; i < r; i++) {
			int inset = inset(r, i);
			gfx.fill(x + inset, y + i, x + w - inset, y + i + 1, argb);
			gfx.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, argb);
		}
		gfx.fill(x, y + r, x + w, y + h - r, argb);
	}

	static void circle(GuiGraphicsExtractor gfx, int cx, int cy, int radius, int argb) {
		rrect(gfx, cx - radius, cy - radius, radius * 2, radius * 2, radius, argb);
	}

	static void cornerMask(GuiGraphicsExtractor gfx, int x, int y, int w, int h, int r, int argb) {
		for (int i = 0; i < r; i++) {
			int inset = inset(r, i);
			if (inset <= 0) {
				continue;
			}
			gfx.fill(x, y + i, x + inset, y + i + 1, argb);
			gfx.fill(x + w - inset, y + i, x + w, y + i + 1, argb);
			gfx.fill(x, y + h - 1 - i, x + inset, y + h - i, argb);
			gfx.fill(x + w - inset, y + h - 1 - i, x + w, y + h - i, argb);
		}
	}

	private static int inset(int r, int row) {
		double dy = r - row - 0.5;
		double dx = Math.sqrt(Math.max(0.0, (double) r * r - dy * dy));
		return r - (int) Math.round(dx);
	}
}
