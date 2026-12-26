// SPDX-License-Identifier: Apache-2.0
package nlp4j.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class RemoteFileCacheSmokeTest {

	@Rule
	public TemporaryFolder temp = new TemporaryFolder();

	@Test
	public void testGet() throws IOException {
		URI url = URI.create("https://test.nlp4j.org/test.txt");
		Path dest = temp.getRoot().toPath().resolve("test.txt");

		// Download the file if it does not exist.
		assertFalse(Files.exists(dest));
		Path file = RemoteFileCache.get(url, dest);

		assertEquals(dest.toAbsolutePath().normalize(), file);
		assertTrue(Files.isRegularFile(file));
		assertTrue(Files.size(file) > 0);

		// Verify and reuse the cached file without downloading it again.
		String md5 = MD5Utils.md5(file.toFile());
		System.err.println(md5);
		Path cached = RemoteFileCache.builder(url, dest).md5(md5)
				.progress((received, total) -> fail("Unexpected download")).build().get();

		assertEquals(file, cached);
	}

	@Test
	public void testGet2() throws IOException {
		URI url = URI.create("https://test.nlp4j.org/test.txt");
		Path dest = temp.getRoot().toPath().resolve("test.txt");

		// Download the file if it does not exist.
		assertFalse(Files.exists(dest));
		Path file = RemoteFileCache.get(url, dest, "098f6bcd4621d373cade4e832627b4f6");

		assertEquals(dest.toAbsolutePath().normalize(), file);
		assertTrue(Files.isRegularFile(file));
		assertTrue(Files.size(file) > 0);

		// Verify and reuse the cached file without downloading it again.
		String md5 = MD5Utils.md5(file.toFile());
		System.err.println(md5);
		Path cached = RemoteFileCache.builder(url, dest).md5(md5)
				.progress((received, total) -> fail("Unexpected download")).build().get();

		assertEquals(file, cached);
	}

	@Test
	public void testInvalidMd5() throws IOException {

		URI url = URI.create("https://test.nlp4j.org/test.txt");
		Path dest = temp.getRoot().toPath().resolve("test.txt");

		// Prepare a local file with an invalid checksum.
		Files.write(dest, new byte[] { 1, 2, 3 });

		assertThrows(IOException.class, () -> {
			RemoteFileCache.get(url, dest, "098f6bcd4621d373cade4e832627b4f6");
		});
	}
}