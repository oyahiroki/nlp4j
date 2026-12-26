/*
 * Copyright (C) 2026 Hiroki OYA
 *
 * Licensed under the Apache License, Version 2.0
 */
package nlp4j.http;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.zip.GZIPInputStream;
import java.util.zip.InflaterInputStream;

/**
 * 
 * @since 1.3.7.15
 */
public class HttpUtils {

	// Java 17: HttpClient is not AutoCloseable. Reuse one client for HTTP
	// operations and close each response InputStream instead.
	private static final java.net.http.HttpClient CLIENT = java.net.http.HttpClient.newBuilder()
			.version(java.net.http.HttpClient.Version.HTTP_1_1)
			.followRedirects(java.net.http.HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(30)).build();

	/**
	 * 指定された URL にアクセスし、HTTP ステータスコードが 200 (OK) であるかどうかを判定します。
	 * <p>
	 * まず HEAD リクエストを送信し、サーバーが HEAD メソッドをサポートしていない場合 （HTTP 405 または 501 を返す場合）には GET
	 * リクエストで再試行します。 例外が発生した場合やステータスコードが 200 以外の場合は false を返します。
	 * </p>
	 *
	 * Determines whether the given URL responds with HTTP status code 200 (OK).
	 * <p>
	 * This method first tries a HEAD request. If the server does not support the
	 * HEAD method (i.e., returns HTTP 405 or 501), it falls back to a GET request.
	 * Returns false if an exception occurs or if the status code is not 200.
	 * </p>
	 *
	 * @param url チェック対象の URL The URL to be checked
	 * @return ステータスコードが 200 の場合は true、それ以外またはエラー時は false {@code true} if the status
	 *         code is 200, otherwise {@code false}
	 * @since 1.3.7.19
	 */
	public static boolean isStatus200(String url) {
		try {
			int status = getStatus(url, "HEAD");
			if (status == 405 || status == 501) {
				status = getStatus(url, "GET");
			}
			return status == 200;
		} catch (IOException | RuntimeException e) {
			return false;
		}
	}

	private static int getStatus(String url, String method) throws IOException {
		HttpResponse<InputStream> response = send(url, method);
		// Only the status is needed. Do not buffer a potentially large GET body.
		try (InputStream in = response.body()) {
			return response.statusCode();
		}
	}

	/**
	 * <pre>
	 * HTML Example:
	 * &lt;img src="data:image/jpeg;base64,iVBORw0KGgoAAAANSUhEUgAAA..." alt="Image"&gt;
	 * </pre>
	 * 
	 * @param url
	 * @return Pair of {@code (mimeType, base64data)}
	 * @throws IOException : url response is not image
	 * @since 1.3.7.15
	 */
	static public Base64Response fetchImageAsBase64(String url) throws IOException {
		HttpResponse<InputStream> response = get(url);
		try (InputStream in = response.body()) {
			requireSuccess(url, response);
			String mimeType = response.headers().firstValue("Content-Type").orElse("");
			if (!mimeType.trim().toLowerCase(Locale.ROOT).startsWith("image/")) {
				throw new IOException("not_image_url: " + mimeType + ", " + url);
			}

			byte[] imageBytes;
			try (InputStream decoded = decodeBody(response)) {
				imageBytes = decoded.readAllBytes();
			}
			return new Base64Response(mimeType, Base64.getEncoder().encodeToString(imageBytes));
		}
	}

	/**
	 * Validates an absolute HTTP(S) URL without decoding escaped path components.
	 */
	static URI parseHttpUri(String url) throws IOException {
		try {
			URI uri = URI.create(url);
			String scheme = uri.getScheme();
			if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
				throw new IllegalArgumentException("Unsupported URL scheme");
			}
			if (uri.getHost() == null) {
				throw new IllegalArgumentException("Missing HTTP host");
			}
			return uri;
		} catch (IllegalArgumentException | NullPointerException e) {
			throw new IOException("Invalid HTTP URL: " + url, e);
		}
	}

	/**
	 * Shared GET implementation. The caller must close the response body.
	 */
	static HttpResponse<InputStream> get(String url) throws IOException {
		return send(url, "GET");
	}

	private static HttpResponse<InputStream> send(String url, String method) throws IOException {
		try {
			HttpRequest request = HttpRequest.newBuilder(parseHttpUri(url)).header("Accept-Encoding", "gzip, deflate")
					.method(method, HttpRequest.BodyPublishers.noBody()).build();
			return CLIENT.send(request, BodyHandlers.ofInputStream());
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IOException("HTTP request interrupted", e);
		} catch (IllegalArgumentException e) {
			throw new IOException("Invalid HTTP request: " + url, e);
		}
	}

	/**
	 * The caller owns and closes the response body even if this method throws.
	 */
	static void requireSuccess(String url, HttpResponse<?> response) throws IOException {
		int status = response.statusCode();
		if (status < 200 || status >= 300) {
			throw new IOException("Unexpected response status: " + status + ", URL: " + url);
		}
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

	/**
	 * Returns the length of the decoded body, or -1 when unknown. Content-Length
	 * for compressed HTTP bodies describes encoded bytes.
	 */
	static long contentLength(HttpResponse<?> response) {
		if (response.statusCode() == 204 || response.statusCode() == 205) {
			return 0;
		}
		if (!contentEncodings(response).isEmpty()) {
			return -1;
		}
		try {
			return Math.max(-1, response.headers().firstValueAsLong("Content-Length").orElse(-1));
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	/**
	 * Decodes HTTP content codings (not the file's media type). The caller must
	 * close both the response body and the returned stream.
	 */
	static InputStream decodeBody(HttpResponse<InputStream> response) throws IOException {
		InputStream in = response.body();
		if (response.statusCode() == 204 || response.statusCode() == 205) {
			return in;
		}
		try {
			List<String> encodings = contentEncodings(response);
			for (int i = encodings.size() - 1; i >= 0; i--) {
				switch (encodings.get(i)) {
				case "gzip":
				case "x-gzip":
					in = new GZIPInputStream(in);
					break;
				case "deflate":
					in = new InflaterInputStream(in);
					break;
				default:
					throw new IOException("Unsupported Content-Encoding: " + encodings.get(i));
				}
			}
			return in;
		} catch (IOException | RuntimeException e) {
			try {
				in.close();
			} catch (IOException closeError) {
				e.addSuppressed(closeError);
			}
			throw e;
		}
	}

}
