/*
 * Copyright (C) 2026 Hiroki OYA
 *
 * Licensed under the Apache License, Version 2.0
 */
package nlp4j.http;

import java.io.IOException;
import java.io.InputStream;
import java.net.Authenticator;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.PasswordAuthentication;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;
import java.util.zip.InflaterInputStream;

import com.google.gson.JsonObject;

import nlp4j.NlpServiceResponse;
import nlp4j.impl.DefaultNlpServiceResponse;

/**
 * An implementation of NLP4J's HTTP client using the JDK standard HTTP API.
 *
 * <p>
 * Requires Java 21 or later. No Apache HttpComponents dependency is needed by
 * this implementation. A client instance reuses its connections and cookies.
 * Close every returned input stream before closing the client.
 * </p>
 *
 * <p>
 * As in the original interface, getContentLength() describes the most recent
 * streaming request. Do not rely on this value across concurrent requests.
 * </p>
 */
final class JdkHttpClient implements HttpClient {

	private static final String JSON = "application/json";
	private static final String FORM = "application/x-www-form-urlencoded";
	private static final Pattern CHARSET = Pattern.compile("(?:^|;)\\s*charset\\s*=\\s*(?:\"([^\"]+)\"|([^;\\s]+))",
			Pattern.CASE_INSENSITIVE);

	private final java.net.http.HttpClient client;
	private volatile long contentLength = -1;

	/**
	 * Creates a client with no configured credentials.
	 */
	JdkHttpClient() {
		this(newClientBuilder());
	}

	/**
	 * Creates a client with host-scoped HTTP Basic authentication. Credentials are
	 * supplied only for server challenges matching the configured protocol, host
	 * and port, never for proxy challenges.
	 *
	 * @param user     the user name
	 * @param password the password
	 * @param protocol http or https
	 * @param hostname the target host
	 * @param port     the target port, or -1 for the default protocol port
	 */
	protected JdkHttpClient(String user, String password, String protocol, String hostname, int port) {
		this(newClientBuilder().authenticator(basicAuthenticator(user, password, protocol, hostname, port)));
	}

	private JdkHttpClient(java.net.http.HttpClient.Builder builder) {
		this.client = builder.build();
	}

