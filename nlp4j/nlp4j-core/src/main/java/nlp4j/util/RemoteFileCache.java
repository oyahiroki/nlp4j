// SPDX-License-Identifier: Apache-2.0
package nlp4j.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.Objects;

/**
 * Resolves a local file, downloading it from an HTTP(S) URI when necessary.
 *
 * <p>
 * The caller chooses a trusted source URI and a local destination. Existing
 * files are checked against any configured size and checksum. A failed check is
 * reported by default; automatic replacement must be explicitly enabled. The
 * downloaded bytes are checked before being moved to the destination.
 *
 * <p>
 * Cooperating threads and processes are serialized when updating a file. A
 * sibling lock file is retained so that every process locks the same file. Use
 * a separate versioned destination for each distinct resource.
 *
 * <p>
 * This class does not extract archives or transform downloaded files. Requires
 * Java 8 or later.
 */
public final class RemoteFileCache {

	private static final int BUFFER_SIZE = 128 * 1024;
	private static final Object[] JVM_LOCKS = new Object[64];

	static {
		for (int i = 0; i < JVM_LOCKS.length; i++) {
			JVM_LOCKS[i] = new Object();
		}
	}

	private final URI source;
	private final Path destination;
	private final long expectedSize;
	private final String algorithm;
	private final String expectedChecksum;
	private final boolean repairInvalid;
	private final boolean offline;
	private final int connectTimeoutMillis;
	private final int readTimeoutMillis;
	private final ProgressListener progress;
	private final FileValidator validator;

	private RemoteFileCache(Builder builder) {
		this.source = builder.source;
		this.destination = builder.destination;
		this.expectedSize = builder.expectedSize;
		this.algorithm = builder.algorithm;
		this.expectedChecksum = builder.expectedChecksum;
		this.repairInvalid = builder.repairInvalid;
		this.offline = builder.offline;
		this.connectTimeoutMillis = builder.connectTimeoutMillis;
		this.readTimeoutMillis = builder.readTimeoutMillis;
		this.progress = builder.progress;
		this.validator = builder.validator;
	}

	public static Path get(URI url, Path destination, String expectedMd5) throws IOException {

		return builder(url, destination).validator(path -> expectedMd5.equalsIgnoreCase(MD5Utils.md5(path.toFile())))
				.build().get();
	}

	/**
	 * Returns a cached file or downloads it without an expected checksum.
	 */
	public static Path get(URI source, Path destination) throws IOException {
		return builder(source, destination).build().get();
	}

	public static Builder builder(URI source, Path destination) {
		return new Builder(source, destination);
	}

