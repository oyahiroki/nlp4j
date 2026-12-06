package nlp4j.ja;

import java.util.Objects;

/**
 * 日本語形態素解析用ユーザー辞書の 1 エントリ（解析器の実装に依存しない表現）
 *
 * <p>
 * JDK の型のみに依存する。
 *
 * @since 1.3.7.24
 */
public final class JapaneseUserDicEntry {

	/** 品詞を指定しない場合の既定値 */
	public static final String DEFAULT_POS = "名詞";

	private final String word;
	private final String lex;
	private final String reading;
	private final String pos;

	private JapaneseUserDicEntry(String word, String lex, String reading, String pos) {
		this.word = word;
		this.lex = lex;
		this.reading = reading;
		this.pos = pos;
	}

	/**
	 * @return Builder
	 */
	public static Builder builder() {
		return new Builder();
	}

	/** @return 表層形 */
	public String getWord() {
		return word;
	}

	/** @return 原形（未指定時は表層形） */
	public String getLex() {
		return lex;
	}

	/** @return 読み（カタカナ） */
	public String getReading() {
		return reading;
	}

	/** @return 日本語の品詞名（例: "名詞"） */
	public String getPos() {
		return pos;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof JapaneseUserDicEntry)) {
			return false;
		}
		JapaneseUserDicEntry e = (JapaneseUserDicEntry) o;
		return word.equals(e.word) && lex.equals(e.lex) && reading.equals(e.reading) && pos.equals(e.pos);
	}

	@Override
	public int hashCode() {
		return Objects.hash(word, lex, reading, pos);
	}

	@Override
	public String toString() {
		return "JapaneseUserDicEntry [word=" + word + ", lex=" + lex + ", reading=" + reading + ", pos=" + pos + "]";
	}

	/**
	 * {@link JapaneseUserDicEntry} のビルダー
	 */
	public static final class Builder {

		private String word;
		private String lex;
		private String reading;
		private String pos;

		/**
		 * @param word 表層形（必須）
		 * @return this
		 */
		public Builder word(String word) {
			this.word = word;
			return this;
		}

		/**
		 * @param lex 原形（省略時は表層形）
		 * @return this
		 */
		public Builder lex(String lex) {
			this.lex = lex;
			return this;
		}

		/**
		 * @param reading 読み（必須）
		 * @return this
		 */
		public Builder reading(String reading) {
			this.reading = reading;
			return this;
		}

		/**
		 * @param pos 日本語の品詞名（省略時は {@link JapaneseUserDicEntry#DEFAULT_POS}）
		 * @return this
		 */
		public Builder pos(String pos) {
			this.pos = pos;
			return this;
		}

		/**
		 * @return JapaneseUserDicEntry
		 * @throws IllegalStateException word または reading が未指定の場合
		 */
		public JapaneseUserDicEntry build() {
			if (word == null || word.isEmpty()) {
				throw new IllegalStateException("word is required");
			}
			if (reading == null || reading.isEmpty()) {
				throw new IllegalStateException("reading is required");
			}
			return new JapaneseUserDicEntry(word, lex == null || lex.isEmpty() ? word : lex, reading,
					pos == null || pos.isEmpty() ? DEFAULT_POS : pos);
		}
	}
}
