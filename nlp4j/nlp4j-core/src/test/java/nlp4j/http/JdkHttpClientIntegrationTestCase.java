package nlp4j.http;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import junit.framework.TestCase;
import nlp4j.NlpServiceResponse;

/**
 * Live HTTP integration tests using the NLP4J test server.
 *
 * <p>
 * Override the target URL with {@code -Dnlp4j.http.test.url=...}. The default
 * endpoint is a static text resource, not an echo API.
 * </p>
 *
 * <p>
 * A POST request can legitimately return 405 or 501 if the server does not
 * support that method. To require a specific status, set
 * {@code -Dnlp4j.http.test.post.status=200} (or the expected status).
 * </p>
 */
public class JdkHttpClientIntegrationTestCase extends TestCase {

	private static final String TEST_URL = System.getProperty("nlp4j.http.test.url", "https://test.nlp4j.org/test.txt");

	private static final String JSON = "{\"test\":\"This is test.\"}";

	public void testGetString() throws IOException {
		try (HttpClient client = new JdkHttpClient()) {
			NlpServiceResponse response = client.get(TEST_URL);
			assertGetResponse(response);
			System.err.println(response.getOriginalResponseBody());
		}
	}

	public void testGetStringMapOfStringString() throws IOException {
		Map<String, String> params = Map.of("param1", "value1");
		try (HttpClient client = new JdkHttpClient()) {
			NlpServiceResponse response = client.get(TEST_URL, params);
			assertGetResponse(response);
			System.err.println(response.getOriginalResponseBody());
		}
	}

	public void testGetWithHeadersAndParameters() throws IOException {
		Map<String, String> headers = Map.of("X-NLP4J-Test", "JdkHttpClient");
		Map<String, String> params = Map.of("param1", "日本語 a+b&");
		try (HttpClient client = new JdkHttpClient()) {
			NlpServiceResponse response = client.get(TEST_URL, headers, params);
			assertGetResponse(response);
			System.err.println(response.getOriginalResponseBody());
		}
	}

	public void testGetInputStream() throws IOException {
		try (HttpClient client = new JdkHttpClient();
				InputStream in = client.getInputStream(TEST_URL, Map.of("param1", "value1"))) {
			byte[] body = in.readAllBytes();
			assertTrue("Expected non-empty response body", body.length > 0);
			System.err.println(new String(body, StandardCharsets.UTF_8));
		}
	}

	public void testGetContentLength() throws IOException {
		try (HttpClient client = new JdkHttpClient(); InputStream in = client.getInputStream(TEST_URL, null)) {
			long length = client.getContentLength();
			byte[] body = in.readAllBytes();

			assertTrue("Expected non-empty response body", body.length > 0);
			if (length == -1) {
				// A compressed or chunked response can have no decoded length.
				System.err.println("Content-Length: unknown");
			} else {
				assertEquals("Content-Length must match received bytes", length, (long) body.length);
				System.err.println("Content-Length: " + length);
			}
		}
	}

	public void testPostStringMapOfStringStringString() throws IOException {
		Map<String, String> headers = Map.of("X-NLP4J-Test", "JdkHttpClient");
		try (HttpClient client = new JdkHttpClient()) {
			NlpServiceResponse response = client.post(TEST_URL, headers, JSON);
			assertPostResponse(response);
			System.err.println(response.getOriginalResponseBody());
		}
	}

	public void testPostStringString() throws IOException {
		try (HttpClient client = new JdkHttpClient()) {
			NlpServiceResponse response = client.post(TEST_URL, JSON);
			assertPostResponse(response);
			System.err.println(response.getOriginalResponseBody());
		}
	}

	private static void assertGetResponse(NlpServiceResponse response) {
		assertNotNull("Expected an HTTP response", response);
		assertEquals("GET must return HTTP 200", 200, response.getResponseCode());
		assertNotNull("Expected a response body", response.getOriginalResponseBody());
		assertTrue("Expected non-empty text", !response.getOriginalResponseBody().isEmpty());
	}

	private static void assertPostResponse(NlpServiceResponse response) {
		assertNotNull("Expected an HTTP response", response);
		int status = response.getResponseCode();
		String expected = System.getProperty("nlp4j.http.test.post.status");

		if (expected != null) {
			assertEquals("Unexpected POST response status", Integer.parseInt(expected), status);
		} else {
			// This smoke test checks that a real HTTP response is received.
			// A static endpoint need not accept or echo the JSON payload.
			assertTrue("Unexpected POST response status: " + status,
					(status >= 200 && status < 300) || status == 405 || status == 501);
		}
		if (status == 405 || status == 501) {
			System.err.println("POST not supported by the endpoint (HTTP " + status + ")");
		} else {
			System.err.println("POST response status: " + status);
		}
	}
}
