/*
 * Copyright (C) 2026 Hiroki OYA
 *
 * Licensed under the Apache License, Version 2.0
 */
package nlp4j.http;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.invoke.MethodHandles;
import java.net.URI;
import java.net.http.HttpResponse;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * <p>
 * A utility class for downloading files from a given URL using the JDK standard
 * HTTP client. Supports optional progress listener callbacks for tracking
 * download progress.
 * </p>
 * <p>
 * 指定したURLからファイルをダウンロードするためのユーティリティクラスです。 JDK 標準の HTTP クライアント
 * を使用し、進捗状況を通知するリスナーをオプションでサポートします。
 * </p>
 */
public class FileDownloader {

	static private final Logger logger = LogManager.getLogger(MethodHandles.lookup().lookupClass());

	/**
	 * <p>
	 * A listener interface for receiving progress updates during file download.
	 * </p>
	 * <p>
	 * ファイルダウンロード中の進捗更新を受け取るためのリスナーインターフェースです。
	 * </p>
	 */
	@FunctionalInterface
	public interface DownloadProgressListener {
		/**
		 * Called when the download starts. <br>
		 * ダウンロード開始時に呼び出されます。
		 *
		 * @param url        URL to be downloaded. / ダウンロード対象のURL
		 * @param totalBytes Total bytes to read (-1 if unknown). / 総バイト数（不明な場合は -1）
		 */
		default void onStart(String url, long totalBytes) {
		}

		/**
		 * Called to report download progress. <br>
		 * ダウンロード進捗を通知するために呼び出されます。
		 *
		 * @param bytesRead  Total bytes read so far. / これまでに読み込まれた総バイト数
		 * @param totalBytes Total bytes to read (-1 if unknown). / 総バイト数（不明な場合は -1）
		 * @param percent    Download percentage (-1 if total size unknown). /
		 *                   ダウンロードの進捗率（総サイズ不明時は -1）
		 */
		void onProgress(long bytesRead, long totalBytes, double percent);

		/**
		 * Called when the download completes successfully. <br>
		 * ダウンロードが正常に完了したときに呼び出されます。
		 *
		 * @param file Output file that was downloaded. / ダウンロードされた出力ファイル
		 */
		default void onComplete(File file) {
		}
	}

	/**
	 * Downloads a file from the given URL to the current working directory. <br>
	 * 指定URLからファイルをカレントディレクトリにダウンロードします。
	 *
	 * @param url URL string to download from. / ダウンロード元のURL文字列
	 * @throws IOException if an error occurs. / エラーが発生した場合
	 */
	static public void download(String url) throws IOException {
		URI uri = HttpUtils.parseHttpUri(url);
		String path = uri.getRawPath();
		String fileName = path == null ? "" : path.substring(path.lastIndexOf('/') + 1);
		// Ignore query strings and fragments; do not decode escaped slashes.
		if (fileName.isEmpty() || ".".equals(fileName) || "..".equals(fileName)) {
			throw new IOException("file name is empty or invalid");
		}
		download(url, new File(fileName), false, null);
	}

	/**
	 * Downloads a file from the given URL to the specified output file. <br>
	 * 指定URLから指定された出力ファイルにダウンロードします。
	 *
	 * @param url       URL string to download from. / ダウンロード元のURL文字列
	 * @param outFile   Output file path. / 出力ファイルのパス
	 * @param overwrite If {@code true}, overwrite existing file. /
	 *                  {@code true}の場合、既存ファイルを上書き
	 * @throws IOException if an error occurs. / エラーが発生した場合
	 */
	public static void download(String url, File outFile, boolean overwrite) throws IOException {
		download(url, outFile, overwrite, null);
	}

