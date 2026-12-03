/*
 * Copyright (C) 2026 Hiroki OYA
 *
 * Licensed under the Apache License, Version 2.0
 */
package nlp4j.lucene;

import java.util.Locale;
import java.util.Set;

public final class SearchRecordEnrichers {

	/**
	 * 自然言語エンリッチ処理でデフォルトとして作成する word.* フィールドのセット。
	 *
	 * <p>
	 * 実用上の頻度が高い品詞（名詞・動詞・形容詞）と全品詞共通の "word" フィールドのみを対象とします。
	 * </p>
	 */
	public static final Set<String> DEFAULT_WORD_FIELDS = Set.of("word", "word.noun", "word.verb", "word.adj");

	private SearchRecordEnrichers() {
	}

	public static SearchRecordEnricher forLanguage(String language) {

		if (language == null) {
			return new NoOpSearchRecordEnricher();
		}

		String lang = language.toLowerCase(Locale.ROOT);

		switch (lang) {
		case "ja":
			return new JapaneseSearchRecordEnricher();

		case "en":
			return new EnglishSearchRecordEnricher();

//		case "ko":
//			return new KoreanSearchRecordEnricher();
//
//		case "zh":
//			return new ChineseSearchRecordEnricher();

		default:
			return new NoOpSearchRecordEnricher();
		}
	}
}