	private static java.net.http.HttpClient.Builder newClientBuilder() {
		return java.net.http.HttpClient.newBuilder().version(java.net.http.HttpClient.Version.HTTP_1_1)
				.followRedirects(java.net.http.HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(30))
				.cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ORIGINAL_SERVER));
	}

	private static Authenticator basicAuthenticator(String user, String password, String protocol, String hostname,
			int port) {
		Objects.requireNonNull(user, "user");
		Objects.requireNonNull(password, "password");
		Objects.requireNonNull(protocol, "protocol");
		Objects.requireNonNull(hostname, "hostname");

		if (!"http".equalsIgnoreCase(protocol) && !"https".equalsIgnoreCase(protocol)) {
			throw new IllegalArgumentException("Unsupported protocol: " + protocol);
		}
		if (hostname.isBlank() || (port != -1 && (port < 1 || port > 65535))) {
			throw new IllegalArgumentException("Invalid authentication host or port");
		}

		final int effectivePort = port == -1 ? ("https".equalsIgnoreCase(protocol) ? 443 : 80) : port;
		final char[] secret = password.toCharArray();

		return new Authenticator() {
			@Override
			protected PasswordAuthentication getPasswordAuthentication() {
				if (getRequestorType() == RequestorType.SERVER && "Basic".equalsIgnoreCase(getRequestingScheme())
						&& protocol.equalsIgnoreCase(getRequestingProtocol())
						&& hostname.equalsIgnoreCase(getRequestingHost()) && effectivePort == getRequestingPort()) {
					return new PasswordAuthentication(user, secret);
				}
				return null;
			}
		};
	}

	@Override
	public void close() throws IOException {
		client.close();
	}

	// GET

	@Override
	public DefaultNlpServiceResponse get(String url) throws IOException {
		return get(url, null, (Map<String, String>) null);
	}

	@Override
	public NlpServiceResponse get(String url, Map<String, String> params) throws IOException {
		return get(url, null, params);
	}

	@Override
	public DefaultNlpServiceResponse get(String url, Map<String, String> headers, Map<String, String> params)
			throws IOException {
		return request(createRequest("GET", url, headers, params, null, null));
	}

	@Override
	public DefaultNlpServiceResponse get(String url, Map<String, String> headers, String jsonRequestBody)
			throws IOException {
		return request(createRequest("GET", url, headers, null, jsonRequestBody, JSON));
	}

	@Override
	public NlpServiceResponse get(String url, String jsonBody) throws IOException {
		return get(url, null, jsonBody);
	}

	// POST

	@Override
	public DefaultNlpServiceResponse post(String url, Map<String, String> requestParams) throws IOException {
		return request(createRequest("POST", url, null, null, encodeParameters(requestParams, true), FORM));
	}

	@Override
	public DefaultNlpServiceResponse post(String url, Map<String, String> headers, String jsonRequestBody)
			throws IOException {
		return request(createRequest("POST", url, headers, null, jsonRequestBody, JSON));
	}

	@Override
	public NlpServiceResponse post(String url, String json) throws IOException {
		return post(url, null, json);
	}

	// PUT

	@Override
	public NlpServiceResponse put(String url, Map<String, String> headers, String jsonRequestBody) throws IOException {
		return request(createRequest("PUT", url, headers, null, jsonRequestBody, JSON));
	}

	@Override
	public NlpServiceResponse put(String url, String json) throws IOException {
		return put(url, null, json);
	}

	// DELETE

	@Override
	public NlpServiceResponse delete(String url, Map<String, String> headers, String jsonRequestBody)
			throws IOException {
		return request(createRequest("DELETE", url, headers, null, jsonRequestBody, JSON));
	}

	@Override
	public NlpServiceResponse delete(String url, String json) throws IOException {
		return delete(url, null, json);
	}

	// Streaming requests

	@Override
	public long getContentLength() {
		return contentLength;
	}

	@Override
	public InputStream getInputStream(String url, Map<String, String> params) throws IOException {
		contentLength = -1;
		return requestStream(url, createRequest("GET", url, null, params, null, null));
	}

	@Override
	public InputStream getInputStreamPost(String url, Map<String, String> params, Map<String, String> headers,
			JsonObject requestBody) throws IOException {
		contentLength = -1;
		String json = requestBody == null ? null : requestBody.toString();
		return requestStream(url, createRequest("POST", url, headers, params, json, JSON));
	}

	/**
	 * Builds a request without relying on Apache's URIBuilder or StringEntity.
	 * Method names and request bodies are independent, preserving support for GET
	 * and DELETE requests with bodies.
	 */
	private static HttpRequest createRequest(String method, String url, Map<String, String> headers,
			Map<String, String> params, String body, String contentType) throws IOException {
		try {
			HttpRequest.Builder builder = HttpRequest.newBuilder(buildUri(url, params));

			if (headers != null) {
				headers.forEach(builder::header);
			}
			if (body != null && contentType != null && !hasHeader(headers, "Content-Type")) {
				builder.header("Content-Type", contentType + "; charset=UTF-8");
			}
			if (!hasHeader(headers, "Accept-Encoding")) {
				builder.header("Accept-Encoding", "gzip, deflate");
			}

			BodyPublisher publisher = body == null ? BodyPublishers.noBody()
					: BodyPublishers.ofString(body, StandardCharsets.UTF_8);

			// No per-request timeout: large downloads and long-running NLP
			// services may need more time than ordinary API calls.
			return builder.method(method, publisher).build();
		} catch (IllegalArgumentException | NullPointerException e) {
			throw new IOException("Invalid HTTP request", e);
		}
	}

	private static boolean hasHeader(Map<String, String> headers, String name) {
		return headers != null && headers.keySet().stream().anyMatch(name::equalsIgnoreCase);
	}

	/**
	 * Appends encoded parameters without double-encoding an existing query. URI
	 * fragments are not sent to HTTP servers.
	 */
	private static URI buildUri(String url, Map<String, String> params) throws IOException {
		URI uri = URI.create(url);
		String ascii = uri.toASCIIString();
		int fragmentIndex = ascii.indexOf('#');
		if (fragmentIndex >= 0) {
			ascii = ascii.substring(0, fragmentIndex);
		}

		String query = encodeParameters(params, false);
		if (!query.isEmpty()) {
			if (uri.getRawQuery() == null) {
				ascii += "?";
			} else if (!uri.getRawQuery().isEmpty()) {
				ascii += "&";
			}
			ascii += query;
		}
		return URI.create(ascii);
	}

	/**
	 * Encodes UTF-8 query parameters or application/x-www-form-urlencoded data. A
	 * null parameter value is represented as a name without an equals sign.
	 */
	private static String encodeParameters(Map<String, String> params, boolean form) throws IOException {
		if (params == null || params.isEmpty()) {
			return "";
		}

		StringJoiner joiner = new StringJoiner("&");
		for (Map.Entry<String, String> entry : params.entrySet()) {
			if (entry.getKey() == null) {
				throw new IOException("HTTP parameter name must not be null");
			}
			String name = encode(entry.getKey(), form);
			String value = entry.getValue();
			joiner.add(value == null ? name : name + "=" + encode(value, form));
		}
		return joiner.toString();
	}

	private static String encode(String value, boolean form) {
		String encoded = URLEncoder.encode(value, StandardCharsets.UTF_8);
		return form ? encoded : encoded.replace("+", "%20");
	}

	private HttpResponse<InputStream> send(HttpRequest request) throws IOException {
		try {
			return client.send(request, BodyHandlers.ofInputStream());
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IOException("HTTP request interrupted", e);
		}
	}

	/**
	 * Returns status and body for successful and unsuccessful HTTP responses. Only
	 * transport or decoding failures are raised as IOExceptions.
	 */
	private DefaultNlpServiceResponse request(HttpRequest request) throws IOException {
		HttpResponse<InputStream> response = send(request);

		try (InputStream body = decode(response)) {
			Charset charset = responseCharset(response);
			String text = new String(body.readAllBytes(), charset);
			DefaultNlpServiceResponse result = new DefaultNlpServiceResponse(response.statusCode(), text);

			Map<String, List<String>> headers = new LinkedHashMap<>();
			response.headers().map().forEach((name, values) -> headers.put(name, new ArrayList<>(values)));
			result.setHeaders(headers);

			// A normalized header representation, not the raw wire format.
			StringBuilder headerText = new StringBuilder();
			headers.forEach((name, values) -> values
					.forEach(value -> headerText.append(name).append(": ").append(value).append("\r\n")));
			result.setHeaders(headerText.toString());

			return result;
		}
	}

	/**
	 * Returns a streaming response. The caller owns the returned stream. Non-2xx
	 * responses close their bodies before HttpException is raised.
	 */
	private InputStream requestStream(String url, HttpRequest request) throws IOException {
		HttpResponse<InputStream> response = send(request);
		int status = response.statusCode();

		if (status < 200 || status >= 300) {
			HttpException error = new HttpException(url, status);
			try {
				response.body().close();
			} catch (IOException e) {
				error.addSuppressed(e);
			}
			throw error;
		}

		InputStream body = decode(response);
		// Content-Length refers to encoded bytes; it cannot be used as the
		// size of a decoded gzip/deflate stream.
		contentLength = hasContentEncoding(response) ? -1 : readContentLength(response);
		return body;
	}

	private static long readContentLength(HttpResponse<?> response) {
		try {
			return response.headers().firstValueAsLong("Content-Length").orElse(-1);
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	private static Charset responseCharset(HttpResponse<?> response) {
		String type = response.headers().firstValue("Content-Type").orElse("");
		Matcher matcher = CHARSET.matcher(type);
		if (matcher.find()) {
			String name = matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
			try {
				return Charset.forName(name);
			} catch (IllegalArgumentException ignored) {
				// Unknown/invalid charset: fall back to UTF-8.
			}
		}
		return StandardCharsets.UTF_8;
	}

	private static List<String> contentEncodings(HttpResponse<?> response) {
		List<String> encodings = new ArrayList<>();
		for (String value : response.headers().allValues("Content-Encoding")) {
			for (String token : value.split(",")) {
				String encoding = token.trim().toLowerCase(Locale.ROOT);
				if (!encoding.isEmpty() && !"identity".equals(encoding)) {
					encodings.add(encoding);
				}
			}
		}
		return encodings;
	}

	private static boolean hasContentEncoding(HttpResponse<?> response) {
		return !contentEncodings(response).isEmpty();
	}

	/**
	 * JDK HttpClient does not automatically decompress response bodies. Decode
	 * standard gzip and zlib-wrapped deflate content encodings. Response bodies are
	 * still streamed rather than buffered here.
	 */
	private static InputStream decode(HttpResponse<InputStream> response) throws IOException {
		InputStream body = response.body();
		int status = response.statusCode();
		if (status == 204 || status == 304 || status == 205) {
			return body;
		}
		try {
			List<String> encodings = contentEncodings(response);
			for (int i = encodings.size() - 1; i >= 0; i--) {
				String encoding = encodings.get(i);
				switch (encoding) {
				case "gzip", "x-gzip":
					body = new GZIPInputStream(body);
					break;
				case "deflate":
					body = new InflaterInputStream(body);
					break;
				default:
					throw new IOException("Unsupported Content-Encoding: " + encoding);
				}
			}
			return body;
		} catch (IOException | RuntimeException e) {
			try {
				body.close();
			} catch (IOException closeError) {
				e.addSuppressed(closeError);
			}
			throw e;
		}
	}
}
