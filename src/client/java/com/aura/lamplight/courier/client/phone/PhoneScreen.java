package com.aura.lamplight.courier.client.phone;

import com.aura.lamplight.almanac.AlmanacCalendar;
import com.aura.lamplight.almanac.AlmanacDate;
import com.aura.lamplight.courier.CourierMessage;
import com.aura.lamplight.courier.CourierRules;
import com.aura.lamplight.courier.SendResultPayload;
import com.aura.lamplight.courier.client.ClientMailbox;
import com.aura.lamplight.courier.client.phone.PhoneCanvas.Transition;
import com.aura.lamplight.courier.client.phone.PhoneUi.View;
import com.aura.lamplight.courier.client.voice.ClientCalls;
import com.aura.lamplight.courier.client.voice.Microphone;
import com.aura.lamplight.picturesque.tpcam.api.client.Perspective;
import com.aura.lamplight.picturesque.tpcam.client.Tpcam;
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
import java.util.Objects;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.joml.Vector2f;
import org.lwjgl.glfw.GLFW;

public class PhoneScreen extends Screen {

	private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("H:mm", Locale.ROOT);
	private static final DateTimeFormatter STAMP_FMT = DateTimeFormatter.ofPattern("MMM d, H:mm", Locale.ROOT);
	private static final DateTimeFormatter SHORT_FMT = DateTimeFormatter.ofPattern("MMM d", Locale.ROOT);
	private static final long STAMP_GAP_MILLIS = 15L * 60L * 1000L;
	private static final int MAX_SHOWN_MESSAGES = 200;
	private static final float DRAG_THRESHOLD = 14.0F;

	private static final class Spring {
		float x;
		float v;
		float target;

		void update(float dt, float response, float damping) {
			float omega = (float) (Math.PI * 2.0 / response);
			float k = omega * omega;
			float c = 2.0F * damping * omega;
			int steps = dt > 0.018F ? 2 : 1;
			float h = dt / steps;
			for (int i = 0; i < steps; i++) {
				v += (k * (target - x) - c * v) * h;
				x += v * h;
			}
			if (Math.abs(target - x) < 0.001F && Math.abs(v) < 0.01F) {
				x = target;
				v = 0.0F;
			}
		}

		boolean settled() {
			return x == target && v == 0.0F;
		}
	}

	private View view = View.HOME;
	private UUID chatPeer;
	private String chatName = "";
	private String draft = "";
	private float scroll;
	private float scrollTarget;

	private Component flash;
	private long flashUntil;

	private float open;
	private boolean closing;
	private final Spring trans = new Spring();
	private Transition kind = Transition.NONE;
	private PhoneUi.State before;
	private float tiltYaw;
	private float tiltPitch;
	private long lastNanos = System.nanoTime();

	private final Actions actions = new Actions();
	private final Data data = new Data();
	private final PhoneUi ui = new PhoneUi(data, actions);
	private final PhoneCanvas canvas = new PhoneCanvas(ui);
	private List<PhoneUi.Hit> hits = List.of();
	private boolean dirty = true;
	private int lastSignature;

	private boolean pressing;
	private boolean dragging;
	private PhoneUi.Hit pressedHit;
	private float pressX;
	private float pressY;
	private float pressScroll;

	private boolean listening;
	private boolean wasInCall;
	private boolean perspectiveSaved;
	private Perspective perspectiveBeforePhone;

