package com.aura.lamplight.courier.client.phone;

import com.aura.lamplight.almanac.AlmanacCalendar;
import com.aura.lamplight.almanac.AlmanacDate;
import com.aura.lamplight.courier.CourierMessage;
import com.aura.lamplight.courier.CourierRules;
import com.aura.lamplight.courier.SendResultPayload;
import com.aura.lamplight.courier.client.ClientMailbox;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class PhoneScreen extends Screen {

	private enum View { HOME, LIST, CHAT, COMPOSE, CLOCK, SETTINGS }

	private static final int BODY_W = 140;
	private static final int BODY_H = 246;
	private static final int BEZEL = 5;
	private static final int SW = BODY_W - BEZEL * 2;
	private static final int SH = BODY_H - BEZEL * 2;
	private static final int HEADER = 36;
	private static final int ROW = 30;
	private static final int MAX_SHOWN_MESSAGES = 200;
	private static final long STAMP_GAP_MILLIS = 15L * 60L * 1000L;

	private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT);
	private static final DateTimeFormatter STAMP_FMT = DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.ROOT);

	private record Hit(int x, int y, int w, int h, Runnable action) {
		boolean contains(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	private record Bubble(boolean sent, boolean pending, List<String> lines, int w, int h, String stamp) {
	}

	private final List<Hit> hits = new ArrayList<>();
	private View view = View.HOME;
	private int scroll;
	private int px;
	private int py;

	private UUID chatPeer;
	private String chatName = "";
	private String draft = "";
	private EditBox chatBox;
	private int pillX;
	private int pillY;

	private Component flash;
	private long flashUntil;
	private boolean listening;

	private final ClientMailbox.Listener listener = new ClientMailbox.Listener() {
		@Override
		public void onMessage(CourierMessage message) {
			if (view == View.CHAT && chatPeer != null && message.peerOf(selfId()).equals(chatPeer)) {
				scroll = 0;
				PhoneState.markRead(chatPeer);
			}
		}

		@Override
		public void onSendResult(UUID clientId, SendResultPayload.Result result) {
			if (result != SendResultPayload.Result.OK) {
				flash(Component.translatable("gui.lamplight.phone.error." + result.name().toLowerCase(Locale.ROOT)));
			}
		}
	};

	public PhoneScreen() {
		super(Component.translatable("gui.lamplight.phone.title"));
	}

	@Override
	protected void init() {
		if (!listening) {
			ClientMailbox.addListener(listener);
			listening = true;
		}
		if (view == View.CHAT) {
			buildChatBox();
		}
	}

	@Override
	public void removed() {
		if (listening) {
			ClientMailbox.removeListener(listener);
			listening = false;
		}
		if (view == View.CHAT && chatPeer != null) {
			PhoneState.markRead(chatPeer);
		}
		super.removed();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		if (this.minecraft != null) {
			this.minecraft.setScreenAndShow(null);
		} else {
			super.onClose();
		}
	}

	private UUID selfId() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null ? mc.player.getUUID() : new UUID(0L, 0L);
	}

	private void flash(Component message) {
		this.flash = message;
		this.flashUntil = System.currentTimeMillis() + 3000L;
	}

	private void setView(View next) {
		if (view == View.CHAT && chatPeer != null) {
			PhoneState.markRead(chatPeer);
		}
		this.view = next;
		this.scroll = 0;
		this.chatBox = null;
		this.clearWidgets();
		if (next == View.CHAT) {
			buildChatBox();
			PhoneState.markRead(chatPeer);
		}
	}

	private void openChat(UUID peer, String name) {
		this.chatPeer = peer;
		this.chatName = name;
		this.draft = "";
		setView(View.CHAT);
	}

	private void back() {
		setView(view == View.CHAT || view == View.COMPOSE ? View.LIST : View.HOME);
	}

	private void buildChatBox() {
		pillX = px() + 6;
		pillY = py() + SH - 34;
		chatBox = new EditBox(this.font, pillX + 7, pillY + 5, 98 - 14, 8, Component.translatable("gui.lamplight.phone.message_hint"));
		chatBox.setBordered(false);
		chatBox.setMaxLength(CourierRules.MAX_TEXT_LENGTH);
		chatBox.setTextColor(PhoneDraw.INK);
		chatBox.setHint(Component.translatable("gui.lamplight.phone.message_hint"));
		chatBox.setValue(draft);
		chatBox.setResponder(value -> draft = value);
		addRenderableWidget(chatBox);
		setInitialFocus(chatBox);
	}

	private void sendCurrent() {
		if (chatBox == null || chatPeer == null) {
			return;
		}
		String text = chatBox.getValue();
		if (text.isBlank()) {
			return;
		}
		if (ClientMailbox.send(chatPeer, text) != null) {
			chatBox.setValue("");
			scroll = 0;
		} else {
			flash(Component.translatable("gui.lamplight.phone.error.unsendable"));
		}
	}

	private int px() {
		return (this.width - BODY_W) / 2 + BEZEL;
	}

	private int py() {
		return (this.height - BODY_H) / 2 + BEZEL;
	}

	private void hit(int x, int y, int w, int h, Runnable action) {
		hits.add(new Hit(x, y, w, h, action));
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float delta) {
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float delta) {
		gfx.fill(0, 0, this.width, this.height, 0x88000000);
		hits.clear();
		px = px();
		py = py();
		int bx = px - BEZEL;
		int by = py - BEZEL;

		PhoneDraw.rrect(gfx, bx, by, BODY_W, BODY_H, 14, PhoneState.CASE_COLORS[PhoneState.caseColorIndex()]);
		PhoneDraw.rrect(gfx, bx + 3, by + 3, BODY_W - 6, BODY_H - 6, 12, PhoneDraw.BLACK);

		gfx.enableScissor(px, py, px + SW, py + SH);
		boolean onDark = switch (view) {
			case HOME -> renderHome(gfx);
			case LIST -> renderList(gfx);
			case CHAT -> renderChat(gfx);
			case COMPOSE -> renderCompose(gfx);
			case CLOCK -> renderClock(gfx);
			case SETTINGS -> renderSettings(gfx);
		};
		renderStatusBar(gfx, onDark);
		renderHomeBar(gfx, onDark);
		gfx.disableScissor();
		PhoneDraw.cornerMask(gfx, px, py, SW, SH, 9, PhoneDraw.BLACK);

		super.extractRenderState(gfx, mouseX, mouseY, delta);
	}

	private void renderStatusBar(GuiGraphicsExtractor gfx, boolean onDark) {
		int fg = onDark ? PhoneDraw.WHITE : PhoneDraw.INK;
		gfx.text(this.font, LocalTime.now().format(CLOCK_FMT), px + 9, py + 3, fg, onDark);
		int dim = 0x66000000 | (fg & 0x00FFFFFF);
		int link = ClientMailbox.isActive() ? fg : dim;
		PhoneDraw.scaled(gfx, PhoneDraw.tex("ui/signal"), px + SW - 45, py + 4, 9, 7, 208, 152, link);
		PhoneDraw.scaled(gfx, PhoneDraw.tex("ui/wifi"), px + SW - 34, py + 4, 9, 7, 204, 148, link);
		PhoneDraw.scaled(gfx, PhoneDraw.tex("ui/battery"), px + SW - 23, py + 4, 14, 7, 220, 110, fg);
	}

	private void renderHomeBar(GuiGraphicsExtractor gfx, boolean onDark) {
		gfx.fill(px + SW / 2 - 20, py + SH - 5, px + SW / 2 + 20, py + SH - 3, onDark ? 0xCCFFFFFF : PhoneDraw.INK);
		if (view != View.HOME) {
			hit(px + 25, py + SH - 11, 80, 11, () -> setView(View.HOME));
		}
	}

	private void whitePage(GuiGraphicsExtractor gfx) {
		gfx.fill(px, py, px + SW, py + SH, PhoneDraw.WHITE);
	}

	private void pageHeader(GuiGraphicsExtractor gfx, Component title, boolean cancelText) {
		if (cancelText) {
			Component cancel = Component.translatable("gui.lamplight.phone.cancel");
			gfx.text(this.font, cancel, px + 8, py + 19, PhoneDraw.BLUE, false);
			hit(px + 4, py + 14, this.font.width(cancel) + 8, 18, this::back);
		} else {
			PhoneDraw.square(gfx, PhoneDraw.glyph("chevron_left"), px + 4, py + 17, 12, PhoneDraw.BLUE);
			hit(px + 2, py + 14, 22, 18, this::back);
		}
		Component bold = title.copy().withStyle(ChatFormatting.BOLD);
		gfx.text(this.font, bold, px + (SW - this.font.width(bold)) / 2, py + 19, PhoneDraw.INK, false);
		gfx.fill(px, py + HEADER - 2, px + SW, py + HEADER - 1, PhoneDraw.SEPARATOR);
	}

	private boolean renderHome(GuiGraphicsExtractor gfx) {
		PhoneDraw.wallpaper(gfx, PhoneDraw.tex("wallpapers/" + PhoneState.WALLPAPER_FILES[PhoneState.wallpaper()]),
				px, py, SW, SH);

		int cx = px + 8;
		int cy = py + 20;
		PhoneDraw.rrect(gfx, cx, cy, SW - 16, 48, 8, 0x66000000);
		bigText(gfx, LocalTime.now().format(CLOCK_FMT), cx + 8, cy + 6, 2.0F, PhoneDraw.WHITE);
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null) {
			AlmanacDate date = AlmanacCalendar.dateAt(mc.level);
			gfx.text(this.font, date.subSeason().displayName(date.season()), cx + 8, cy + 25, PhoneDraw.WHITE, true);
			gfx.text(this.font, Component.translatable("gui.lamplight.phone.date_short", date.dayOfMonth(), date.month()),
					cx + 8, cy + 35, 0xFFD8D8D8, true);
		}
		hit(cx, cy, SW - 16, 48, () -> setView(View.CLOCK));

		PhoneDraw.rrect(gfx, px + 6, py + SH - 46, SW - 12, 34, 10, 0x66FFFFFF);
		int iconY = py + SH - 42;
		int startX = px + 16;
		dockIcon(gfx, "messages", startX, iconY, View.LIST, PhoneState.totalUnread());
		dockIcon(gfx, "clock", startX + 36, iconY, View.CLOCK, 0);
		dockIcon(gfx, "settings", startX + 72, iconY, View.SETTINGS, 0);
		return true;
	}

	private void dockIcon(GuiGraphicsExtractor gfx, String name, int x, int y, View target, int badge) {
		PhoneDraw.square(gfx, PhoneDraw.appIcon(name), x, y, 26, PhoneDraw.WHITE);
		hit(x, y, 26, 26, () -> setView(target));
		if (badge > 0) {
			int bx = x + 24;
			int by = y + 2;
			PhoneDraw.circle(gfx, bx, by, 5, PhoneDraw.RED);
			String label = badge > 9 ? "+" : Integer.toString(badge);
			gfx.text(this.font, label, bx - this.font.width(label) / 2, by - 4, PhoneDraw.WHITE, false);
		}
	}

	private void bigText(GuiGraphicsExtractor gfx, String text, int x, int y, float scale, int color) {
		var pose = gfx.pose();
		pose.pushMatrix();
		pose.translate((float) x, (float) y);
		pose.scale(scale, scale);
		gfx.text(this.font, text, 0, 0, color, true);
		pose.popMatrix();
	}

	private boolean renderList(GuiGraphicsExtractor gfx) {
		whitePage(gfx);
		bigText(gfx, Component.translatable("gui.lamplight.phone.messages").getString(), px + 8, py + 17, 1.5F, PhoneDraw.INK);
		PhoneDraw.square(gfx, PhoneDraw.glyph("square_pencil"), px + SW - 22, py + 18, 13, PhoneDraw.BLUE);
		hit(px + SW - 26, py + 14, 22, 20, () -> setView(View.COMPOSE));
		gfx.fill(px, py + HEADER - 2, px + SW, py + HEADER - 1, PhoneDraw.SEPARATOR);

		if (!ClientMailbox.isActive()) {
			centeredNote(gfx, "gui.lamplight.phone.no_service", "gui.lamplight.phone.no_service_hint");
			return false;
		}
		List<UUID> peers = ClientMailbox.peersByRecency();
		if (peers.isEmpty()) {
			centeredNote(gfx, "gui.lamplight.phone.no_chats", "gui.lamplight.phone.no_chats_hint");
			return false;
		}

		int top = py + HEADER;
		int bottom = py + SH - 10;
		scroll = Math.max(0, Math.min(scroll, Math.max(0, peers.size() * ROW - (bottom - top))));
		UUID self = selfId();
		gfx.enableScissor(px, top, px + SW, bottom);
		for (int i = 0; i < peers.size(); i++) {
			int y = top + i * ROW - scroll;
			if (y + ROW < top || y > bottom) {
				continue;
			}
			UUID peer = peers.get(i);
			List<CourierMessage> thread = ClientMailbox.conversation(peer);
			if (thread.isEmpty()) {
				continue;
			}
			CourierMessage last = thread.get(thread.size() - 1);
			String name = last.peerNameOf(self);
			boolean unread = PhoneState.unread(peer) > 0;

			avatar(gfx, px + 18, y + 15, 10, peer, name);
			Component bold = Component.literal(name).withStyle(ChatFormatting.BOLD);
			gfx.text(this.font, bold, px + 34, y + 6, PhoneDraw.INK, false);
			String preview = (last.from().equals(self) ? "You: " : "") + last.text();
			gfx.text(this.font, clip(preview, SW - 34 - 14), px + 34, y + 17, PhoneDraw.GREY, false);
			if (unread) {
				PhoneDraw.circle(gfx, px + SW - 8, y + 15, 3, PhoneDraw.BLUE);
			}
			gfx.fill(px + 34, y + ROW - 1, px + SW, y + ROW, PhoneDraw.SEPARATOR);
			hit(px, Math.max(y, top), SW, Math.min(ROW, bottom - Math.max(y, top)), () -> openChat(peer, name));
		}
		gfx.disableScissor();
		return false;
	}

	private void centeredNote(GuiGraphicsExtractor gfx, String titleKey, String hintKey) {
		Component title = Component.translatable(titleKey).withStyle(ChatFormatting.BOLD);
		int y = py + SH / 2 - 20;
		gfx.text(this.font, title, px + (SW - this.font.width(title)) / 2, y, PhoneDraw.INK, false);
		List<String> lines = wrap(Component.translatable(hintKey).getString(), SW - 24);
		for (int i = 0; i < lines.size(); i++) {
			String line = lines.get(i);
			gfx.text(this.font, line, px + (SW - this.font.width(line)) / 2, y + 14 + i * 10, PhoneDraw.GREY, false);
		}
	}

	private void avatar(GuiGraphicsExtractor gfx, int cx, int cy, int radius, UUID id, String name) {
		PhoneDraw.circle(gfx, cx, cy, radius, PhoneDraw.avatarColor(id));
		String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT);
		gfx.text(this.font, initial, cx - this.font.width(initial) / 2, cy - 4, PhoneDraw.WHITE, false);
	}


	private boolean renderChat(GuiGraphicsExtractor gfx) {
		whitePage(gfx);
		pageHeader(gfx, Component.literal(chatName), false);

		int top = py + HEADER;
		int bottom = py + SH - 40;
		UUID self = selfId();

		List<Bubble> items = layoutChat(self);
		int total = 4;
		for (Bubble b : items) {
			total += b.h() + 3 + (b.stamp() != null ? 12 : 0);
		}
		int viewH = bottom - top;
		scroll = Math.max(0, Math.min(scroll, Math.max(0, total - viewH)));

		gfx.enableScissor(px, top, px + SW, bottom);
		int y = bottom - total + scroll + 4;
		for (Bubble b : items) {
			if (b.stamp() != null) {
				gfx.text(this.font, b.stamp(), px + (SW - this.font.width(b.stamp())) / 2, y + 2, PhoneDraw.GREY, false);
				y += 12;
			}
			int x = b.sent() ? px + SW - 8 - b.w() : px + 8;
			int fill = b.sent() ? (b.pending() ? 0x88007AFF : PhoneDraw.BLUE) : PhoneDraw.BUBBLE_IN;
			int ink = b.sent() ? PhoneDraw.WHITE : PhoneDraw.INK;
			if (y + b.h() >= top && y <= bottom) {
				PhoneDraw.rrect(gfx, x, y, b.w(), b.h(), 6, fill);
				for (int i = 0; i < b.lines().size(); i++) {
					gfx.text(this.font, b.lines().get(i), x + 5, y + 3 + i * 10, ink, false);
				}
			}
			y += b.h() + 3;
		}
		gfx.disableScissor();

		gfx.fill(px, py + SH - 40, px + SW, py + SH - 39, PhoneDraw.SEPARATOR);
		PhoneDraw.rrect(gfx, pillX, pillY, 98, 18, 9, 0xFFF2F2F7);
		int cx = px + SW - 12;
		int cy = pillY + 9;
		boolean canSend = chatBox != null && !chatBox.getValue().isBlank();
		PhoneDraw.circle(gfx, cx, cy, 8, canSend ? PhoneDraw.BLUE : 0xFFC7C7CC);
		PhoneDraw.square(gfx, PhoneDraw.glyph("arrow_up"), cx - 5, cy - 5, 10, PhoneDraw.WHITE);
		hit(cx - 8, cy - 8, 16, 16, this::sendCurrent);
		hit(pillX, pillY, 98, 18, () -> {
			if (chatBox != null) {
				this.setFocused(chatBox);
			}
		});

		if (flash != null && System.currentTimeMillis() < flashUntil) {
			int w = this.font.width(flash) + 10;
			PhoneDraw.rrect(gfx, px + (SW - w) / 2, top + 2, w, 13, 6, PhoneDraw.RED);
			gfx.text(this.font, flash, px + (SW - w) / 2 + 5, top + 4, PhoneDraw.WHITE, false);
		}
		return false;
	}

	private List<Bubble> layoutChat(UUID self) {
		List<CourierMessage> thread = ClientMailbox.conversation(chatPeer);
		int from = Math.max(0, thread.size() - MAX_SHOWN_MESSAGES);
		List<Bubble> out = new ArrayList<>();
		long prev = 0L;
		for (int i = from; i < thread.size(); i++) {
			CourierMessage m = thread.get(i);
			String stamp = (prev == 0L || m.sentAtMillis() - prev > STAMP_GAP_MILLIS) ? stampFor(m.sentAtMillis()) : null;
			prev = m.sentAtMillis();
			out.add(bubble(m.text(), m.from().equals(self), false, stamp));
		}
		for (ClientMailbox.Pending p : ClientMailbox.pendingTo(chatPeer)) {
			out.add(bubble(p.text(), true, true, null));
		}
		return out;
	}

	private Bubble bubble(String text, boolean sent, boolean pending, String stamp) {
		List<String> lines = wrap(text, 76);
		int widest = 0;
		for (String line : lines) {
			widest = Math.max(widest, this.font.width(line));
		}
		return new Bubble(sent, pending, lines, widest + 10, lines.size() * 10 + 5, stamp);
	}

	private String stampFor(long millis) {
		ZonedDateTime when = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault());
		return when.toLocalDate().equals(LocalDate.now()) ? when.format(CLOCK_FMT) : when.format(STAMP_FMT);
	}

	private boolean renderCompose(GuiGraphicsExtractor gfx) {
		whitePage(gfx);
		pageHeader(gfx, Component.translatable("gui.lamplight.phone.new_message"), true);

		List<PlayerInfo> online = new ArrayList<>();
		ClientPacketListener conn = Minecraft.getInstance().getConnection();
		UUID self = selfId();
		if (conn != null) {
			for (PlayerInfo info : conn.getOnlinePlayers()) {
				if (!info.getProfile().id().equals(self)) {
					online.add(info);
				}
			}
		}
		online.sort(Comparator.comparing((PlayerInfo info) -> info.getProfile().name().toLowerCase(Locale.ROOT)));
		if (online.isEmpty()) {
			Component none = Component.translatable("gui.lamplight.phone.nobody_online");
			gfx.text(this.font, none, px + (SW - this.font.width(none)) / 2, py + SH / 2 - 8, PhoneDraw.GREY, false);
			return false;
		}

		int top = py + HEADER;
		int bottom = py + SH - 10;
		int rowH = 24;
		scroll = Math.max(0, Math.min(scroll, Math.max(0, online.size() * rowH - (bottom - top))));
		gfx.enableScissor(px, top, px + SW, bottom);
		for (int i = 0; i < online.size(); i++) {
			int y = top + i * rowH - scroll;
			if (y + rowH < top || y > bottom) {
				continue;
			}
			UUID id = online.get(i).getProfile().id();
			String name = online.get(i).getProfile().name();
			avatar(gfx, px + 18, y + 12, 8, id, name);
			gfx.text(this.font, name, px + 32, y + 8, PhoneDraw.INK, false);
			gfx.fill(px + 32, y + rowH - 1, px + SW, y + rowH, PhoneDraw.SEPARATOR);
			hit(px, Math.max(y, top), SW, Math.min(rowH, bottom - Math.max(y, top)), () -> openChat(id, name));
		}
		gfx.disableScissor();
		return false;
	}

	private boolean renderClock(GuiGraphicsExtractor gfx) {
		gfx.fill(px, py, px + SW, py + SH, PhoneDraw.BLACK);
		String time = LocalTime.now().format(CLOCK_FMT);
		float scale = 4.0F;
		int w = (int) (this.font.width(time) * scale);
		bigText(gfx, time, px + (SW - w) / 2, py + 44, scale, PhoneDraw.WHITE);

		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null) {
			AlmanacDate date = AlmanacCalendar.dateAt(mc.level);
			Component season = date.subSeason().displayName(date.season());
			Component day = Component.translatable("gui.lamplight.phone.date_short", date.dayOfMonth(), date.month());
			Component year = Component.translatable("gui.lamplight.phone.year", date.year());
			int y = py + 100;
			gfx.centeredText(this.font, season, px + SW / 2, y, PhoneDraw.WHITE);
			gfx.centeredText(this.font, day, px + SW / 2, y + 12, 0xFFB0B0B8);
			gfx.centeredText(this.font, year, px + SW / 2, y + 24, 0xFFB0B0B8);
		}
		return true;
	}

	private boolean renderSettings(GuiGraphicsExtractor gfx) {
		whitePage(gfx);
		pageHeader(gfx, Component.translatable("gui.lamplight.phone.settings"), false);

		gfx.text(this.font, Component.translatable("gui.lamplight.phone.wallpaper"), px + 8, py + 44, PhoneDraw.GREY, false);
		int thumbW = 27;
		int thumbH = 48;
		for (int i = 0; i < PhoneState.WALLPAPER_FILES.length; i++) {
			int x = px + 5 + i * (thumbW + 4);
			int y = py + 58;
			int index = i;
			if (i == PhoneState.wallpaper()) {
				PhoneDraw.rrect(gfx, x - 2, y - 2, thumbW + 4, thumbH + 4, 4, PhoneDraw.BLUE);
			}
			PhoneDraw.wallpaper(gfx, PhoneDraw.tex("wallpapers/" + PhoneState.WALLPAPER_FILES[i]), x, y, thumbW, thumbH);
			hit(x, y, thumbW, thumbH, () -> PhoneState.setWallpaper(index));
		}

		gfx.text(this.font, Component.translatable("gui.lamplight.phone.case"), px + 8, py + 124, PhoneDraw.GREY, false);
		for (int i = 0; i < PhoneState.CASE_COLORS.length; i++) {
			int cx = px + 17 + i * 24;
			int cy = py + 150;
			int index = i;
			if (i == PhoneState.caseColorIndex()) {
				PhoneDraw.circle(gfx, cx, cy, 12, PhoneDraw.BLUE);
			}
			PhoneDraw.circle(gfx, cx, cy, 10, 0xFFD1D1D6);
			PhoneDraw.circle(gfx, cx, cy, 9, PhoneState.CASE_COLORS[i]);
			hit(cx - 11, cy - 11, 22, 22, () -> PhoneState.setCaseColor(index));
		}
		return false;
	}

	private String clip(String text, int maxWidth) {
		if (this.font.width(text) <= maxWidth) {
			return text;
		}
		String ellipsis = "\u2026";
		return this.font.plainSubstrByWidth(text, maxWidth - this.font.width(ellipsis)) + ellipsis;
	}

	private List<String> wrap(String text, int maxWidth) {
		List<String> lines = new ArrayList<>();
		StringBuilder current = new StringBuilder();
		for (String word : text.split(" ")) {
			while (this.font.width(word) > maxWidth) {
				String head = this.font.plainSubstrByWidth(word, maxWidth);
				if (head.isEmpty()) {
					break;
				}
				if (current.length() > 0) {
					lines.add(current.toString());
					current.setLength(0);
				}
				lines.add(head);
				word = word.substring(head.length());
			}
			String trial = current.length() == 0 ? word : current + " " + word;
			if (this.font.width(trial) <= maxWidth) {
				current.setLength(0);
				current.append(trial);
			} else {
				if (current.length() > 0) {
					lines.add(current.toString());
				}
				current.setLength(0);
				current.append(word);
			}
		}
		if (current.length() > 0 || lines.isEmpty()) {
			lines.add(current.toString());
		}
		return lines;
	}
	
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0) {
			if (super.mouseClicked(event, doubleClick)) {
				return true;
			}
			for (int i = hits.size() - 1; i >= 0; i--) {
				Hit h = hits.get(i);
				if (h.contains(event.x(), event.y())) {
					h.action().run();
					return true;
				}
			}
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		int step = (int) Math.round(scrollY * 12.0);
		if (view == View.CHAT) {
			scroll = Math.max(0, scroll + step);
			return true;
		}
		if (view == View.LIST || view == View.COMPOSE) {
			scroll = Math.max(0, scroll - step);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (view == View.CHAT && (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER)) {
			sendCurrent();
			return true;
		}
		return super.keyPressed(event);
	}
}
