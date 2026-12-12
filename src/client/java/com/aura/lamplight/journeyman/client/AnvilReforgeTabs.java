package com.aura.lamplight.journeyman.client;

import com.aura.lamplight.journeyman.gear.ReforgeMenu;
import com.aura.lamplight.client.mixin.journeyman.SlotPositionAccessor;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

import java.util.List;

public final class AnvilReforgeTabs {
	public static final int ACTION_NONE = 0;
	public static final int ACTION_ANVIL = 1;
	public static final int ACTION_REFORGE = 2;

	public static final int TAB_ANVIL = 0;
	public static final int TAB_REFORGE = 1;
	private static final int STRIDE = ScreenTabs.COMPACT_STRIDE;

	private static final int[][] ANVIL_SLOTS = {{27, 47}, {76, 47}, {134, 47}};
	private static final int[][] REFORGE_SLOTS = {{45, 47}, {115, 47}, {80, 34}};

	private static final int TEXT_COLOR = 0xFF404040;
	private static final int COLOR_OK = 0xFF2E7D32;
	private static final int COLOR_BAD = 0xFF9A2A22;

	private AnvilReforgeTabs() {
	}

	public static int hit(final double mouseX, final double mouseY, final int leftPos, final int topPos) {
		if (ScreenTabs.isOver(leftPos, topPos, TAB_ANVIL, STRIDE, mouseX, mouseY)) {
			return ACTION_ANVIL;
		}
		if (ScreenTabs.isOver(leftPos, topPos, TAB_REFORGE, STRIDE, mouseX, mouseY)) {
			return ACTION_REFORGE;
		}
		return ACTION_NONE;
	}

	public static void extract(final GuiGraphicsExtractor gfx, final Font font, final int leftPos, final int topPos,
	                           final boolean reforge, final int mouseX, final int mouseY) {
		ScreenTabs.extractTab(gfx, leftPos, topPos, TAB_ANVIL, STRIDE, !reforge, mouseX, mouseY);
		ScreenTabs.extractTab(gfx, leftPos, topPos, TAB_REFORGE, STRIDE, reforge, mouseX, mouseY);
		ScreenTabs.extractSpriteIcon(gfx, leftPos, topPos, TAB_ANVIL, STRIDE, JourneymanSprites.ICON_ANVIL, 14);
		ScreenTabs.extractSpriteIcon(gfx, leftPos, topPos, TAB_REFORGE, STRIDE, JourneymanSprites.ICON_REFORGE, 14);
		int hovered = hit(mouseX, mouseY, leftPos, topPos);
		if (hovered != ACTION_NONE) {
			gfx.setTooltipForNextFrame(font, Component.translatable(hovered == ACTION_REFORGE
				? "journeyman.anvil.tab.reforge" : "journeyman.anvil.tab.anvil"), mouseX, mouseY);
		}
	}

	public static void placeSlots(final AbstractContainerMenu menu, final boolean reforge) {
		int[][] layout = reforge ? REFORGE_SLOTS : ANVIL_SLOTS;
		for (int i = 0; i < layout.length && i < menu.slots.size(); i++) {
			Slot slot = menu.getSlot(i);
			SlotPositionAccessor accessor = (SlotPositionAccessor) slot;
			accessor.lamplight$setX(layout[i][0]);
			accessor.lamplight$setY(layout[i][1]);
		}
	}

	public static void labels(final GuiGraphicsExtractor gfx, final Font font, final ReforgeMenu menu,
	                          final Component inventoryTitle) {
		gfx.text(font, Component.translatable("journeyman.anvil.title"), 60, 6, TEXT_COLOR, false);
		gfx.text(font, inventoryTitle, 8, 72, TEXT_COLOR, false);

		int status = menu.lamplight$reforgeStatus();
		int cost = menu.lamplight$reforgeCost();
		Component statusLine = Component.translatable(statusKey(status)).withStyle(status == 0 ? ChatFormatting.DARK_GREEN : ChatFormatting.DARK_RED);

		float scale = 0.75F;
		int wrap = (int) ((168 - 60) / scale);
		gfx.pose().pushMatrix();
		gfx.pose().translate(60.0F, 17.0F);
		gfx.pose().scale(scale, scale);
		int y = 0;
		if (cost > 0) {
			gfx.text(font, Component.translatable("journeyman.anvil.materials", cost), 0, y, TEXT_COLOR, false);
			y += 10;
		}
		List<FormattedCharSequence> lines = font.split(statusLine, wrap);
		int max = cost > 0 ? 2 : 3;
		for (int i = 0; i < lines.size() && i < max; i++) {
			gfx.text(font, lines.get(i), 0, y, status == 0 ? COLOR_OK : COLOR_BAD, false);
			y += 10;
		}
		gfx.pose().popMatrix();
	}

	private static String statusKey(final int ordinal) {
		String[] keys = {
			"ok", "no_item", "not_gear", "already_refined", "maxed", "needs_mastery", "needs_material", "wrong_material"
		};
		int index = ordinal >= 0 && ordinal < keys.length ? ordinal : 1;
		return "journeyman.reforge.status." + keys[index];
	}
}
