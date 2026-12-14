package com.aura.lamplight.courier.client.phone;

import com.aura.lamplight.courier.CourierMessage;
import com.aura.lamplight.courier.client.ClientMailbox;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PhoneState {

	private static final Logger LOGGER = LoggerFactory.getLogger("lamplight/phone");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("lamplight-phone.json");

	public static final String[] WALLPAPER_FILES = {
			"wallpaper_main", "wallpaper_deepdark", "wallpaper_lush", "wallpaper_sunset"
	};

	public static final int[] CASE_COLORS = {
			0xFF000000 | 3225661, 0xFF000000 | 5052449, 0xFF000000 | 3947580,
			0xFF000000 | 16250871, 0xFF000000 | 15266559
	};

	private static final class Data {
		int wallpaper = 0;
		int caseColor = 0;
		Map<String, Long> lastRead = new HashMap<>();
	}

	private static Data data;

	private PhoneState() {
	}

	private static Data data() {
		if (data == null) {
			data = new Data();
			if (Files.exists(FILE)) {
				try (Reader r = Files.newBufferedReader(FILE)) {
					Data loaded = GSON.fromJson(r, Data.class);
					if (loaded != null) {
						data = loaded;
						if (data.lastRead == null) {
							data.lastRead = new HashMap<>();
						}
					}
				} catch (Exception e) {
					LOGGER.warn("Could not read {}", FILE, e);
				}
			}
		}
		return data;
	}

	private static void save() {
		try (Writer w = Files.newBufferedWriter(FILE)) {
			GSON.toJson(data(), w);
		} catch (IOException e) {
			LOGGER.warn("Could not write {}", FILE, e);
		}
	}

	public static int wallpaper() {
		return Math.floorMod(data().wallpaper, WALLPAPER_FILES.length);
	}

	public static void setWallpaper(int index) {
		data().wallpaper = Math.floorMod(index, WALLPAPER_FILES.length);
		save();
	}

	public static int caseColorIndex() {
		return Math.floorMod(data().caseColor, CASE_COLORS.length);
	}

	public static void setCaseColor(int index) {
		data().caseColor = Math.floorMod(index, CASE_COLORS.length);
		save();
	}

	private static String key(UUID peer) {
		Minecraft mc = Minecraft.getInstance();
		String server = mc.getCurrentServer() != null ? mc.getCurrentServer().ip : "local";
		String self = mc.player != null ? mc.player.getUUID().toString() : "?";
		return server + "|" + self + "|" + peer;
	}

	public static int unread(UUID peer) {
		long read = data().lastRead.getOrDefault(key(peer), 0L);
		int count = 0;
		for (CourierMessage m : ClientMailbox.conversation(peer)) {
			if (m.from().equals(peer) && m.seq() > read) {
				count++;
			}
		}
		return count;
	}

	public static int totalUnread() {
		int total = 0;
		for (UUID peer : ClientMailbox.peersByRecency()) {
			total += unread(peer);
		}
		return total;
	}

	public static void markRead(UUID peer) {
		List<CourierMessage> thread = ClientMailbox.conversation(peer);
		if (thread.isEmpty()) {
			return;
		}
		long last = thread.get(thread.size() - 1).seq();
		String k = key(peer);
		if (last > data().lastRead.getOrDefault(k, 0L)) {
			data().lastRead.put(k, last);
			save();
		}
	}
}
