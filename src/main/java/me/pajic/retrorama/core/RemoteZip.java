package me.pajic.retrorama.core;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

final class RemoteZip {

	private static final int EOCD_SIGNATURE = 0x06054b50;
	private static final int CENTRAL_SIGNATURE = 0x02014b50;
	private static final int LOCAL_SIGNATURE = 0x04034b50;
	private static final int EOCD_SEARCH = 65557;
	private static final Map<String, Map<String, Entry>> DIRECTORIES = new ConcurrentHashMap<>();

	private record Entry(int method, long compressedSize, long size, long localOffset) {}

	static byte[] read(HttpClient http, String url, String name, String userAgent) throws IOException, InterruptedException {
		Map<String, Entry> directory = DIRECTORIES.get(url);
		if (directory == null) {
			directory = readDirectory(http, url, userAgent);
			DIRECTORIES.put(url, directory);
		}
		Entry entry = directory.get(name);
		if (entry == null) throw new IOException("Missing " + name + " in " + url);
		ByteBuffer header = order(range(http, url, entry.localOffset(), 30, userAgent));
		if (header.getInt(0) != LOCAL_SIGNATURE) throw new IOException("Bad local header for " + name);
		long dataOffset = entry.localOffset() + 30 + Short.toUnsignedInt(header.getShort(26)) + Short.toUnsignedInt(header.getShort(28));
		byte[] data = range(http, url, dataOffset, entry.compressedSize(), userAgent);
		return switch (entry.method()) {
			case 0 -> data;
			case 8 -> inflate(data, entry.size());
			default -> throw new IOException("Unsupported compression method " + entry.method());
		};
	}

	private static Map<String, Entry> readDirectory(HttpClient http, String url, String userAgent) throws IOException, InterruptedException {
		HttpResponse<byte[]> tail = send(http, url, "bytes=-" + EOCD_SEARCH, userAgent);
		byte[] tailData = tail.body();
		long total = totalLength(tail, tailData.length);
		ByteBuffer tailBuffer = order(tailData);
		int eocd = -1;
		for (int i = tailData.length - 22; i >= 0; i--) {
			if (tailBuffer.getInt(i) == EOCD_SIGNATURE) {
				eocd = i;
				break;
			}
		}
		if (eocd < 0) throw new IOException("No end of central directory in " + url);
		long size = Integer.toUnsignedLong(tailBuffer.getInt(eocd + 12));
		long offset = Integer.toUnsignedLong(tailBuffer.getInt(eocd + 16));
		long tailStart = total - tailData.length;
		ByteBuffer central = offset >= tailStart
				? order(Arrays.copyOfRange(tailData, (int) (offset - tailStart), (int) (offset - tailStart + size)))
				: order(range(http, url, offset, size, userAgent));
		Map<String, Entry> entries = new HashMap<>();
		int position = 0;
		while (position + 46 <= central.capacity() && central.getInt(position) == CENTRAL_SIGNATURE) {
			int method = Short.toUnsignedInt(central.getShort(position + 10));
			long compressedSize = Integer.toUnsignedLong(central.getInt(position + 20));
			long uncompressedSize = Integer.toUnsignedLong(central.getInt(position + 24));
			int nameLength = Short.toUnsignedInt(central.getShort(position + 28));
			int extraLength = Short.toUnsignedInt(central.getShort(position + 30));
			int commentLength = Short.toUnsignedInt(central.getShort(position + 32));
			long localOffset = Integer.toUnsignedLong(central.getInt(position + 42));
			byte[] nameBytes = new byte[nameLength];
			central.get(position + 46, nameBytes);
			entries.put(new String(nameBytes, StandardCharsets.UTF_8), new Entry(method, compressedSize, uncompressedSize, localOffset));
			position += 46 + nameLength + extraLength + commentLength;
		}
		return entries;
	}

	private static long totalLength(HttpResponse<byte[]> response, int fallback) {
		return response.headers().firstValue("Content-Range")
				.map(value -> value.substring(value.lastIndexOf('/') + 1))
				.filter(value -> !value.equals("*"))
				.map(Long::parseLong)
				.orElse((long) fallback);
	}

	private static byte[] range(HttpClient http, String url, long offset, long length, String userAgent) throws IOException, InterruptedException {
		byte[] data = send(http, url, "bytes=" + offset + "-" + (offset + length - 1), userAgent).body();
		if (data.length != length) throw new IOException("Short range response from " + url);
		return data;
	}

	private static HttpResponse<byte[]> send(HttpClient http, String url, String range, String userAgent) throws IOException, InterruptedException {
		HttpRequest request = HttpRequest.newBuilder(URI.create(url))
				.timeout(Duration.ofSeconds(60))
				.header("User-Agent", userAgent)
				.header("Range", range)
				.GET()
				.build();
		HttpResponse<byte[]> response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
		if (response.statusCode() != 206) throw new IOException("HTTP " + response.statusCode() + " for range request to " + url);
		return response;
	}

	@SuppressWarnings("resource")
    private static byte[] inflate(byte[] data, long size) throws IOException {
		Inflater inflater = new Inflater(true);
		try {
			inflater.setInput(data);
			ByteArrayOutputStream output = new ByteArrayOutputStream((int) size);
			byte[] buffer = new byte[16384];
			while (!inflater.finished()) {
				int count = inflater.inflate(buffer);
				if (count == 0 && (inflater.needsInput() || inflater.needsDictionary())) break;
				output.write(buffer, 0, count);
			}
			return output.toByteArray();
		} catch (DataFormatException e) {
			throw new IOException(e);
		} finally {
			inflater.end();
		}
	}

	private static ByteBuffer order(byte[] data) {
		return ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
	}
}
