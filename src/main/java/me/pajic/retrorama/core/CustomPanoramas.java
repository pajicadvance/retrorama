package me.pajic.retrorama.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import me.pajic.retrorama.Retrorama;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class CustomPanoramas {

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final String INFO_FILE = "panorama.json";
	private static final String CAPTURE_PREFIX = ".capture-";
	private static final DateTimeFormatter FOLDER_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH.mm.ss");
	private static final Pattern FOLDER_NAME = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._ -]{0,63}");
	private static final int FACES = 6;
	public static final int MAX_NAME_LENGTH = 48;
	//? if <1.21.6
	/*private static final int CAPTURE_SIZE = 1024;*/
	private static final long CAPTURE_TIMEOUT_MS = 30_000;
	private static final int STABLE_TICKS = 10;

	private final Path root;
	private volatile List<RetroVersion> entries = List.of();
	private @Nullable Capture capture;

	public CustomPanoramas(Path root) {
		this.root = root;
	}

	public List<RetroVersion> entries() {
		return entries;
	}

	public void scan() {
		List<RetroVersion> found = new ArrayList<>();
		if (Files.isDirectory(root)) {
			try (DirectoryStream<Path> folders = Files.newDirectoryStream(root, Files::isDirectory)) {
				for (Path folder : folders) {
					RetroVersion version = load(folder);
					if (version != null) found.add(version);
				}
			} catch (IOException e) {
				Retrorama.LOGGER.warn("Failed to list player-made panoramas: {}", e.toString());
			}
		}
		found.sort(Comparator.comparingLong(this::created).reversed().thenComparing(RetroVersion::id));
		entries = List.copyOf(found);
	}

	private long created(RetroVersion version) {
		try {
			return Files.getLastModifiedTime(folder(version).resolve(face(0))).toMillis();
		} catch (IOException e) {
			return 0;
		}
	}

	private @Nullable RetroVersion load(Path folder) {
		String folderName = folder.getFileName().toString();
		if (!FOLDER_NAME.matcher(folderName).matches()) return null;
		for (int face = 0; face < FACES; face++) {
			if (!Files.isRegularFile(folder.resolve(face(face)))) return null;
		}
		Info info = readInfo(folder);
		List<RetroVersion.Asset> faces = new ArrayList<>(FACES);
		boolean changed = info == null || info.faces() == null || info.faces().size() != FACES;
		try {
			for (int face = 0; face < FACES; face++) {
				Path file = folder.resolve(face(face));
				long size = Files.size(file);
				RetroVersion.Asset known = changed ? null : info.faces().get(face);
				if (known == null || known.hash() == null || known.size() != size) {
					known = new RetroVersion.Asset(sha1(Files.readAllBytes(file)), size);
					changed = true;
				}
				faces.add(new RetroVersion.Asset(known.hash(), known.size()));
			}
		} catch (IOException e) {
			Retrorama.LOGGER.warn("Failed to read player-made panorama {}: {}", folderName, e.toString());
			return null;
		}
		String name = info != null && info.name() != null && !info.name().isBlank() ? info.name() : folderName;
		if (name.length() > MAX_NAME_LENGTH) name = name.substring(0, MAX_NAME_LENGTH);
		if (changed) writeInfo(folder, new Info(name, faces));
		String id = RetroVersion.CUSTOM_PREFIX + folderName;
		return new RetroVersion(id, folderName, folderName, List.copyOf(faces), List.of(), name, null, null, true);
	}

	private static @Nullable Info readInfo(Path folder) {
		Path path = folder.resolve(INFO_FILE);
		if (!Files.isRegularFile(path)) return null;
		try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			return GSON.fromJson(reader, Info.class);
		} catch (IOException | JsonParseException e) {
			Retrorama.LOGGER.warn("Ignoring invalid {}: {}", path, e.toString());
			return null;
		}
	}

	private static void writeInfo(Path folder, Info info) {
		try (Writer writer = Files.newBufferedWriter(folder.resolve(INFO_FILE), StandardCharsets.UTF_8)) {
			GSON.toJson(info, writer);
		} catch (IOException e) {
			Retrorama.LOGGER.warn("Failed to write panorama info in {}: {}", folder, e.toString());
		}
	}

	private Path folder(RetroVersion version) {
		return root.resolve(version.id().substring(RetroVersion.CUSTOM_PREFIX.length()));
	}

	private static String face(int face) {
		return "panorama_" + face + ".png";
	}

	public @Nullable Path facePath(RetroVersion version, int face) {
		if (!version.isCustom() || face < 0 || face >= FACES) return null;
		Path path = folder(version).resolve(face(face));
		return Files.isRegularFile(path) ? path : null;
	}

	public boolean isComplete(RetroVersion version) {
		for (int face = 0; face < FACES; face++) {
			if (facePath(version, face) == null) return false;
		}
		return true;
	}

	public boolean delete(RetroVersion version) {
		if (!version.isCustom()) return false;
		Path folder = folder(version);
		try {
			deleteRecursively(folder);
		} catch (IOException e) {
			Retrorama.LOGGER.warn("Failed to delete player-made panorama {}: {}", folder, e.toString());
			return false;
		}
		List<RetroVersion> remaining = new ArrayList<>(entries);
		remaining.remove(version);
		entries = List.copyOf(remaining);
		return true;
	}

	public @Nullable RetroVersion rename(RetroVersion version, String name) {
		if (!version.isCustom()) return null;
		String trimmed = name.strip();
		if (trimmed.isEmpty()) return null;
		if (trimmed.length() > MAX_NAME_LENGTH) trimmed = trimmed.substring(0, MAX_NAME_LENGTH);
		Path folder = folder(version);
		if (!Files.isDirectory(folder)) return null;
		writeInfo(folder, new Info(trimmed, version.panorama()));
		RetroVersion renamed = new RetroVersion(version.id(), version.first(), version.last(), version.panorama(), version.music(), trimmed, null, null, true);
		List<RetroVersion> updated = new ArrayList<>(entries);
		int index = updated.indexOf(version);
		if (index >= 0) updated.set(index, renamed);
		entries = List.copyOf(updated);
		return renamed;
	}

	private static void deleteRecursively(Path path) throws IOException {
		if (!Files.exists(path)) return;
		try (Stream<Path> walk = Files.walk(path)) {
			for (Path entry : walk.sorted(Comparator.reverseOrder()).toList()) {
				Files.delete(entry);
			}
		}
	}

	public boolean isCapturing() {
		return capture != null;
	}

	public void startCapture(Minecraft minecraft) {
		if (capture != null || minecraft.player == null || minecraft.level == null) return;
		String folderName = FOLDER_FORMAT.format(LocalDateTime.now());
		Path target = root.resolve(folderName);
		for (int i = 2; Files.exists(target); i++) {
			target = root.resolve(folderName + "_" + i);
		}
		Path temp = root.resolve(CAPTURE_PREFIX + target.getFileName());
		try {
			deleteRecursively(temp);
			Files.createDirectories(temp);
		} catch (IOException e) {
			Retrorama.LOGGER.warn("Failed to prepare panorama capture: {}", e.toString());
			message(minecraft, Component.translatable("retrorama.capture.failed"));
			return;
		}
		//? if >=1.21.6 {
		minecraft.grabPanoramixScreenshot(temp.toFile());
		//?} else {
		/*minecraft.grabPanoramixScreenshot(temp.toFile(), CAPTURE_SIZE, CAPTURE_SIZE);
		*///?}
		capture = new Capture(temp, target, worldName(minecraft), System.currentTimeMillis());
	}

	private static String worldName(Minecraft minecraft) {
		IntegratedServer server = minecraft.getSingleplayerServer();
		if (server != null) return server.getWorldData().getLevelName();
		ServerData data = minecraft.getCurrentServer();
		if (data != null) return data.name;
		return "Panorama";
	}

	public void tick(Minecraft minecraft) {
		Capture current = capture;
		if (current == null) return;
		Path shots = current.temp().resolve("screenshots");
		long total = 0;
		boolean present = true;
		for (int face = 0; face < FACES; face++) {
			try {
				Path file = shots.resolve(face(face));
				long size = Files.isRegularFile(file) ? Files.size(file) : 0;
				if (size == 0) present = false;
				total += size;
			} catch (IOException e) {
				present = false;
			}
		}
		if (present && total == current.lastTotal) {
			current.stableTicks++;
		} else {
			current.stableTicks = 0;
			current.lastTotal = total;
		}
		if (present && current.stableTicks >= STABLE_TICKS) {
			capture = null;
			finish(minecraft, current, shots);
		} else if (System.currentTimeMillis() - current.started() > CAPTURE_TIMEOUT_MS) {
			capture = null;
			Retrorama.LOGGER.warn("Timed out waiting for panorama screenshots in {}", shots);
			cleanup(current.temp());
			message(minecraft, Component.translatable("retrorama.capture.failed"));
		}
	}

	private void finish(Minecraft minecraft, Capture current, Path shots) {
		try {
			Files.createDirectories(current.target());
			for (int face = 0; face < FACES; face++) {
				Files.move(shots.resolve(face(face)), current.target().resolve(face(face)), StandardCopyOption.REPLACE_EXISTING);
			}
			String name = current.name().length() > MAX_NAME_LENGTH ? current.name().substring(0, MAX_NAME_LENGTH) : current.name();
			writeInfo(current.target(), new Info(name, null));
		} catch (IOException e) {
			Retrorama.LOGGER.warn("Failed to save panorama {}: {}", current.target(), e.toString());
			cleanup(current.temp());
			message(minecraft, Component.translatable("retrorama.capture.failed"));
			return;
		}
		cleanup(current.temp());
		scan();
		Retrorama.LOGGER.info("Saved player-made panorama {}", current.target().getFileName());
		message(minecraft, Component.translatable("retrorama.capture.saved", current.name()));
	}

	private static void cleanup(Path temp) {
		try {
			deleteRecursively(temp);
		} catch (IOException e) {
			Retrorama.LOGGER.warn("Failed to clean up {}: {}", temp, e.toString());
		}
	}

	private static void message(Minecraft minecraft, Component message) {
		if (minecraft.player == null) return;
		//? if >=26.1 {
		minecraft.player.sendSystemMessage(message);
		//?} else {
		/*minecraft.player.displayClientMessage(message, false);
		*///?}
	}

	private static String sha1(byte[] data) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(data));
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	private record Info(@Nullable String name, @Nullable List<RetroVersion.Asset> faces) {}

	private static final class Capture {

		private final Path temp;
		private final Path target;
		private final String name;
		private final long started;
		private long lastTotal = -1;
		private int stableTicks;

		private Capture(Path temp, Path target, String name, long started) {
			this.temp = temp;
			this.target = target;
			this.name = name;
			this.started = started;
		}

		private Path temp() {
			return temp;
		}

		private Path target() {
			return target;
		}

		private String name() {
			return name;
		}

		private long started() {
			return started;
		}
	}
}
