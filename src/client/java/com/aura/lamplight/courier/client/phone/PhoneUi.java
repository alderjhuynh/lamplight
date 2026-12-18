package com.aura.lamplight.courier.client.phone;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

public final class PhoneUi {

	public static final int W = 512;
	public static final int H = 876;

	public enum View { HOME, LIST, CHAT, COMPOSE, CLOCK, SETTINGS, PHONE, CALL, CALL_SETTINGS }

	public record Hit(int x, int y, int w, int h, Runnable action) {
		public boolean contains(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	public record Convo(Object peer, String name, String preview, String when, int unread) {
	}

	public record Msg(String text, boolean sent, boolean pending, String stamp) {
	}

	public record Player(Object id, String name) {
	}

	public enum CallMode { OUTGOING, INCOMING, CONNECTED, ENDED }

	public record CallView(CallMode mode, Object peer, String name, String status, boolean muted, boolean peerMuted,
			String problem) {
	}

	public interface Source {
		String clock();

		String season();

		String date();

		String year();

		boolean online();

		int totalUnread();

		List<Convo> threads();

		List<Msg> messages(Object peer);

		List<Player> onlinePlayers();

		String[] wallpaperNames();

		int[] caseColors();

		String tr(String key);

		boolean voiceAvailable();

		String microphoneName();

		int micGainPercent();

		int callVolumePercent();
	}

	public interface Actions {
		void go(View view);

		void back();

		void openChat(Object peer, String name);

		void send();

		void setWallpaper(int index);

		void setCase(int index);

		void call(Object peer, String name);

		void answer();

		void decline();

		void hangUp();

		void toggleMute();

		void cycleMicrophone();

		void adjustMicGain(int direction);

		void adjustCallVolume(int direction);
	}

	public record State(View view, float scroll, String draft, boolean caret, Object chatPeer, String chatName,
			int wallpaper, int caseIdx, String flash, float pressX, float pressY, CallView call, int micLevel) {
	}

	static final Color BLUE = new Color(0x007AFF);
	static final Color RED = new Color(0xFF3B30);
	static final Color INK = new Color(0x111318);
	static final Color GREY = new Color(0x8E8E93);
	static final Color SEP = new Color(0xE5E5EA);
	static final Color BUBBLE_IN = new Color(0xE9E9EB);
	static final Color GROUPED_BG = new Color(0xF2F2F7);
	static final Color BEZEL = new Color(5, 6, 8);
	private static final int[] AVATARS = {
			0x5E5CE6, 0xFF9F0A, 0x30B0C7, 0xFF375F, 0x34C759, 0xAF52DE };

	private static final String RES = "/assets/lamplight/textures/phone/";
	private final Map<String, BufferedImage> imageCache = new HashMap<>();
	private final Map<String, BufferedImage> tintCache = new HashMap<>();
	private final Map<String, BufferedImage> coverCache = new HashMap<>();
	private final Map<String, BufferedImage> frostCache = new HashMap<>();

	final Font light;
	final Font regular;
	final Font semi;
	final Font bold;

	private final Source src;
	private final Actions act;
	private final List<Hit> hits = new ArrayList<>();

	public PhoneUi(Source src, Actions act) {
		this.src = src;
		this.act = act;
		Font base = loadFont("Inter-Regular.otf", Font.PLAIN);
		this.regular = base;
		this.light = loadFont("Inter-Light.otf", Font.PLAIN);
		this.semi = loadFont("Inter-SemiBold.otf", Font.BOLD);
		this.bold = loadFont("Inter-Bold.otf", Font.BOLD);
	}

	private static Font loadFont(String file, int fallbackStyle) {
		try (InputStream in = PhoneUi.class.getResourceAsStream("/assets/lamplight/fonts/phone/" + file)) {
			if (in != null) {
				return Font.createFont(Font.TRUETYPE_FONT, in);
			}
		} catch (Exception ignored) {
		}
		return new Font(Font.SANS_SERIF, fallbackStyle, 1);
	}

	public List<Hit> hits() {
		return hits;
	}

	public void render(Graphics2D g, State s) {
		hits.clear();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

		boolean dark = switch (s.view()) {
			case HOME, CLOCK, CALL -> true;
			default -> false;
		};
		switch (s.view()) {
			case HOME -> home(g, s);
			case LIST -> list(g, s);
			case CHAT -> chat(g, s);
			case COMPOSE -> compose(g, s);
			case CLOCK -> clock(g, s);
			case SETTINGS -> settings(g, s);
			case PHONE -> phone(g, s);
			case CALL -> call(g, s);
			case CALL_SETTINGS -> callSettings(g, s);
		}
		statusBar(g, dark, s);
		homeBar(g, dark, s.view() != View.HOME);
	}

	private void statusBar(Graphics2D g, boolean dark, State s) {
		Color fg = dark ? Color.WHITE : INK;
		if (s.call() != null && s.call().mode() == CallMode.CONNECTED && s.view() != View.CALL) {
			g.setColor(new Color(0x34C759));
			g.fill(new RoundRectangle2D.Float(24, 16, 108, 36, 36, 36));
			text(g, src.clock(), semi.deriveFont(25f), 46, 44, Color.WHITE);
			hits.add(new Hit(16, 8, 128, 52, () -> act.go(View.CALL)));
		} else {
			text(g, src.clock(), semi.deriveFont(25f), 46, 44, fg);
		}
		g.setColor(Color.BLACK);
		g.fill(new RoundRectangle2D.Float(W / 2f - 62, 16, 124, 36, 36, 36));
		Color dim = withAlpha(fg, src.online() ? 255 : 110);
		int right = W - 40;
		BufferedImage battery = tinted("ui/battery", fg, 44, 22);
		BufferedImage wifi = tinted("ui/wifi", dim, 31, 22);
		BufferedImage signal = tinted("ui/signal", dim, 31, 22);
		g.drawImage(battery, right - 44, 32, null);
		g.drawImage(wifi, right - 44 - 10 - 31, 32, null);
		g.drawImage(signal, right - 44 - 10 - 31 - 10 - 31, 32, null);
	}

	private void homeBar(Graphics2D g, boolean dark, boolean tappable) {
		g.setColor(dark ? new Color(255, 255, 255, 210) : INK);
		g.fill(new RoundRectangle2D.Float(W / 2f - 85, H - 20, 170, 6, 6, 6));
		if (tappable) {
			hits.add(new Hit(W / 2 - 110, H - 46, 220, 46, () -> act.go(View.HOME)));
		}
	}

	private void pageHeader(Graphics2D g, State s, String title, boolean cancelText) {
		g.setColor(Color.WHITE);
		g.fillRect(0, 0, W, 128);
		if (cancelText) {
			String c = src.tr("cancel");
			text(g, c, regular.deriveFont(28f), 28, 108, BLUE);
			hits.add(new Hit(8, 70, 160, 54, act::back));
		} else {
			g.drawImage(tinted("ui/phone/chevron_left", BLUE, 40, 40), 18, 76, null);
			hits.add(new Hit(8, 70, 110, 54, act::back));
		}
		textCentered(g, title, semi.deriveFont(30f), W / 2f, 108, INK);
		g.setColor(SEP);
		g.fillRect(0, 127, W, 1);
	}

	private void home(Graphics2D g, State s) {
		BufferedImage wp = cover(s.wallpaper());
		g.drawImage(wp, 0, 0, null);
		g.setColor(new Color(8, 16, 28, 40));
		g.fillRect(0, 0, W, H);

		int wx = 28, wy = 92, ww = W - 56, wh = 204;
		glass(g, s.wallpaper(), wx, wy, ww, wh, 44, new Color(255, 255, 255, 46));
		text(g, src.clock(), bold.deriveFont(92f), wx + 32, wy + 104, Color.WHITE, true);
		if (src.season() != null) {
			text(g, src.season(), semi.deriveFont(27f), wx + 34, wy + 148, Color.WHITE, true);
			text(g, src.date(), regular.deriveFont(23f), wx + 34, wy + 182, new Color(255, 255, 255, 205), true);
		}
		hits.add(new Hit(wx, wy, ww, wh, () -> act.go(View.CLOCK)));

		int dx = 28, dy = H - 196, dw = W - 56, dh = 150;
		glass(g, s.wallpaper(), dx, dy, dw, dh, 52, new Color(255, 255, 255, 52));
		String[] icons = { "phone", "messages", "clock", "settings" };
		View[] targets = { View.PHONE, View.LIST, View.CLOCK, View.SETTINGS };
		int size = 88;
		int gap = (dw - size * icons.length) / (icons.length + 1);
		for (int i = 0; i < icons.length; i++) {
			int ix = dx + gap + i * (size + gap);
			int iy = dy + (dh - size) / 2;
			boolean down = pressed(s, ix, iy, size, size);
			appIcon(g, icons[i], ix, iy, size, down);
			View t = targets[i];
			hits.add(new Hit(ix - 6, iy - 6, size + 12, size + 12, () -> act.go(t)));
			if (i == 0 && s.call() != null && s.call().mode() != CallMode.ENDED) {
				g.setColor(new Color(0x34C759));
				g.fill(new Ellipse2D.Float(ix + size - 22, iy - 10, 32, 32));
				g.drawImage(tinted("ui/phone/phone_fill", Color.WHITE, 20, 20), ix + size - 16, iy - 4, null);
			}
			if (i == 1 && src.totalUnread() > 0) {
				badge(g, ix + size - 6, iy + 6, src.totalUnread());
			}
		}
	}

	private void appIcon(Graphics2D g, String name, int x, int y, int size, boolean pressed) {
		float sc = pressed ? 0.9f : 1f;
		int sz = Math.round(size * sc);
		int ox = x + (size - sz) / 2, oy = y + (size - sz) / 2;
		g.setColor(new Color(0, 0, 0, 56));
		g.fill(new RoundRectangle2D.Float(ox + 2, oy + 7, sz, sz, sz * 0.23f, sz * 0.23f));
		BufferedImage icon = image("icons/" + name);
		Shape old = g.getClip();
		g.clip(new RoundRectangle2D.Float(ox, oy, sz, sz, sz * 0.23f, sz * 0.23f));
		if (icon != null) {
			g.drawImage(icon, ox, oy, sz, sz, null);
		}
		g.setClip(old);
	}

	private void badge(Graphics2D g, int cx, int cy, int count) {
		String label = count > 9 ? "9+" : Integer.toString(count);
		int w = Math.max(36, label.length() * 18 + 16);
		g.setColor(new Color(0, 0, 0, 50));
		g.fill(new RoundRectangle2D.Float(cx - w / 2f, cy - 18 + 3, w, 36, 36, 36));
		g.setColor(RED);
		g.fill(new RoundRectangle2D.Float(cx - w / 2f, cy - 18, w, 36, 36, 36));
		textCentered(g, label, semi.deriveFont(22f), cx, cy + 8, Color.WHITE);
	}

	private static final int ROW_H = 118;

	private void list(Graphics2D g, State s) {
		g.setColor(Color.WHITE);
		g.fillRect(0, 0, W, H);
		text(g, src.tr("messages"), bold.deriveFont(46f), 30, 126, INK);
		g.drawImage(tinted("ui/phone/square_pencil", BLUE, 46, 46), W - 76, 84, null);
		hits.add(new Hit(W - 96, 70, 80, 72, () -> act.go(View.COMPOSE)));
		g.setColor(SEP);
		g.fillRect(0, 152, W, 1);

		if (!src.online()) {
			centeredNote(g, src.tr("no_service"), src.tr("no_service_hint"));
			return;
		}
		List<Convo> threads = src.threads();
		if (threads.isEmpty()) {
			centeredNote(g, src.tr("no_chats"), src.tr("no_chats_hint"));
			return;
		}
		int top = 153, bottom = H - 36;
		Shape old = g.getClip();
		g.clipRect(0, top, W, bottom - top);
		for (int i = 0; i < threads.size(); i++) {
			Convo t = threads.get(i);
			int y = top + i * ROW_H - Math.round(s.scroll());
			if (y + ROW_H < top || y > bottom) {
				continue;
			}
			if (pressed(s, 0, y, W, ROW_H)) {
				g.setColor(new Color(0xE5E5EA));
				g.fillRect(0, y, W, ROW_H);
			}
			avatar(g, 30 + 38, y + ROW_H / 2, 38, t.peer(), t.name());
			text(g, t.name(), semi.deriveFont(29f), 118, y + 48, INK);
			text(g, ellipsize(t.preview(), regular.deriveFont(25f), W - 118 - 60), regular.deriveFont(25f), 118, y + 86,
					GREY);
			textRight(g, t.when(), regular.deriveFont(22f), W - 28, y + 46, GREY);
			if (t.unread() > 0) {
				g.setColor(BLUE);
				g.fill(new Ellipse2D.Float(W - 28 - 20, y + 66, 20, 20));
			}
			g.setColor(SEP);
			g.fillRect(118, y + ROW_H - 1, W - 118, 1);
			Object peer = t.peer();
			String name = t.name();
			int hy = Math.max(y, top);
			hits.add(new Hit(0, hy, W, Math.min(ROW_H, bottom - hy), () -> act.openChat(peer, name)));
		}
		g.setClip(old);
	}

	public static int listMaxScroll(int rows, int rowH) {
		return Math.max(0, rows * rowH - (H - 36 - 153));
	}

	public static int threadRowHeight() {
		return ROW_H;
	}

	private void centeredNote(Graphics2D g, String title, String hint) {
		int y = H / 2 - 50;
		textCentered(g, title, semi.deriveFont(32f), W / 2f, y, INK);
		List<String> lines = wrap(hint, regular.deriveFont(25f), W - 120);
		for (int i = 0; i < lines.size(); i++) {
			textCentered(g, lines.get(i), regular.deriveFont(25f), W / 2f, y + 46 + i * 36, GREY);
		}
	}

	private void avatar(Graphics2D g, int cx, int cy, int r, Object id, String name) {
		Color c = new Color(AVATARS[Math.floorMod(id == null ? 0 : id.hashCode(), AVATARS.length)]);
		g.setPaint(new java.awt.GradientPaint(cx, cy - r, c.brighter(), cx, cy + r, c.darker()));
		g.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
		String initial = name == null || name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
		textCentered(g, initial, semi.deriveFont(r * 0.95f), cx, cy + r * 0.33f, Color.WHITE);
	}

	private static final int CHAT_TOP = 128;
	private static final int INPUT_TOP = H - 118;

	private record Laid(Msg m, List<String> lines, int w, int h) {
	}

	private List<Laid> layout(List<Msg> msgs) {
		Font f = regular.deriveFont(27f);
		FontMetrics fm = metrics(f);
		List<Laid> out = new ArrayList<>();
		for (Msg m : msgs) {
			List<String> lines = wrap(m.text(), f, 320);
			int widest = 0;
			for (String l : lines) {
				widest = Math.max(widest, fm.stringWidth(l));
			}
			out.add(new Laid(m, lines, widest + 44, lines.size() * 36 + 24));
		}
		return out;
	}

	public int chatTotalHeight(Object peer) {
		int total = 16;
		for (Laid l : layout(src.messages(peer))) {
			total += l.h() + 8 + (l.m().stamp() != null ? 44 : 0);
		}
		return total;
	}

	public static int chatViewHeight() {
		return INPUT_TOP - CHAT_TOP;
	}

	private void chat(Graphics2D g, State s) {
		g.setColor(Color.WHITE);
		g.fillRect(0, 0, W, H);

		List<Laid> items = layout(src.messages(s.chatPeer()));
		int total = 16;
		for (Laid l : items) {
			total += l.h() + 8 + (l.m().stamp() != null ? 44 : 0);
		}
		int viewH = INPUT_TOP - CHAT_TOP;
		float scroll = Math.max(0, Math.min(s.scroll(), Math.max(0, total - viewH)));

		Shape old = g.getClip();
		g.clipRect(0, CHAT_TOP, W, viewH);
		float y = INPUT_TOP - total + scroll + 8;
		Font f = regular.deriveFont(27f);
		for (Laid l : items) {
			Msg m = l.m();
			if (m.stamp() != null) {
				textCentered(g, m.stamp(), semi.deriveFont(20f), W / 2f, y + 26, GREY);
				y += 44;
			}
			float x = m.sent() ? W - 22 - l.w() : 22;
			if (y + l.h() >= CHAT_TOP && y <= INPUT_TOP) {
				Color fill = m.sent() ? (m.pending() ? new Color(0, 122, 255, 140) : BLUE) : BUBBLE_IN;
				g.setColor(fill);
				g.fill(new RoundRectangle2D.Float(x, y, l.w(), l.h(), 36, 36));
				Color ink = m.sent() ? Color.WHITE : INK;
				for (int i = 0; i < l.lines().size(); i++) {
					text(g, l.lines().get(i), f, x + 22, y + 12 + 27 + i * 36, ink);
				}
			}
			y += l.h() + 8;
		}
		g.setClip(old);

		pageHeader(g, s, s.chatName(), false);

		g.setColor(Color.WHITE);
		g.fillRect(0, INPUT_TOP - 1, W, H - INPUT_TOP + 1);
		g.setColor(SEP);
		g.fillRect(0, INPUT_TOP - 1, W, 1);
		int fx = 20, fy = INPUT_TOP + 14, fw = W - 40 - 66, fh = 64;
		g.setColor(new Color(0xF2F2F7));
		g.fill(new RoundRectangle2D.Float(fx, fy, fw, fh, fh, fh));
		g.setColor(new Color(0xD1D1D6));
		g.setStroke(new java.awt.BasicStroke(1.5f));
		g.draw(new RoundRectangle2D.Float(fx + .75f, fy + .75f, fw - 1.5f, fh - 1.5f, fh, fh));
		Font inf = regular.deriveFont(27f);
		if (s.draft().isEmpty()) {
			text(g, src.tr("message_hint"), inf, fx + 26, fy + 41, new Color(0xA0A0A6));
			if (s.caret()) {
				g.setColor(BLUE);
				g.fillRect(fx + 22, fy + 16, 2, 32);
			}
		} else {
			String shown = tail(s.draft(), inf, fw - 52);
			text(g, shown, inf, fx + 26, fy + 41, INK);
			if (s.caret()) {
				int cx = fx + 26 + metrics(inf).stringWidth(shown) + 2;
				g.setColor(BLUE);
				g.fillRect(cx, fy + 16, 2, 32);
			}
		}
		int cx = W - 20 - 30, cy = fy + fh / 2;
		boolean canSend = !s.draft().isBlank();
		g.setColor(canSend ? BLUE : new Color(0xC7C7CC));
		g.fill(new Ellipse2D.Float(cx - 30, cy - 30, 60, 60));
		g.drawImage(tinted("ui/phone/arrow_up", Color.WHITE, 34, 34), cx - 17, cy - 17, null);
		hits.add(new Hit(cx - 36, cy - 36, 72, 72, act::send));

		if (s.flash() != null) {
			Font ff = semi.deriveFont(23f);
			int fwid = metrics(ff).stringWidth(s.flash()) + 44;
			g.setColor(RED);
			g.fill(new RoundRectangle2D.Float((W - fwid) / 2f, CHAT_TOP + 14, fwid, 46, 46, 46));
			textCentered(g, s.flash(), ff, W / 2f, CHAT_TOP + 45, Color.WHITE);
		}
	}

	private static final int PLAYER_ROW = 96;

	private void compose(Graphics2D g, State s) {
		g.setColor(Color.WHITE);
		g.fillRect(0, 0, W, H);
		List<Player> online = src.onlinePlayers();
		if (online.isEmpty()) {
			textCentered(g, src.tr("nobody_online"), regular.deriveFont(27f), W / 2f, H / 2f, GREY);
		}
		int top = 128, bottom = H - 36;
		Shape old = g.getClip();
		g.clipRect(0, top, W, bottom - top);
		for (int i = 0; i < online.size(); i++) {
			Player p = online.get(i);
			int y = top + i * PLAYER_ROW - Math.round(s.scroll());
			if (y + PLAYER_ROW < top || y > bottom) {
				continue;
			}
			if (pressed(s, 0, y, W, PLAYER_ROW)) {
				g.setColor(new Color(0xE5E5EA));
				g.fillRect(0, y, W, PLAYER_ROW);
			}
			avatar(g, 26 + 30, y + PLAYER_ROW / 2, 30, p.id(), p.name());
			text(g, p.name(), regular.deriveFont(29f), 104, y + PLAYER_ROW / 2 + 10, INK);
			g.setColor(SEP);
			g.fillRect(104, y + PLAYER_ROW - 1, W - 104, 1);
			Object id = p.id();
			String name = p.name();
			int hy = Math.max(y, top);
			hits.add(new Hit(0, hy, W, Math.min(PLAYER_ROW, bottom - hy), () -> act.openChat(id, name)));
		}
		g.setClip(old);
		pageHeader(g, s, src.tr("new_message"), true);
	}

	public static int composeMaxScroll(int rows) {
		return Math.max(0, rows * PLAYER_ROW - (H - 36 - 128));
	}

	private void clock(Graphics2D g, State s) {
		g.setPaint(new java.awt.GradientPaint(0, 0, new Color(0x0B0D14), 0, H, new Color(0x000000)));
		g.fillRect(0, 0, W, H);
		textCentered(g, src.clock(), light.deriveFont(168f), W / 2f, 330, Color.WHITE);
		if (src.season() != null) {
			textCentered(g, src.season(), semi.deriveFont(34f), W / 2f, 420, Color.WHITE);
			textCentered(g, src.date(), regular.deriveFont(27f), W / 2f, 466, new Color(0xB0B0B8));
			textCentered(g, src.year(), regular.deriveFont(27f), W / 2f, 506, new Color(0xB0B0B8));
		}
	}

	private void settings(Graphics2D g, State s) {
		g.setColor(GROUPED_BG);
		g.fillRect(0, 0, W, H);
		text(g, src.tr("wallpaper").toUpperCase(), regular.deriveFont(21f), 52, 190, GREY);
		int cardX = 28, cardW = W - 56;
		g.setColor(Color.WHITE);
		g.fill(new RoundRectangle2D.Float(cardX, 208, cardW, 244, 32, 32));
		String[] wps = src.wallpaperNames();
		int n = wps.length;
		int pad = 22;
		int tw = (cardW - pad * (n + 1)) / n;
		int th = 168;
		for (int i = 0; i < n; i++) {
			int x = cardX + pad + i * (tw + pad);
			int y = 208 + 38;
			boolean sel = i == s.wallpaper();
			BufferedImage thumb = cover(i);
			Shape old = g.getClip();
			g.clip(new RoundRectangle2D.Float(x, y, tw, th, 18, 18));
			g.drawImage(thumb, x, y, tw, th, null);
			g.setClip(old);
			if (sel) {
				g.setColor(BLUE);
				g.setStroke(new java.awt.BasicStroke(5f));
				g.draw(new RoundRectangle2D.Float(x - 4, y - 4, tw + 8, th + 8, 22, 22));
				g.fill(new Ellipse2D.Float(x + tw / 2f - 17, y + th + 14, 34, 34));
				g.drawImage(tinted("ui/phone/checkmark_circle", Color.WHITE, 34, 34), x + tw / 2 - 17, y + th + 14, null);
			}
			int idx = i;
			hits.add(new Hit(x - 6, y - 6, tw + 12, th + 12, () -> act.setWallpaper(idx)));
		}

		text(g, src.tr("case").toUpperCase(), regular.deriveFont(21f), 52, 506, GREY);
		g.setColor(Color.WHITE);
		g.fill(new RoundRectangle2D.Float(cardX, 524, cardW, 130, 32, 32));
		int[] cases = src.caseColors();
		int cn = cases.length;
		int slot = cardW / cn;
		for (int i = 0; i < cn; i++) {
			int cx = cardX + slot * i + slot / 2;
			int cy = 524 + 65;
			if (i == s.caseIdx()) {
				g.setColor(BLUE);
				g.fill(new Ellipse2D.Float(cx - 41, cy - 41, 82, 82));
				g.setColor(Color.WHITE);
				g.fill(new Ellipse2D.Float(cx - 37, cy - 37, 74, 74));
			}
			g.setColor(new Color(0xD1D1D6));
			g.fill(new Ellipse2D.Float(cx - 33, cy - 33, 66, 66));
			g.setColor(new Color(cases[i] | 0xFF000000, true));
			g.fill(new Ellipse2D.Float(cx - 31, cy - 31, 62, 62));
			int idx = i;
			hits.add(new Hit(cx - 42, cy - 42, 84, 84, () -> act.setCase(idx)));
		}
		pageHeader(g, s, src.tr("settings"), false);
	}

	private static final Color GREEN = new Color(0x34C759);

	private static final int PHONE_LIST_TOP = 153;

	public static int phoneMaxScroll(int rows) {
		return Math.max(0, rows * PLAYER_ROW - (H - 36 - PHONE_LIST_TOP));
	}

	private void phone(Graphics2D g, State s) {
		g.setColor(Color.WHITE);
		g.fillRect(0, 0, W, H);
		text(g, src.tr("phone"), bold.deriveFont(46f), 30, 126, INK);
		g.drawImage(tinted("ui/phone/slider_horizontal", BLUE, 46, 46), W - 76, 84, null);
		hits.add(new Hit(W - 96, 70, 80, 72, () -> act.go(View.CALL_SETTINGS)));
		g.setColor(SEP);
		g.fillRect(0, PHONE_LIST_TOP - 1, W, 1);

		if (!src.voiceAvailable()) {
			centeredNote(g, src.tr("no_service"), src.tr("no_service_hint"));
			return;
		}
		List<Player> online = src.onlinePlayers();
		if (online.isEmpty()) {
			centeredNote(g, src.tr("nobody_online"), src.tr("nobody_online_call_hint"));
			return;
		}
		int top = PHONE_LIST_TOP, bottom = H - 36;
		Shape old = g.getClip();
		g.clipRect(0, top, W, bottom - top);
		for (int i = 0; i < online.size(); i++) {
			Player p = online.get(i);
			int y = top + i * PLAYER_ROW - Math.round(s.scroll());
			if (y + PLAYER_ROW < top || y > bottom) {
				continue;
			}
			avatar(g, 26 + 30, y + PLAYER_ROW / 2, 30, p.id(), p.name());
			text(g, ellipsize(p.name(), regular.deriveFont(29f), W - 104 - 120), regular.deriveFont(29f), 104,
					y + PLAYER_ROW / 2 + 10, INK);
			g.setColor(SEP);
			g.fillRect(104, y + PLAYER_ROW - 1, W - 104, 1);

			int cx = W - 28 - 32, cy = y + PLAYER_ROW / 2;
			boolean down = pressed(s, cx - 40, cy - 40, 80, 80);
			int r = down ? 29 : 32;
			g.setColor(GREEN);
			g.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
			g.drawImage(tinted("ui/phone/phone_fill", Color.WHITE, 34, 34), cx - 17, cy - 17, null);
			int hy = Math.max(cy - 40, top), hb = Math.min(cy + 40, bottom);
			if (hb > hy) {
				Object id = p.id();
				String name = p.name();
				hits.add(new Hit(cx - 40, hy, 80, hb - hy, () -> act.call(id, name)));
			}
		}
		g.setClip(old);
	}

	private void call(Graphics2D g, State s) {
		g.drawImage(frost(s.wallpaper()), 0, 0, null);
		g.setColor(new Color(6, 8, 14, 170));
		g.fillRect(0, 0, W, H);
		CallView c = s.call();
		if (c == null) {
			return;
		}
		avatar(g, W / 2, 270, 92, c.peer(), c.name());
		Font nameFont = semi.deriveFont(48f);
		textCentered(g, ellipsize(c.name(), nameFont, W - 80), nameFont, W / 2f, 432, Color.WHITE);
		textCentered(g, c.status(), regular.deriveFont(29f), W / 2f, 480,
				new Color(255, 255, 255, c.mode() == CallMode.ENDED ? 150 : 205));

		int noteY = 548;
		if (c.problem() != null && !c.problem().isEmpty()) {
			Font pf = semi.deriveFont(22f);
			textCentered(g, ellipsize(c.problem(), pf, W - 60), pf, W / 2f, noteY, new Color(0xFF9F0A));
			noteY += 52;
		}
		if (c.mode() == CallMode.CONNECTED && c.peerMuted()) {
			Font f = regular.deriveFont(23f);
			String label = src.tr("call_peer_muted");
			int w = metrics(f).stringWidth(label) + 44 + 34;
			g.setColor(new Color(255, 255, 255, 36));
			g.fill(new RoundRectangle2D.Float((W - w) / 2f, noteY - 30, w, 46, 46, 46));
			g.drawImage(tinted("ui/phone/mic_slash_fill", Color.WHITE, 26, 26), (W - w) / 2 + 18, noteY - 20, null);
			text(g, label, f, (W - w) / 2f + 18 + 26 + 10, noteY + 3, Color.WHITE);
		}

		int cy = H - 190;
		Color red = new Color(0xFF3B30);
		switch (c.mode()) {
			case INCOMING -> {
				roundButton(g, s, W / 2 - 120, cy, red, "ui/phone/phone_down_fill", Color.WHITE, src.tr("decline"),
						act::decline);
				roundButton(g, s, W / 2 + 120, cy, GREEN, "ui/phone/phone_fill", Color.WHITE, src.tr("accept"), act::answer);
			}
			case OUTGOING -> roundButton(g, s, W / 2, cy, red, "ui/phone/phone_down_fill", Color.WHITE,
					src.tr("end_call"), act::hangUp);
			case CONNECTED -> {
				if (c.muted()) {
					roundButton(g, s, W / 2 - 120, cy, Color.WHITE, "ui/phone/mic_slash_fill", INK, src.tr("unmute"),
							act::toggleMute);
				} else {
					roundButton(g, s, W / 2 - 120, cy, new Color(255, 255, 255, 46), "ui/phone/mic_fill", Color.WHITE,
							src.tr("mute"), act::toggleMute);
				}
				roundButton(g, s, W / 2 + 120, cy, red, "ui/phone/phone_down_fill", Color.WHITE, src.tr("end_call"),
						act::hangUp);
			}
			case ENDED -> {
			}
		}
	}

	private void roundButton(Graphics2D g, State s, int cx, int cy, Color bg, String icon, Color tint, String label,
			Runnable action) {
		int r = 58;
		boolean down = pressed(s, cx - r, cy - r, r * 2, r * 2);
		int rr = down ? Math.round(r * 0.92f) : r;
		g.setColor(bg);
		g.fill(new Ellipse2D.Float(cx - rr, cy - rr, rr * 2, rr * 2));
		int ic = Math.round(rr * 0.9f);
		g.drawImage(tinted(icon, tint, ic, ic), cx - ic / 2, cy - ic / 2, null);
		textCentered(g, label, regular.deriveFont(23f), cx, cy + r + 40, new Color(255, 255, 255, 215));
		hits.add(new Hit(cx - r, cy - r, r * 2, r * 2 + 56, action));
	}

	private void callSettings(Graphics2D g, State s) {
		g.setColor(GROUPED_BG);
		g.fillRect(0, 0, W, H);
		int cardX = 28, cardW = W - 56;

		sectionLabel(g, src.tr("microphone"), 190);
		card(g, cardX, 208, cardW, 96);
		Font value = regular.deriveFont(28f);
		text(g, ellipsize(src.microphoneName(), value, cardW - 130), value, cardX + 28, 208 + 58, INK);
		g.drawImage(tinted("ui/phone/chevron_right", GREY, 36, 36), cardX + cardW - 64, 208 + 30, null);
		hits.add(new Hit(cardX, 208, cardW, 96, act::cycleMicrophone));

		stepper(g, src.tr("mic_gain"), 358, src.micGainPercent(), act::adjustMicGain);
		stepper(g, src.tr("call_volume"), 526, src.callVolumePercent(), act::adjustCallVolume);

		sectionLabel(g, src.tr("input_level"), 694);
		card(g, cardX, 712, cardW, 72);
		if (s.call() != null) {
			textCentered(g, src.tr("meter_in_call"), regular.deriveFont(24f), W / 2f, 712 + 44, GREY);
		} else {
			int bx = cardX + 28, bw = cardW - 56, by = 712 + 30;
			g.setColor(new Color(0xE5E5EA));
			g.fill(new RoundRectangle2D.Float(bx, by, bw, 12, 12, 12));
			int level = Math.max(0, Math.min(100, s.micLevel()));
			if (level > 0) {
				g.setColor(level > 85 ? RED : level > 60 ? new Color(0xFF9F0A) : GREEN);
				g.fill(new RoundRectangle2D.Float(bx, by, Math.max(12f, bw * level / 100f), 12, 12, 12));
			}
		}
		pageHeader(g, s, src.tr("call_settings"), false);
	}

	private void sectionLabel(Graphics2D g, String label, int baseline) {
		text(g, label.toUpperCase(), regular.deriveFont(21f), 52, baseline, GREY);
	}

	private void card(Graphics2D g, int x, int y, int w, int h) {
		g.setColor(Color.WHITE);
		g.fill(new RoundRectangle2D.Float(x, y, w, h, 32, 32));
	}

	private void stepper(Graphics2D g, String label, int labelY, int percent, java.util.function.IntConsumer change) {
		int cardX = 28, cardW = W - 56, y = labelY + 18, h = 96;
		sectionLabel(g, label, labelY);
		card(g, cardX, y, cardW, h);
		int cy = y + h / 2;
		int minusX = cardX + 58, plusX = cardX + cardW - 58;
		g.setColor(new Color(0xE9E9EB));
		g.fill(new Ellipse2D.Float(minusX - 30, cy - 30, 60, 60));
		g.fill(new Ellipse2D.Float(plusX - 30, cy - 30, 60, 60));
		g.setColor(BLUE);
		g.fill(new RoundRectangle2D.Float(minusX - 12, cy - 2, 24, 4, 4, 4));
		g.drawImage(tinted("ui/phone/plus", BLUE, 30, 30), plusX - 15, cy - 15, null);
		textCentered(g, percent + "%", semi.deriveFont(32f), W / 2f, cy + 11, INK);
		hits.add(new Hit(minusX - 40, y, 80, h, () -> change.accept(-1)));
		hits.add(new Hit(plusX - 40, y, 80, h, () -> change.accept(1)));
	}

	private boolean pressed(State s, int x, int y, int w, int h) {
		return s.pressX() >= x && s.pressX() < x + w && s.pressY() >= y && s.pressY() < y + h;
	}

	private void glass(Graphics2D g, int wallpaper, int x, int y, int w, int h, int r, Color tint) {
		Shape rr = new RoundRectangle2D.Float(x, y, w, h, r, r);
		Shape old = g.getClip();
		g.clip(rr);
		g.drawImage(frost(wallpaper), 0, 0, null);
		g.setColor(tint);
		g.fill(rr);
		g.setClip(old);
		g.setColor(new Color(255, 255, 255, 60));
		g.setStroke(new java.awt.BasicStroke(1.5f));
		g.draw(new RoundRectangle2D.Float(x + .75f, y + .75f, w - 1.5f, h - 1.5f, r, r));
	}

	private BufferedImage cover(int index) {
		String name = wallpaperName(index);
		return coverCache.computeIfAbsent(name, k -> {
			BufferedImage raw = image("wallpapers/" + k);
			BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = out.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
			if (raw == null) {
				g.setPaint(new java.awt.GradientPaint(0, 0, new Color(0x1B2A49), 0, H, new Color(0x0A0F1E)));
				g.fillRect(0, 0, W, H);
			} else {
				double sc = Math.max((double) W / raw.getWidth(), (double) H / raw.getHeight());
				int dw = (int) Math.ceil(raw.getWidth() * sc), dh = (int) Math.ceil(raw.getHeight() * sc);
				g.drawImage(raw, (W - dw) / 2, (H - dh) / 2, dw, dh, null);
			}
			g.dispose();
			return out;
		});
	}

	private BufferedImage frost(int index) {
		String name = wallpaperName(index);
		return frostCache.computeIfAbsent(name, k -> {
			BufferedImage base = cover(index);
			BufferedImage small = new BufferedImage(W / 12, H / 12, BufferedImage.TYPE_INT_ARGB);
			Graphics2D sg = small.createGraphics();
			sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			sg.drawImage(base, 0, 0, small.getWidth(), small.getHeight(), null);
			sg.dispose();
			BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = out.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			g.drawImage(small, 0, 0, W, H, null);
			g.dispose();
			return out;
		});
	}

	private String wallpaperName(int index) {
		String[] names = src.wallpaperNames();
		return names[Math.floorMod(index, names.length)];
	}

	BufferedImage image(String path) {
		return imageCache.computeIfAbsent(path, p -> {
			try (InputStream in = PhoneUi.class.getResourceAsStream(RES + p + ".png")) {
				return in == null ? null : ImageIO.read(in);
			} catch (Exception e) {
				return null;
			}
		});
	}

	private BufferedImage tinted(String path, Color tint, int w, int h) {
		String key = path + "|" + tint.getRGB() + "|" + w + "x" + h;
		return tintCache.computeIfAbsent(key, k -> {
			BufferedImage src = image(path);
			BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = out.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
			if (src != null) {
				g.drawImage(src, 0, 0, w, h, null);
			}
			g.setComposite(AlphaComposite.SrcIn);
			g.setColor(tint);
			g.fillRect(0, 0, w, h);
			g.dispose();
			return out;
		});
	}

	private static Color withAlpha(Color c, int a) {
		return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
	}

	private static final BufferedImage SCRATCH = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);