	private final ClientMailbox.Listener listener = new ClientMailbox.Listener() {
		@Override
		public void onMessage(CourierMessage message) {
			dirty = true;
			if (view == View.CHAT && chatPeer != null && message.peerOf(selfId()).equals(chatPeer)) {
				scrollTarget = 0.0F;
				PhoneState.markRead(chatPeer);
			}
		}

		@Override
		public void onSendResult(UUID clientId, SendResultPayload.Result result) {
			dirty = true;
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
		PhoneGpu.ensure(Minecraft.getInstance());
		if (!perspectiveSaved) {
			perspectiveSaved = true;
			Tpcam tpcam = Tpcam.getInstance();
			Perspective current = Perspective.current();
			perspectiveBeforePhone = current == Perspective.FIRST_PERSON && tpcam.isTemporaryFirstPerson()
					? Perspective.SHOULDER_SURFING : current;
			if (tpcam.isTemporaryFirstPerson()) {
				tpcam.clearTemporaryFirstPerson();
			}
			if (current != Perspective.FIRST_PERSON) {
				tpcam.changePerspective(Perspective.FIRST_PERSON, false);
			}
		}
		if (ClientCalls.isActive() && view == View.HOME) {
			view = View.CALL;
			wasInCall = true;
		}
		if (!listening) {
			ClientMailbox.addListener(listener);
			listening = true;
		}
		dirty = true;
	}

	@Override
	public void removed() {
		Microphone.stopMeter();
		if (listening) {
			ClientMailbox.removeListener(listener);
			listening = false;
		}
		if (view == View.CHAT && chatPeer != null) {
			PhoneState.markRead(chatPeer);
		}
		if (perspectiveSaved) {
			perspectiveSaved = false;
			Perspective restore = perspectiveBeforePhone;
			perspectiveBeforePhone = null;
			if (restore != null && Perspective.current() != restore) {
				Tpcam.getInstance().changePerspective(restore, false);
			}
		}
		super.removed();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		closing = true;
	}

	public float easedOpen() {
		float t = Mth.clamp(open, 0.0F, 1.0F);
		float inv = 1.0F - t;
		return 1.0F - inv * inv * inv;
	}

	public float tiltYaw() {
		return tiltYaw;
	}

	public float tiltPitch() {
		return tiltPitch;
	}

	public int caseColor() {
		return PhoneState.CASE_COLORS[PhoneState.caseColorIndex()];
	}

	private UUID selfId() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null ? mc.player.getUUID() : new UUID(0L, 0L);
	}

	private void flash(Component message) {
		this.flash = message;
		this.flashUntil = System.currentTimeMillis() + 3000L;
		dirty = true;
	}

	private void go(View requested, Transition how) {
		View next = requested == View.PHONE && ClientCalls.isActive() ? View.CALL : requested;
		if (next == view) {
			return;
		}
		if (view == View.CALL_SETTINGS) {
			Microphone.stopMeter();
		}
		if (next == View.CALL_SETTINGS && !ClientCalls.isBusy()) {
			Microphone.startMeter(PhoneState.microphone(), PhoneState::micGain);
		}
		if (view == View.CHAT && chatPeer != null) {
			PhoneState.markRead(chatPeer);
		}
		before = snapshot();
		view = next;
		scroll = 0.0F;
		scrollTarget = 0.0F;
		kind = how;
		trans.x = 0.0F;
		trans.v = 0.0F;
		trans.target = 1.0F;
		if (next == View.CHAT && chatPeer != null) {
			PhoneState.markRead(chatPeer);
		}
		dirty = true;
	}

	private Transition forward(View next) {
		return view == View.HOME ? Transition.OPEN : Transition.PUSH;
	}

	private void goHome() {
		go(View.HOME, view == View.HOME ? Transition.NONE : Transition.CLOSE);
	}

	private void back() {
		switch (view) {
			case CHAT, COMPOSE -> go(View.LIST, Transition.POP);
			case CALL_SETTINGS -> go(View.PHONE, Transition.POP);
			case HOME -> {
			}
			default -> goHome();
		}
	}

	private void openChat(UUID peer, String name) {
		this.chatPeer = peer;
		this.chatName = name;
		this.draft = "";
		go(View.CHAT, Transition.PUSH);
	}

