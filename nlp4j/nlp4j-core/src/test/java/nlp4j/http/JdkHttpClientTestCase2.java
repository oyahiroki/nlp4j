package nlp4j.http;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.GZIPOutputStream;

import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import junit.framework.TestCase;
import nlp4j.NlpServiceResponse;
import nlp4j.impl.DefaultNlpServiceResponse;

/**
 * Tests JdkHttpClient against a local HTTP server (no external network needed).
 */
public class JdkHttpClientTestCase2 extends TestCase {

    private HttpServer server;
    private String url;

    @Override
    protected void setUp() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

        server.createContext("/echo", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String query = exchange.getRequestURI().getRawQuery();
            exchange.getResponseHeaders().set("X-Test-Response", "ok");
            String reply = exchange.getRequestMethod() + "\n" +
                    (query == null ? "" : query) + "\n" +
                    exchange.getRequestHeaders().getFirst("Content-Type") + "\n" +
                    exchange.getRequestHeaders().getFirst("X-Test") + "\n" + body;
            reply(exchange, 200, reply.getBytes(StandardCharsets.UTF_8));
        });

        server.createContext("/fixed", exchange ->
                reply(exchange, 200, "abc".getBytes(StandardCharsets.UTF_8)));

        server.createContext("/chunked", exchange -> {
            try (exchange) {
                exchange.sendResponseHeaders(200, 0);
                exchange.getResponseBody().write("chunked".getBytes(StandardCharsets.UTF_8));
            }
        });

        server.createContext("/error", exchange ->
                reply(exchange, 404, "not found".getBytes(StandardCharsets.UTF_8)));

        server.createContext("/redirect", exchange -> {
            try (exchange) {
                exchange.getResponseHeaders().set("Location", "/fixed");
                exchange.sendResponseHeaders(302, -1);
            }
        });

        server.createContext("/gzip", exchange -> {
            ByteArrayOutputStream compressed = new ByteArrayOutputStream();
            try (GZIPOutputStream out = new GZIPOutputStream(compressed)) {
                out.write("圧縮データ".getBytes(StandardCharsets.UTF_8));
            }
            exchange.getResponseHeaders().set("Content-Encoding", "gzip");
            reply(exchange, 200, compressed.toByteArray());
        });

        server.createContext("/deflate", exchange -> {
            ByteArrayOutputStream compressed = new ByteArrayOutputStream();
            try (DeflaterOutputStream out = new DeflaterOutputStream(compressed)) {
                out.write("deflate".getBytes(StandardCharsets.UTF_8));
            }
            exchange.getResponseHeaders().set("Content-Encoding", "deflate");
            reply(exchange, 200, compressed.toByteArray());
        });

        server.createContext("/charset", exchange -> {
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=ISO-8859-1");
            reply(exchange, 200, "café".getBytes(StandardCharsets.ISO_8859_1));
        });

        server.createContext("/auth", exchange -> {
            String expected = "Basic " + Base64.getEncoder()
                    .encodeToString("test:secret".getBytes(StandardCharsets.UTF_8));
            if (!expected.equals(exchange.getRequestHeaders().getFirst("Authorization"))) {
                exchange.getResponseHeaders().set("WWW-Authenticate", "Basic realm=\"nlp4j\"");
                reply(exchange, 401, new byte[0]);
            } else {
                reply(exchange, 200, "authenticated".getBytes(StandardCharsets.UTF_8));
            }
        });

        server.createContext("/set-cookie", exchange -> {
            exchange.getResponseHeaders().set("Set-Cookie", "session=test; Path=/");
            reply(exchange, 200, "ok".getBytes(StandardCharsets.UTF_8));
        });

        server.createContext("/cookie", exchange ->
                reply(exchange, 200, String.valueOf(exchange.getRequestHeaders().getFirst("Cookie"))
                        .getBytes(StandardCharsets.UTF_8)));

        server.start();
        url = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @Override
    protected void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    private static void reply(HttpExchange exchange, int status, byte[] data) throws IOException {
        try (exchange) {
            if (!exchange.getResponseHeaders().containsKey("Content-Type")) {
                exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
            }
            exchange.sendResponseHeaders(status, data.length == 0 ? -1 : data.length);
            if (data.length > 0) {
                exchange.getResponseBody().write(data);
            }
        }
    }

    public void testGetAndQuery() throws Exception {
        try (JdkHttpClient client = new JdkHttpClient()) {
            assertEquals("abc", client.get(url + "/fixed").getOriginalResponseBody());
            assertTrue(client.get(url + "/echo", Map.of("q", "a b"))
                    .getOriginalResponseBody().contains("q=a%20b"));

            DefaultNlpServiceResponse response = client.get(
                    url + "/echo?existing=%2F#fragment", Map.of("X-Test", "yes"),
                    Map.of("q", "東京 a+b&"));

            assertEquals(200, response.getResponseCode());
            assertTrue(response.getOriginalResponseBody().contains(
                    "existing=%2F&q=%E6%9D%B1%E4%BA%AC%20a%2Bb%26"));
            assertTrue(response.getOriginalResponseBody().contains("\nyes\n"));
            assertEquals("ok", response.getHeadersAsMultiMap().get("x-test-response").get(0));
        }
    }

    public void testJsonRequests() throws Exception {
        String json = "{\"text\":\"こんにちは\"}";
        try (JdkHttpClient client = new JdkHttpClient()) {
            assertBody("GET", json, client.get(url + "/echo", json));
            assertBody("GET", json, client.get(url + "/echo", Map.of("X-Test", "yes"), json));
            assertBody("POST", json, client.post(url + "/echo", json));
            assertBody("POST", json, client.post(url + "/echo", Map.of("X-Test", "yes"), json));
            assertBody("PUT", json, client.put(url + "/echo", json));
            assertBody("PUT", json, client.put(url + "/echo", Map.of("X-Test", "yes"), json));
            assertBody("DELETE", json, client.delete(url + "/echo", json));
            assertBody("DELETE", json, client.delete(url + "/echo", Map.of("X-Test", "yes"), json));

            NlpServiceResponse custom = client.post(url + "/echo",
                    Map.of("Content-Type", "application/custom+json"), json);
            assertTrue(custom.getOriginalResponseBody().contains("application/custom+json"));
        }
    }

    private static void assertBody(String method, String json, NlpServiceResponse response) {
        assertEquals(200, response.getResponseCode());
        String text = response.getOriginalResponseBody();
        assertTrue(text.startsWith(method + "\n"));
        assertTrue(text.contains("application/json"));
        assertTrue(text.endsWith("\n" + json));
    }

    public void testFormPost() throws Exception {
        try (JdkHttpClient client = new JdkHttpClient()) {
            String text = client.post(url + "/echo", Map.of("q", "東京 a+b&"))
                    .getOriginalResponseBody();
            assertTrue(text.contains("application/x-www-form-urlencoded"));
            assertTrue(text.endsWith("q=%E6%9D%B1%E4%BA%AC+a%2Bb%26"));
        }
    }

    public void testStreams() throws Exception {
        try (JdkHttpClient client = new JdkHttpClient()) {
            try (InputStream in = client.getInputStream(url + "/fixed", null)) {
                assertEquals(3L, client.getContentLength());
                assertEquals("abc", new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
            try (InputStream in = client.getInputStream(url + "/chunked", null)) {
                assertEquals(-1L, client.getContentLength());
                assertEquals("chunked", new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
            JsonObject json = new JsonObject();
            json.addProperty("text", "日本語");
            try (InputStream in = client.getInputStreamPost(url + "/echo",
                    Map.of("q", "a b"), Map.of("X-Test", "yes"), json)) {
                String body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                assertTrue(client.getContentLength() > 0);
                assertTrue(body.startsWith("POST\nq=a%20b\n"));
                assertTrue(body.endsWith(json.toString()));
            }
        }
    }

    public void testHttpErrorAndRedirect() throws Exception {
        try (JdkHttpClient client = new JdkHttpClient()) {
            assertEquals("abc", client.get(url + "/redirect").getOriginalResponseBody());
            assertEquals(404, client.get(url + "/error").getResponseCode());
            try (InputStream ignored = client.getInputStream(url + "/error", null)) {
                fail("HttpException expected");
            } catch (HttpException e) {
                assertEquals(404, e.getResponseCode());
                assertEquals(-1L, client.getContentLength());
            }
        }
    }

    public void testCompressionAndCharset() throws Exception {
        try (JdkHttpClient client = new JdkHttpClient()) {
            assertEquals("圧縮データ", client.get(url + "/gzip").getOriginalResponseBody());
            assertEquals("deflate", client.get(url + "/deflate").getOriginalResponseBody());
            assertEquals("café", client.get(url + "/charset").getOriginalResponseBody());
            try (InputStream in = client.getInputStream(url + "/gzip", null)) {
                assertEquals(-1L, client.getContentLength());
                assertEquals("圧縮データ", new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
    }

    public void testAuthenticationAndCookies() throws Exception {
        try (JdkHttpClient client = new JdkHttpClient()) {
            assertEquals(401, client.get(url + "/auth").getResponseCode());
            client.get(url + "/set-cookie");
            assertTrue(client.get(url + "/cookie").getOriginalResponseBody().contains("session=test"));
        }

        try (JdkHttpClient client = new JdkHttpClient("test", "secret",
                "http", "127.0.0.1", server.getAddress().getPort())) {
            assertEquals("authenticated", client.get(url + "/auth").getOriginalResponseBody());
        }

        // A different configured port must not receive the credentials.
        int otherPort = server.getAddress().getPort() == 65535 ? 65534 : server.getAddress().getPort() + 1;
        try (JdkHttpClient client = new JdkHttpClient("test", "secret",
                "http", "127.0.0.1", otherPort)) {
            // JDK can surface an unanswered authentication challenge as IOException.
            try {
                assertEquals(401, client.get(url + "/auth").getResponseCode());
            } catch (IOException expected) {
                // No credentials were available for this origin.
            }
        }
    }
}