	FontMetrics metrics(Font f) {
		Graphics2D g = SCRATCH.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		FontMetrics fm = g.getFontMetrics(f);
		g.dispose();
		return fm;
	}

	private void text(Graphics2D g, String s, Font f, float x, float baseline, Color c) {
		text(g, s, f, x, baseline, c, false);
	}

	private void text(Graphics2D g, String s, Font f, float x, float baseline, Color c, boolean shadow) {
		g.setFont(f);
		if (shadow) {
			g.setColor(new Color(0, 0, 0, 70));
			g.drawString(s, x + 1.5f, baseline + 2.5f);
		}
		g.setColor(c);
		g.drawString(s, x, baseline);
	}

	private void textCentered(Graphics2D g, String s, Font f, float cx, float baseline, Color c) {
		float w = metrics(f).stringWidth(s);
		text(g, s, f, cx - w / 2f, baseline, c);
	}

	private void textRight(Graphics2D g, String s, Font f, float right, float baseline, Color c) {
		float w = metrics(f).stringWidth(s);
		text(g, s, f, right - w, baseline, c);
	}

	private String ellipsize(String s, Font f, int maxW) {
		FontMetrics fm = metrics(f);
		if (fm.stringWidth(s) <= maxW) {
			return s;
		}
		int end = s.length();
		while (end > 0 && fm.stringWidth(s.substring(0, end) + "\u2026") > maxW) {
			end--;
		}
		return s.substring(0, end) + "\u2026";
	}

	private String tail(String s, Font f, int maxW) {
		FontMetrics fm = metrics(f);
		int start = 0;
		while (start < s.length() && fm.stringWidth(s.substring(start)) > maxW) {
			start++;
		}
		return s.substring(start);
	}

	List<String> wrap(String text, Font f, int maxW) {
		FontMetrics fm = metrics(f);
		List<String> lines = new ArrayList<>();
		for (String para : text.split("\n", -1)) {
			StringBuilder cur = new StringBuilder();
			for (String word : para.split(" ", -1)) {
				while (fm.stringWidth(word) > maxW) {
					int cut = word.length();
					while (cut > 1 && fm.stringWidth(word.substring(0, cut)) > maxW) {
						cut--;
					}
					if (cur.length() > 0) {
						lines.add(cur.toString());
						cur.setLength(0);
					}
					lines.add(word.substring(0, cut));
					word = word.substring(cut);
				}
				String trial = cur.length() == 0 ? word : cur + " " + word;
				if (fm.stringWidth(trial) <= maxW) {
					cur.setLength(0);
					cur.append(trial);
				} else {
					lines.add(cur.toString());
					cur.setLength(0);
					cur.append(word);
				}
			}
			lines.add(cur.toString());
		}
		return lines;
	}
}