	private void sendCurrent() {
		if (chatPeer == null || draft.isBlank()) {
			return;
		}
		if (ClientMailbox.send(chatPeer, draft) != null) {
			draft = "";
			scrollTarget = 0.0F;
			dirty = true;
		} else {
			flash(Component.translatable("gui.lamplight.phone.error.unsendable"));
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float delta) {
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float delta) {
		Minecraft mc = Minecraft.getInstance();
		long now = System.nanoTime();
		float dt = Mth.clamp((now - lastNanos) / 1.0E9F, 0.001F, 0.05F);
		lastNanos = now;
		PhoneGpu.ensure(mc);

		if (closing) {
			open = Math.max(0.0F, open - dt * 6.0F);
			if (open <= 0.01F) {
				mc.setScreenAndShow(null);
				return;
			}
		} else {
			open = Math.min(1.0F, open + dt * 5.2F);
		}

		float nx = Mth.clamp(mouseX / (float) Math.max(1, this.width) * 2.0F - 1.0F, -1.0F, 1.0F);
		float ny = Mth.clamp(mouseY / (float) Math.max(1, this.height) * 2.0F - 1.0F, -1.0F, 1.0F);
		float ease = Math.min(1.0F, dt * 9.0F);
		tiltYaw += (nx * PhonePose.TILT_YAW - tiltYaw) * ease;
		tiltPitch += (ny * PhonePose.TILT_PITCH - tiltPitch) * ease;

		boolean inCall = ClientCalls.isActive();
		if (inCall && !wasInCall && view != View.CALL) {
			go(View.CALL, view == View.HOME ? Transition.OPEN : Transition.PUSH);
		} else if (!inCall && wasInCall && view == View.CALL) {
			go(View.PHONE, Transition.POP);
		}
		wasInCall = inCall;

		boolean animating = false;
		if (kind != Transition.NONE) {
			trans.update(dt, 0.42F, 0.86F);
			animating = true;
			if (trans.settled()) {
				kind = Transition.NONE;
				before = null;
			}
		}

		float max = maxScroll();
		scrollTarget = Mth.clamp(scrollTarget, 0.0F, max);
		if (pressing && dragging) {
			scroll = scrollTarget;
		} else if (Math.abs(scroll - scrollTarget) > 0.2F) {
			scroll += (scrollTarget - scroll) * Math.min(1.0F, dt * 16.0F);
			animating = true;
		} else {
			scroll = scrollTarget;
		}

		PhoneUi.State state = snapshot();
		int sig = signature(state);
		if (animating || dirty || sig != lastSignature) {
			Transition t = kind;
			hits = canvas.draw(state, before, t, trans.x, 1.0F);
			PhoneGpu.upload(canvas.argb());
			lastSignature = sig;
			dirty = false;
		}

		if (!mc.options.getCameraType().isFirstPerson()) {
			Component hint = Component.translatable("gui.lamplight.phone.first_person_hint");
			gfx.centeredText(this.font, hint, this.width / 2, this.height - 40, 0xFFFFFFFF);
		}
	}

	private PhoneUi.State snapshot() {
		boolean caret = (System.currentTimeMillis() / 530L) % 2L == 0L;
		String flashText = flash != null && System.currentTimeMillis() < flashUntil ? flash.getString() : null;
		return new PhoneUi.State(view, scroll, draft, caret && view == View.CHAT, chatPeer, chatName,
				PhoneState.wallpaper(), PhoneState.caseColorIndex(), flashText,
				pressing && !dragging ? pressX : -1.0F, pressing && !dragging ? pressY : -1.0F,
				data.call(), view == View.CALL_SETTINGS ? Microphone.level : 0);
	}

	private int signature(PhoneUi.State s) {
		int peerCount = ClientMailbox.peersByRecency().size();
		int msgCount = chatPeer != null ? ClientMailbox.conversation(chatPeer).size()
				+ ClientMailbox.pendingTo(chatPeer).size() : 0;
		return Objects.hash(s, LocalTime.now().format(CLOCK_FMT), PhoneState.totalUnread(), peerCount, msgCount,
				ClientMailbox.isActive(), Math.round(scroll), ClientCalls.signature(), ClientCalls.available());
	}

	private float maxScroll() {
		return switch (view) {
			case LIST -> PhoneUi.listMaxScroll(ClientMailbox.peersByRecency().size(), PhoneUi.threadRowHeight());
			case COMPOSE -> PhoneUi.composeMaxScroll(onlinePlayers().size());
			case PHONE -> PhoneUi.phoneMaxScroll(onlinePlayers().size());
			case CHAT -> chatPeer == null ? 0 : Math.max(0, ui.chatTotalHeight(chatPeer) - PhoneUi.chatViewHeight());
			default -> 0.0F;
		};
	}

	private Vector2f canvasPoint(double mx, double my) {
		return PhoneRenderer.toCanvas(mx, my, this.width, this.height);
	}

	private static boolean onCanvas(Vector2f p) {
		return p.x >= 0 && p.x < PhoneUi.W && p.y >= 0 && p.y < PhoneUi.H;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() != 0) {
			return super.mouseClicked(event, doubleClick);
		}
		Vector2f p = canvasPoint(event.x(), event.y());
		if (!onCanvas(p)) {
			return true;
		}
		pressing = true;
		dragging = false;
		pressX = p.x;
		pressY = p.y;
		pressScroll = scrollTarget;
		pressedHit = null;
		for (int i = hits.size() - 1; i >= 0; i--) {
			if (hits.get(i).contains(p.x, p.y)) {
				pressedHit = hits.get(i);
				break;
			}
		}
		dirty = true;
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (!pressing || event.button() != 0) {
			return super.mouseDragged(event, dx, dy);
		}
		Vector2f p = canvasPoint(event.x(), event.y());
		float delta = p.y - pressY;
		if (!dragging && Math.abs(delta) > DRAG_THRESHOLD && maxScroll() > 0.0F) {
			dragging = true;
			dirty = true;
		}
		if (dragging) {
			scrollTarget = view == View.CHAT ? pressScroll + delta : pressScroll - delta;
		}
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (!pressing || event.button() != 0) {
			return super.mouseReleased(event);
		}
		Vector2f p = canvasPoint(event.x(), event.y());
		PhoneUi.Hit hit = pressedHit;
		boolean tap = !dragging && hit != null && hit.contains(p.x, p.y);
		pressing = false;
		dragging = false;
		pressedHit = null;
		dirty = true;
		if (tap) {
			hit.action().run();
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		float step = (float) (scrollY * 70.0);
		if (view == View.CHAT) {
			scrollTarget += step;
		} else if (view == View.LIST || view == View.COMPOSE || view == View.PHONE) {
			scrollTarget -= step;
		} else {
			return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
		}
		return true;
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (view == View.CHAT && event.isAllowedChatCharacter()) {
			append(event.codepointAsString());
			return true;
		}
		return super.charTyped(event);
	}

	private void append(String s) {
		if (draft.length() + s.length() <= CourierRules.MAX_TEXT_LENGTH) {
			draft += s;
			dirty = true;
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (view == View.CHAT) {
			int key = event.key();
			if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
				sendCurrent();
				return true;
			}
			if (key == GLFW.GLFW_KEY_BACKSPACE) {
				if (!draft.isEmpty()) {
					int cut = event.hasControlDownWithQuirk() ? Math.max(0, draft.stripTrailing().lastIndexOf(' ') + 1)
							: draft.offsetByCodePoints(draft.length(), -1);
					draft = draft.substring(0, cut);
					dirty = true;
				}
				return true;
			}
			if (event.isPaste()) {
				String clip = Minecraft.getInstance().keyboardHandler.getClipboard();
				if (clip != null) {
					append(clip.replace('\n', ' ').replace('\r', ' '));
				}
				return true;
			}
		} else if (PhoneKeybindings.OPEN_PHONE.matches(event)) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	private final class Actions implements PhoneUi.Actions {
		@Override
		public void go(View v) {
			if (v == View.HOME) {
				goHome();
			} else {
				PhoneScreen.this.go(v, forward(v));
			}
		}

		@Override
		public void back() {
			PhoneScreen.this.back();
		}

		@Override
		public void openChat(Object peer, String name) {
			PhoneScreen.this.openChat((UUID) peer, name);
		}

		@Override
		public void send() {
			sendCurrent();
		}

		@Override
		public void setWallpaper(int index) {
			PhoneState.setWallpaper(index);
			dirty = true;
		}

		@Override
		public void setCase(int index) {
			PhoneState.setCaseColor(index);
			dirty = true;
		}

		@Override
		public void call(Object peer, String name) {
			if (!ClientCalls.dial((UUID) peer, name)) {
				flash(Component.translatable("gui.lamplight.phone.error.call_failed"));
			}
			dirty = true;
		}

		@Override
		public void answer() {
			ClientCalls.answer();
			dirty = true;
		}

		@Override
		public void decline() {
			ClientCalls.decline();
			dirty = true;
		}

		@Override
		public void hangUp() {
			ClientCalls.hangUp();
			dirty = true;
		}

		@Override
		public void toggleMute() {
			ClientCalls.toggleMute();
			dirty = true;
		}

		@Override
		public void cycleMicrophone() {
			List<String> devices = Microphone.devices();
			int at = devices.indexOf(PhoneState.microphone());
			PhoneState.setMicrophone(devices.get((at + 1) % devices.size()));
			Microphone.stopMeter();
			if (!ClientCalls.isBusy()) {
				Microphone.startMeter(PhoneState.microphone(), PhoneState::micGain);
			}
			dirty = true;
		}

		@Override
		public void adjustMicGain(int direction) {
			PhoneState.setMicGain(PhoneState.micGain() + direction * PhoneState.GAIN_STEP);
			dirty = true;
		}

		@Override
		public void adjustCallVolume(int direction) {
			PhoneState.setCallVolume(PhoneState.callVolume() + direction * PhoneState.GAIN_STEP);
			dirty = true;
		}
	}

	private List<PhoneUi.Player> onlinePlayers() {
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
		List<PhoneUi.Player> out = new ArrayList<>();
		for (PlayerInfo info : online) {
			out.add(new PhoneUi.Player(info.getProfile().id(), info.getProfile().name()));
		}
		return out;
	}

	private String stampFor(long millis) {
		ZonedDateTime when = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault());
		return when.toLocalDate().equals(LocalDate.now()) ? when.format(CLOCK_FMT) : when.format(STAMP_FMT);
	}

	private final class Data implements PhoneUi.Source {
		@Override
		public String clock() {
			return LocalTime.now().format(CLOCK_FMT);
		}

		private AlmanacDate almanac() {
			Minecraft mc = Minecraft.getInstance();
			return mc.level != null ? AlmanacCalendar.dateAt(mc.level) : null;
		}

		@Override
		public String season() {
			AlmanacDate d = almanac();
			return d == null ? null : d.subSeason().displayName(d.season()).getString();
		}

		@Override
		public String date() {
			AlmanacDate d = almanac();
			return d == null ? null
					: Component.translatable("gui.lamplight.phone.date_short", d.dayOfMonth(), d.month()).getString();
		}

		@Override
		public String year() {
			AlmanacDate d = almanac();
			return d == null ? null : Component.translatable("gui.lamplight.phone.year", d.year()).getString();
		}

		@Override
		public boolean online() {
			return ClientMailbox.isActive();
		}

		@Override
		public int totalUnread() {
			return PhoneState.totalUnread();
		}

		@Override
		public List<PhoneUi.Convo> threads() {
			UUID self = selfId();
			List<PhoneUi.Convo> out = new ArrayList<>();
			for (UUID peer : ClientMailbox.peersByRecency()) {
				List<CourierMessage> thread = ClientMailbox.conversation(peer);
				if (thread.isEmpty()) {
					continue;
				}
				CourierMessage last = thread.get(thread.size() - 1);
				String preview = (last.from().equals(self) ? "You: " : "") + last.text();
				ZonedDateTime when = Instant.ofEpochMilli(last.sentAtMillis()).atZone(ZoneId.systemDefault());
				String stamp = when.toLocalDate().equals(LocalDate.now()) ? when.format(CLOCK_FMT) : when.format(SHORT_FMT);
				out.add(new PhoneUi.Convo(peer, last.peerNameOf(self), preview, stamp, PhoneState.unread(peer)));
			}
			return out;
		}

		@Override
		public List<PhoneUi.Msg> messages(Object peer) {
			if (!(peer instanceof UUID id)) {
				return List.of();
			}
			UUID self = selfId();
			List<CourierMessage> thread = ClientMailbox.conversation(id);
			int from = Math.max(0, thread.size() - MAX_SHOWN_MESSAGES);
			List<PhoneUi.Msg> out = new ArrayList<>();
			long prev = 0L;
			for (int i = from; i < thread.size(); i++) {
				CourierMessage m = thread.get(i);
				String stamp = (prev == 0L || m.sentAtMillis() - prev > STAMP_GAP_MILLIS) ? stampFor(m.sentAtMillis()) : null;
				prev = m.sentAtMillis();
				out.add(new PhoneUi.Msg(m.text(), m.from().equals(self), false, stamp));
			}
			for (ClientMailbox.Pending p : ClientMailbox.pendingTo(id)) {
				out.add(new PhoneUi.Msg(p.text(), true, true, null));
			}
			return out;
		}

		@Override
		public List<PhoneUi.Player> onlinePlayers() {
			return PhoneScreen.this.onlinePlayers();
		}

		@Override
		public String[] wallpaperNames() {
			return PhoneState.WALLPAPER_FILES;
		}

		@Override
		public int[] caseColors() {
			return PhoneState.CASE_COLORS;
		}

		@Override
		public String tr(String key) {
			return Component.translatable("gui.lamplight.phone." + key).getString();
		}

		@Override
		public boolean voiceAvailable() {
			return ClientCalls.available();
		}

		@Override
		public String microphoneName() {
			String name = PhoneState.microphone();
			return name.isEmpty() ? tr("system_default") : name.replaceFirst("^OpenAL Soft on ", "");
		}

		@Override
		public int micGainPercent() {
			return Math.round(PhoneState.micGain() * 100.0F);
		}

		@Override
		public int callVolumePercent() {
			return Math.round(PhoneState.callVolume() * 100.0F);
		}

		PhoneUi.CallView call() {
			ClientCalls.Phase phase = ClientCalls.phase();
			if (phase == ClientCalls.Phase.IDLE) {
				return null;
			}
			PhoneUi.CallMode mode = switch (phase) {
				case DIALING, RINGING -> PhoneUi.CallMode.OUTGOING;
				case INCOMING -> PhoneUi.CallMode.INCOMING;
				case CONNECTED -> PhoneUi.CallMode.CONNECTED;
				default -> PhoneUi.CallMode.ENDED;
			};
			long secs = ClientCalls.connectedSeconds();
			String status = switch (phase) {
				case DIALING -> tr("calling");
				case RINGING -> tr("ringing");
				case INCOMING -> tr("incoming_call");
				case CONNECTED -> String.format(Locale.ROOT, "%d:%02d", secs / 60L, secs % 60L);
				default -> tr(ClientCalls.endKey());
			};
			String fault = ClientCalls.audioProblem();
			String problem = fault.isEmpty() ? "" : tr(fault);
			return new PhoneUi.CallView(mode, ClientCalls.peer(), ClientCalls.peerName(), status,
					ClientCalls.muted(), ClientCalls.peerMuted(), problem);
		}
	}
}
