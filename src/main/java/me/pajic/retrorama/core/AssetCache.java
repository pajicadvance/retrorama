package me.pajic.retrorama.core;

import me.pajic.retrorama.Retrorama;
import me.pajic.retrorama.platform.MultiLoaderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public final class AssetCache {

	private static final String BASE_URL = "https://resources.download.minecraft.net/";
	private static final String THREAD_NAME = "Retrorama Downloader";

	private final Path root;
	private final HttpClient http;
	private final ExecutorService executor;
	private final Map<String, CompletableFuture<Path>> pending = new ConcurrentHashMap<>();

	public AssetCache(Path root) {
		this.root = root;
		this.http = HttpClient.newBuilder()
				.connectTimeout(Duration.ofSeconds(10))
				.followRedirects(HttpClient.Redirect.NORMAL)
				.build();
		AtomicInteger counter = new AtomicInteger();
		this.executor = Executors.newFixedThreadPool(2, runnable -> {
			Thread thread = new Thread(runnable, THREAD_NAME + " #" + counter.incrementAndGet());
			thread.setDaemon(true);
			return thread;
		});
	}

	public Path path(String hash) {
		return root.resolve(hash.substring(0, 2)).resolve(hash);
	}

	public boolean isCached(RetroVersion.Asset asset) {
		Path path = path(asset.hash());
		try {
			return Files.isRegularFile(path) && Files.size(path) == asset.size();
		} catch (IOException e) {
			return false;
		}
	}

	public boolean isPending(RetroVersion.Asset asset) {
		return pending.containsKey(asset.hash());
	}

	public CompletableFuture<Path> fetch(RetroVersion.Asset asset, @Nullable Identifier vanillaLocation) {
		if (isCached(asset)) return CompletableFuture.completedFuture(path(asset.hash()));
		CompletableFuture<Path> created = new CompletableFuture<>();
		CompletableFuture<Path> existing = pending.putIfAbsent(asset.hash(), created);
		if (existing != null) return existing;
		executor.execute(() -> {
			try {
				created.complete(obtain(asset, vanillaLocation));
			} catch (Throwable throwable) {
				created.completeExceptionally(throwable);
			} finally {
				pending.remove(asset.hash(), created);
			}
		});
		return created;
	}

	private Path obtain(RetroVersion.Asset asset, @Nullable Identifier vanillaLocation) {
		try {
			byte[] data = vanillaLocation != null ? readVanilla(vanillaLocation) : null;
			if (data == null || !matches(asset, data)) {
				Retrorama.debugLog("Downloading asset {}", asset.hash());
				data = asset.source() != null ? RemoteZip.read(http, asset.source().url(), asset.source().entry(), userAgent()) : download(asset.hash());
				if (!matches(asset, data)) throw new IOException("Hash mismatch for downloaded asset " + asset.hash());
			}
			return write(asset.hash(), data);
		} catch (IOException | InterruptedException e) {
			Retrorama.LOGGER.warn("Failed to obtain asset {}: {}", asset.hash(), e.toString());
			throw new CompletionException(e);
		}
	}

	@SuppressWarnings("ConstantValue")
    @Nullable
	private static byte[] readVanilla(Identifier location) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft == null) return null;
		ResourceManager resourceManager = minecraft.getResourceManager();
		if (resourceManager == null) return null;
		Optional<Resource> resource = resourceManager.getResource(location);
		if (resource.isEmpty()) return null;
		try (InputStream stream = resource.get().open()) {
			return stream.readAllBytes();
		} catch (IOException | RuntimeException e) {
			return null;
		}
	}

	public static boolean isDownloaderThread() {
		return Thread.currentThread().getName().startsWith(THREAD_NAME);
	}

	private static String userAgent() {
		return "Retrorama/" + MultiLoaderUtil.INSTANCE.getModVersion();
	}

	public CompletableFuture<String> fetchText(String url, int maxBytes) {
		return CompletableFuture.supplyAsync(() -> {
			try {
				HttpRequest request = HttpRequest.newBuilder(URI.create(url))
						.timeout(Duration.ofSeconds(20))
						.header("User-Agent", userAgent())
						.GET()
						.build();
				HttpResponse<byte[]> response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
				if (response.statusCode() != 200) throw new IOException("HTTP " + response.statusCode() + " for " + url);
				if (response.body().length > maxBytes) throw new IOException("Response from " + url + " is too large");
				return new String(response.body(), StandardCharsets.UTF_8);
			} catch (IOException | InterruptedException e) {
				throw new CompletionException(e);
			}
		}, executor);
	}

	private byte[] download(String hash) throws IOException, InterruptedException {
		HttpRequest request = HttpRequest.newBuilder(URI.create(BASE_URL + hash.substring(0, 2) + "/" + hash))
				.timeout(Duration.ofSeconds(60))
				.header("User-Agent", userAgent())
				.GET()
				.build();
		HttpResponse<byte[]> response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
		if (response.statusCode() != 200) throw new IOException("HTTP " + response.statusCode() + " for asset " + hash);
		return response.body();
	}

	private Path write(String hash, byte[] data) throws IOException {
		Path target = path(hash);
		Files.createDirectories(target.getParent());
		Path temp = Files.createTempFile(target.getParent(), hash, ".tmp");
		try {
			Files.write(temp, data);
			Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} finally {
			Files.deleteIfExists(temp);
		}
		return target;
	}

	@SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private static boolean matches(RetroVersion.Asset asset, byte[] data) {
		if (data.length != asset.size()) return false;
		try {
			byte[] digest = MessageDigest.getInstance("SHA-1").digest(data);
			return HexFormat.of().formatHex(digest).equalsIgnoreCase(asset.hash());
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}
}