	/**
	 * Downloads a file from the given URL to the specified output file, optionally
	 * reporting progress via the provided listener. <br>
	 * 指定URLから指定された出力ファイルにダウンロードし、オプションでリスナーを通じて進捗を通知します。 <br>
	 * If Content-Length is unknown, progress is reported every fixed number of
	 * bytes (default: 1MB). <br>
	 * Content-Length が不明な場合は、一定バイトごと（デフォルト: 1MB）に進捗を通知します。
	 *
	 * @param url       URL string to download from. / ダウンロード元のURL文字列
	 * @param outFile   Output file path. / 出力ファイルのパス
	 * @param overwrite If {@code true}, overwrite existing file. /
	 *                  {@code true}の場合、既存ファイルを上書き
	 * @param listener  Progress listener (nullable). / 進捗リスナー（null可）
	 * @throws IOException if an error occurs. / エラーが発生した場合
	 */
	public static void download(String url, File outFile, boolean overwrite, DownloadProgressListener listener)
			throws IOException {

		if (!overwrite && outFile.exists()) {
			logger.info("File already exists: overwrite=" + overwrite + ",file=" + outFile.getAbsolutePath());
			return;
		}

		Path target = outFile.toPath().toAbsolutePath();
		Path temp = null;
		try {
			HttpResponse<InputStream> response = HttpUtils.get(url);

			// Always close the response, including non-2xx and callback failures.
			try (InputStream responseBody = response.body()) {
				HttpUtils.requireSuccess(url, response);
				long total = HttpUtils.contentLength(response);

				if (listener != null) {
					listener.onStart(url, total);
				}

				Path parent = target.getParent();
				if (parent == null) {
					throw new IOException("Invalid output file: " + target);
				}
				Files.createDirectories(parent);

				// Write to a temporary sibling first. An interrupted or failed
				// download must not replace an existing file with incomplete data.
				temp = Files.createTempFile(parent, ".nlp4j-download-", ".part");
				try (InputStream in = HttpUtils.decodeBody(response); OutputStream out = Files.newOutputStream(temp)) {
					copy(in, out, total, listener);
				}
			}

			moveDownloadedFile(temp, target, overwrite);
		} catch (IOException | RuntimeException | Error e) {
			if (temp != null) {
				try {
					Files.deleteIfExists(temp);
				} catch (IOException cleanupError) {
					e.addSuppressed(cleanupError);
				}
			}
			throw e;
		}

		// Notify completion only after the output file is fully installed.
		if (listener != null) {
			listener.onComplete(outFile);
		}
		logger.info("Downloaded: " + outFile.getAbsolutePath());
	}

	private static void copy(InputStream in, OutputStream out, long total, DownloadProgressListener listener)
			throws IOException {
		final long UNKNOWN_SIZE_NOTIFY_INTERVAL = 1024L * 1024L;
		byte[] buf = new byte[8192];
		long readTotal = 0;
		long lastUnknownSizeNotified = 0;
		int lastPercentNotified = -1;
		int r;

		while ((r = in.read(buf)) != -1) {
			out.write(buf, 0, r);
			readTotal += r;

			if (listener != null) {
				if (total > 0) {
					// Report each changed integer percentage, but leave 100%
					// until the body length has been verified.
					int percent = (int) Math.floor(readTotal * 100.0 / total);
					if (percent < 100 && percent > lastPercentNotified) {
						lastPercentNotified = percent;
						listener.onProgress(readTotal, total, percent);
					}
				} else if (total < 0 && readTotal - lastUnknownSizeNotified >= UNKNOWN_SIZE_NOTIFY_INTERVAL) {
					lastUnknownSizeNotified = readTotal;
					listener.onProgress(readTotal, -1, -1);
				}
			}
		}

		if (total >= 0 && readTotal != total) {
			throw new IOException("Incomplete download: expected " + total + " bytes, received " + readTotal);
		}
		out.flush();

		if (listener != null) {
			if (total >= 0) {
				listener.onProgress(readTotal, total, 100.0);
			} else if (readTotal != lastUnknownSizeNotified) {
				// Report the final byte count even for a small chunked response.
				listener.onProgress(readTotal, -1, -1);
			}
		}
	}

	private static void moveDownloadedFile(Path temp, Path target, boolean overwrite) throws IOException {
		if (!overwrite) {
			// ATOMIC_MOVE could replace an existing target on some systems,
			// so deliberately omit it when overwrite is disabled.
			Files.move(temp, target);
			return;
		}
		try {
			Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
		} catch (AtomicMoveNotSupportedException | FileAlreadyExistsException e) {
			Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
		}
	}

}
