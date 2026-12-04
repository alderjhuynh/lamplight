package com.aura.lamplight.almanac.client;

import com.aura.lamplight.almanac.AlmanacCalendar;
import com.aura.lamplight.almanac.AlmanacDate;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class ClockReadout implements HudElement {
	private static final int OFFSET_BELOW_CROSSHAIR = 14;
	private static final int LINE_HEIGHT = 11;

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final DeltaTracker deltaTracker) {
		final Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null) {
			return;
		}
		final HitResult hit = minecraft.hitResult;
		if (!(hit instanceof EntityHitResult entityHit) || !(entityHit.getEntity() instanceof ItemFrame frame)
				|| !frame.getItem().is(Items.CLOCK)) {
			return;
		}

		final AlmanacDate date = AlmanacCalendar.dateAt(minecraft.level);
		final Component season = date.subSeason().displayName(date.season());
		final Component calendar = Component.translatable("almanac.lamplight.date",
				date.dayOfMonth(), date.month(), date.year()).withStyle(ChatFormatting.GRAY);

		final Font font = minecraft.font;
		final int x = graphics.guiWidth() / 2;
		final int y = graphics.guiHeight() / 2 + OFFSET_BELOW_CROSSHAIR;
		graphics.centeredText(font, season, x, y, 0xFFFFFFFF);
		graphics.centeredText(font, calendar, x, y + LINE_HEIGHT, 0xFFAAAAAA);
	}
}