	/**
	 * Returns the absolute, normalized path to the validated local file. No HTTP
	 * request is made for a valid existing file.
	 *
	 * @throws IOException if a file cannot be obtained or verified
	 */
	public Path get() throws IOException {
		// Fast path also permits a valid cache in a read-only directory.
		if (valid(destination)) {
			return destination;
		}
		if (offline) {
			throw new IOException("Cached file is missing or invalid (offline): " + destination);
		}

		Path parent = Files.createDirectories(destination.getParent()).toRealPath();
		Path target = parent.resolve(destination.getFileName());
		int stripe = (target.hashCode() & Integer.MAX_VALUE) % JVM_LOCKS.length;

		synchronized (JVM_LOCKS[stripe]) {
			Path lockPath = target.resolveSibling("." + target.getFileName() + ".nlp4j.lock");
			try (FileChannel channel = FileChannel.open(lockPath, StandardOpenOption.CREATE, StandardOpenOption.WRITE,
					LinkOption.NOFOLLOW_LINKS); FileLock lock = channel.lock()) {

				// Another thread or process may have downloaded the resource.
				if (valid(target)) {
					return destination;
				}

				if (attributes(target) != null && !repairInvalid) {
					throw new IOException("Cached file failed verification: " + target);
				}

				Path temp = Files.createTempFile(parent, ".nlp4j-", ".part");
				try {
					download(temp);

					// Validate the temporary file before publishing it.
					if (!validateCustom(temp)) {
						throw new IOException("Downloaded file failed validation: " + source);
					}
					// A verified file replaces an invalid cache only after all
					// bytes have been received. Keep the original on failure.
					try {
						if (repairInvalid) {
							Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE,
									StandardCopyOption.REPLACE_EXISTING);
						} else {
							Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
						}
					} catch (AtomicMoveNotSupportedException ex) {
						// Same-directory non-atomic fallback for filesystems
						// without ATOMIC_MOVE; not crash-atomic by specification.
						if (repairInvalid) {
							Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
						} else {
							Files.move(temp, target);
						}
					}
					return destination;
				} finally {
					Files.deleteIfExists(temp);
				}
			}
		}
	}

	private static BasicFileAttributes attributes(Path path) throws IOException {
		try {
			BasicFileAttributes attrs = Files.readAttributes(path, BasicFileAttributes.class,
					LinkOption.NOFOLLOW_LINKS);
			if (!attrs.isRegularFile()) {
				throw new IOException("Not a regular file (symbolic links are not accepted): " + path);
			}
			return attrs;
		} catch (NoSuchFileException missing) {
			return null;
		}
	}

	private boolean valid(Path path) throws IOException {
		BasicFileAttributes attrs = attributes(path);

		if (attrs == null) {
			return false;
		}

		if (expectedSize >= 0 && attrs.size() != expectedSize) {
			return false;
		}

		if (expectedChecksum != null) {

			MessageDigest digest = newDigest(algorithm);

			try (InputStream in = Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS)) {

				byte[] buffer = new byte[BUFFER_SIZE];
				int n;

				while ((n = in.read(buffer)) != -1) {
					digest.update(buffer, 0, n);
				}
			}

			if (!expectedChecksum.equals(hex(digest.digest()))) {
				return false;
			}
		}

		// Execute the optional custom validator.
		return validateCustom(path);
	}

	private boolean validateCustom(Path path) throws IOException {
		return validator == null || validator.validate(path);
	}

	private void download(Path temp) throws IOException {
		HttpURLConnection connection = (HttpURLConnection) source.toURL().openConnection();
		connection.setConnectTimeout(connectTimeoutMillis);
		connection.setReadTimeout(readTimeoutMillis);
		connection.setInstanceFollowRedirects(true);
		connection.setRequestProperty("User-Agent", "NLP4J/1.0 (https://github.com/oyahiroki/nlp4j)");
		connection.setRequestProperty("Accept-Encoding", "identity");

		MessageDigest digest = expectedChecksum == null ? null : newDigest(algorithm);

		try {
			int status = connection.getResponseCode();
			if (status != HttpURLConnection.HTTP_OK) {
				throw new IOException("HTTP " + status + " from " + source);
			}

			long contentLength = connection.getContentLengthLong();
			if (expectedSize >= 0 && contentLength >= 0 && contentLength != expectedSize) {
				throw new IOException(
						"Unexpected Content-Length: " + contentLength + " (expected " + expectedSize + ")");
			}
			long total = expectedSize >= 0 ? expectedSize : contentLength;
			long received = 0;

			try (InputStream in = connection.getInputStream();
					OutputStream out = Files.newOutputStream(temp, StandardOpenOption.WRITE,
							StandardOpenOption.TRUNCATE_EXISTING)) {
				byte[] buffer = new byte[BUFFER_SIZE];
				int n;
				while ((n = in.read(buffer)) != -1) {
					if (total >= 0 && n > total - received) {
						throw new IOException("Downloaded file exceeds expected size: " + total);
					}
					out.write(buffer, 0, n);
					if (digest != null) {
						digest.update(buffer, 0, n);
					}
					received += n;
					if (progress != null) {
						progress.onProgress(received, total);
					}
				}
			}

			if (total >= 0 && received != total) {
				throw new IOException("Incomplete download: " + received + " of " + total + " bytes");
			}
			if (digest != null && !expectedChecksum.equals(hex(digest.digest()))) {
				throw new IOException("Downloaded file failed " + algorithm + " verification: " + source);
			}
		} finally {
			connection.disconnect();
		}
	}

	private static MessageDigest newDigest(String algorithm) {
		try {
			return MessageDigest.getInstance(algorithm);
		} catch (NoSuchAlgorithmException ex) {
			throw new IllegalArgumentException("Unsupported digest algorithm: " + algorithm, ex);
		}
	}

	private static String hex(byte[] bytes) {
		char[] digits = "0123456789abcdef".toCharArray();
		char[] result = new char[bytes.length * 2];
		for (int i = 0; i < bytes.length; i++) {
			int value = bytes[i] & 0xff;
			result[i * 2] = digits[value >>> 4];
			result[i * 2 + 1] = digits[value & 0x0f];
		}
		return new String(result);
	}

	/** Receives cumulative bytes and expected total bytes (-1 if unknown). */
	@FunctionalInterface
	public interface ProgressListener {
		void onProgress(long receivedBytes, long totalBytes);
	}

	public static final class Builder {

		private final URI source;
		private final Path destination;
		private long expectedSize = -1;
		private String algorithm;
		private String expectedChecksum;
		private boolean repairInvalid;
		private boolean offline;
		private int connectTimeoutMillis = 30_000;
		private int readTimeoutMillis = 120_000;
		private ProgressListener progress;

		private Builder(URI source, Path destination) {
			this.source = Objects.requireNonNull(source, "source");
			String scheme = source.getScheme();
			if (!("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme)) || source.getHost() == null
					|| source.getUserInfo() != null) {
				throw new IllegalArgumentException("A valid HTTP(S) URI is required");
			}
			this.destination = Objects.requireNonNull(destination, "destination").toAbsolutePath().normalize();
			if (this.destination.getFileName() == null) {
				throw new IllegalArgumentException("A file destination is required");
			}
			if (this.destination.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".nlp4j.lock")) {
				throw new IllegalArgumentException("Destination uses a reserved lock file suffix");
			}
		}

		private FileValidator validator;

		public Builder validator(FileValidator validator) {
			this.validator = validator;
			return this;
		}

		/** Optional exact expected size in bytes. */
		public Builder expectedSize(long bytes) {
			if (bytes < 0) {
				throw new IllegalArgumentException("Expected size cannot be negative");
			}
			this.expectedSize = bytes;
			return this;
		}

		/**
		 * Optional MD5 checksum, for legacy checksum-based integrity checks. Sets the
		 * checksum algorithm, replacing any previous checksum setting.
		 */
		public Builder md5(String expectedHex) {
			return checksum("MD5", expectedHex);
		}

		/**
		 * Optional SHA-256 checksum; preferred for new distribution manifests. Sets the
		 * checksum algorithm, replacing any previous checksum setting.
		 */
		public Builder sha256(String expectedHex) {
			return checksum("SHA-256", expectedHex);
		}

		private Builder checksum(String algorithm, String expectedHex) {
			String value = Objects.requireNonNull(expectedHex, "expectedHex").trim().toLowerCase(Locale.ROOT);
			if (!value.matches("[0-9a-f]+") || value.length() != newDigest(algorithm).getDigestLength() * 2) {
				throw new IllegalArgumentException("Invalid " + algorithm + " hexadecimal checksum");
			}
			this.algorithm = algorithm;
			this.expectedChecksum = value;
			return this;
		}

		/** Explicitly allow replacing a regular file that fails verification. */
		public Builder repairInvalid(boolean enabled) {
			this.repairInvalid = enabled;
			return this;
		}

		/** Only use an existing valid local file; never access the network. */
		public Builder offline(boolean enabled) {
			this.offline = enabled;
			return this;
		}

		public Builder connectTimeoutMillis(int millis) {
			if (millis <= 0) {
				throw new IllegalArgumentException("Connection timeout must be positive");
			}
			this.connectTimeoutMillis = millis;
			return this;
		}

		/** Read inactivity timeout, not an overall download deadline. */
		public Builder readTimeoutMillis(int millis) {
			if (millis <= 0) {
				throw new IllegalArgumentException("Read timeout must be positive");
			}
			this.readTimeoutMillis = millis;
			return this;
		}

		/**
		 * Sets an optional progress callback, invoked on the downloading thread as
		 * chunks are written. No callback is invoked for a cache hit.
		 */
		public Builder progress(ProgressListener listener) {
			this.progress = listener;
			return this;
		}

		public RemoteFileCache build() {
			return new RemoteFileCache(this);
		}
	}
}
