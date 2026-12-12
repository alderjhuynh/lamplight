package com.aura.lamplight.journeyman.client;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public final class ScreenTabs {
	public static final int WIDTH = 28;
	public static final int HEIGHT = 32;
	public static final int STRIDE = 32;
	public static final int OVERLAP = 4;
	public static final int MAX = 8;

	private ScreenTabs() {
	}

	public static final int COMPACT_STRIDE = 29;

	public static int x(final int left, final int index) {
		return x(left, index, STRIDE);
	}

	public static int x(final int left, final int index, final int stride) {
		return left + stride * index;
	}

	public static int y(final int top) {
		return top - HEIGHT + OVERLAP;
	}

	public static boolean isOver(final int left, final int top, final int index, final double mouseX, final double mouseY) {
		return isOver(left, top, index, STRIDE, mouseX, mouseY);
	}

	public static boolean isOver(final int left, final int top, final int index, final int stride, final double mouseX, final double mouseY) {
		int x = x(left, index, stride);
		int y = y(top);
		return mouseX > x && mouseX < x + WIDTH && mouseY > y && mouseY < y + HEIGHT;
	}

	private static Identifier sprite(final int index, final boolean selected) {
		if (index == 0) {
			return selected ? JourneymanSprites.TAB_LEFT_SELECTED : JourneymanSprites.TAB_LEFT;
		}
		if (index == MAX - 1) {
			return selected ? JourneymanSprites.TAB_RIGHT_SELECTED : JourneymanSprites.TAB_RIGHT;
		}
		return selected ? JourneymanSprites.TAB_MIDDLE_SELECTED : JourneymanSprites.TAB_MIDDLE;
	}

	public static void extractTab(final GuiGraphicsExtractor gfx, final int left, final int top, final int index, final boolean selected,
	                              final int mouseX, final int mouseY) {
		extractTab(gfx, left, top, index, STRIDE, selected, mouseX, mouseY);
	}

	public static void extractTab(final GuiGraphicsExtractor gfx, final int left, final int top, final int index, final int stride,
	                              final boolean selected, final int mouseX, final int mouseY) {
		gfx.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(index, selected), x(left, index, stride), y(top), WIDTH, HEIGHT);
		if (!selected && isOver(left, top, index, stride, mouseX, mouseY)) {
			gfx.requestCursor(CursorTypes.POINTING_HAND);
		}
	}

	public static void extractItemIcon(final GuiGraphicsExtractor gfx, final int left, final int top, final int index, final ItemStack icon) {
		gfx.fakeItem(icon, x(left, index) + 6, y(top) + 9);
	}

	public static void extractSpriteIcon(final GuiGraphicsExtractor gfx, final int left, final int top, final int index,
	                                     final int stride, final Identifier icon, final int size) {
		int offset = (16 - size) / 2;
		gfx.blitSprite(RenderPipelines.GUI_TEXTURED, icon, x(left, index, stride) + 6 + offset, y(top) + 9 + offset, size, size);
	}
}
