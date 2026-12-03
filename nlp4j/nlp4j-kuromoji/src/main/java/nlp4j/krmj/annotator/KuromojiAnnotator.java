package nlp4j.krmj.annotator;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.lang.invoke.MethodHandles;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.lucene.analysis.ja.JapaneseTokenizer;
import org.apache.lucene.analysis.ja.dict.UserDictionary;
import org.apache.lucene.analysis.ja.tokenattributes.BaseFormAttribute;
import org.apache.lucene.analysis.ja.tokenattributes.PartOfSpeechAttribute;
import org.apache.lucene.analysis.ja.tokenattributes.ReadingAttribute;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.analysis.tokenattributes.OffsetAttribute;

import nlp4j.AbstractDocumentAnnotator;
import nlp4j.Document;
import nlp4j.DocumentAnnotator;
import nlp4j.impl.DefaultKeyword;
import nlp4j.ja.JapaneseUserDicEntry;

/**
 * Kuromoji Annotator (Lucene Kuromoji 実装)
 *
 * <p>Apache Lucene の JapaneseTokenizer を使用する。
 * Lucene の辞書は JVM 内でシングルトンキャッシュされるため、
 * インスタンスを複数生成しても辞書ロードコストは初回のみ発生する。
 *
 * @author Hiroki Oya
 * @since 1.2
 */
public class KuromojiAnnotator extends AbstractDocumentAnnotator implements DocumentAnnotator {

	static private final Logger logger = LogManager.getLogger(MethodHandles.lookup().lookupClass());

	/** 英字のみの文字列にマッチするパターン（毎回 compile しないよう定数化） */
	private static final Pattern ALPHA_PATTERN = Pattern.compile("[a-zA-Z]+");

	/**
	 * 分割モード
	 */
	public enum TokenizeMode {
		/** 通常モード */
		NORMAL,
		/** 検索向け（複合語を分割する） */
		SEARCH,
		/** 検索向け＋未知語を 1 文字ずつに分割する */
		EXTENDED
	}

	/** ユーザー辞書（なしの場合 null） */
	private final UserDictionary userDictionary;
	/** ユーザー辞書エントリの 表層形 → 原形 */
	private final Map<String, String> userLex;
	/** 句読点を捨てるか */
	private final boolean discardPunctuation;
	/** 分割モード */
	private final TokenizeMode mode;

	/**
	 * デフォルト設定（ユーザー辞書なし、句読点保持、NORMAL モード）
	 */
	public KuromojiAnnotator() {
		this(null, false, TokenizeMode.NORMAL, new HashMap<>());
	}

	private KuromojiAnnotator(UserDictionary userDictionary, boolean discardPunctuation, TokenizeMode mode,
			Map<String, String> userLex) {
		this.userDictionary = userDictionary;
		this.userLex = userLex;
		this.discardPunctuation = discardPunctuation;
		this.mode = mode;
	}

	/**
	 * @return Builder
	 * @since 1.3.7.24
	 */
	public static Builder builder() {
		return new Builder();
	}

	private static JapaneseTokenizer.Mode toLuceneMode(TokenizeMode m) {
		switch (m) {
		case SEARCH:
			return JapaneseTokenizer.Mode.SEARCH;
		case EXTENDED:
			return JapaneseTokenizer.Mode.EXTENDED;
		default:
			return JapaneseTokenizer.Mode.NORMAL;
		}
	}

	/**
	 * {@link KuromojiAnnotator} のビルダー
	 *
	 * @since 1.3.7.24
	 */
	public static class Builder {

		/** ユーザー辞書（Lucene 形式 CSV）の蓄積。build() で辞書にする */
		private final StringBuilder userDicCsv = new StringBuilder();
		/** 表層形 → 原形（原形が表層形と異なるエントリのみ） */
		private final Map<String, String> userLex = new HashMap<>();
		private boolean discardPunctuation = false;
		private TokenizeMode mode = TokenizeMode.NORMAL;
		private final List<String> targets = new ArrayList<>();

		/**
		 * ユーザー辞書エントリを追加する。{@link #userDictionary(File)} などと併用できる。
		 *
		 * @param entry ユーザー辞書エントリ
		 * @return this
		 * @since 1.3.7.24
		 */
		public Builder addUserDicEntry(JapaneseUserDicEntry entry) {
			Objects.requireNonNull(entry, "entry");
			checkCsvSafe(entry.getWord());
			checkCsvSafe(entry.getReading());
			checkCsvSafe(entry.getPos());
			// 表層形,分割（表層形と同じ＝分割しない）,読み,品詞
			userDicCsv.append(entry.getWord()).append(',') //
					.append(entry.getWord()).append(',') //
					.append(entry.getReading()).append(',') //
					.append(entry.getPos()).append('\n');
			if (!entry.getLex().equals(entry.getWord())) {
				userLex.put(entry.getWord(), entry.getLex());
			}
			return this;
		}

		/** Lucene のユーザー辞書 CSV はクォートを解釈しないため、区切り文字等を含む値は受け付けない */
		private static void checkCsvSafe(String s) {
			if (s.indexOf(',') >= 0 || s.indexOf('"') >= 0 || s.indexOf('\n') >= 0 || s.indexOf('\r') >= 0) {
				throw new IllegalArgumentException("unsupported character in user dictionary entry: " + s);
			}
		}

		/**
		 * ユーザー辞書ファイル（CSV, UTF-8）を指定する。ファイルは内部で開閉する。
		 *
		 * @param file ユーザー辞書ファイル
		 * @return this
		 * @throws IOException 読み込み失敗
		 */
		public Builder userDictionary(File file) throws IOException {
			Objects.requireNonNull(file, "file");
			try (InputStream is = new FileInputStream(file)) {
				return userDictionary(is);
			}
		}

		/**
		 * ユーザー辞書（CSV, UTF-8）を指定する。InputStream のクローズは呼び出し側の責任。
		 * 辞書形式の検証は {@link #build()} 時に行う。
		 *
		 * @param is ユーザー辞書の入力ストリーム
		 * @return this
		 * @throws IOException 読み込み失敗
		 */
		public Builder userDictionary(InputStream is) throws IOException {
			Objects.requireNonNull(is, "is");
			ByteArrayOutputStream bos = new ByteArrayOutputStream();
			byte[] buf = new byte[8192];
			int n;
			while ((n = is.read(buf)) > 0) {
				bos.write(buf, 0, n);
			}
			userDicCsv.append(new String(bos.toByteArray(), StandardCharsets.UTF_8)).append('\n');
			return this;
		}

		/**
		 * @param mode 分割モード（デフォルト: NORMAL）
		 * @return this
		 */
		public Builder mode(TokenizeMode mode) {
			this.mode = Objects.requireNonNull(mode, "mode");
			return this;
		}

		/**
		 * @param discardPunctuation 句読点を捨てるか（デフォルト: false）
		 * @return this
		 */
		public Builder discardPunctuation(boolean discardPunctuation) {
			this.discardPunctuation = discardPunctuation;
			return this;
		}

		/**
		 * @param target 解析対象の文書属性名（複数回指定可）
		 * @return this
		 */
		public Builder target(String target) {
			this.targets.add(Objects.requireNonNull(target, "target"));
			return this;
		}

		/**
		 * @return KuromojiAnnotator
		 * @throws IllegalArgumentException ユーザー辞書の形式が不正な場合
		 */
		public KuromojiAnnotator build() {
			UserDictionary userDictionary = null;
			if (userDicCsv.toString().trim().length() > 0) {
				try {
					userDictionary = UserDictionary.open(new StringReader(userDicCsv.toString()));
				} catch (IOException | RuntimeException e) {
					throw new IllegalArgumentException("invalid user dictionary: " + e.getMessage(), e);
				}
			}
			KuromojiAnnotator ann = new KuromojiAnnotator(userDictionary, discardPunctuation, mode,
					new HashMap<>(userLex));
			for (String t : targets) {
				ann.setProperty("target", t);
			}
			return ann;
		}
	}

	@Override
	public void annotate(Document doc) throws Exception {

		logger.debug("processing document ... ");
		long time1 = System.currentTimeMillis();

		for (String target : targets) {
			Object obj = doc.getAttribute(target);
			if (obj == null || !(obj instanceof String)) {
				continue;
			}

			String text = (String) obj;

			// JapaneseTokenizer は使い捨て（reset → incrementToken → end → close）
			// Lucene の辞書は SingletonHolder でキャッシュされるため初期化コストは初回のみ
			try (JapaneseTokenizer tokenizer = new JapaneseTokenizer(userDictionary, discardPunctuation,
					toLuceneMode(mode))) {
				tokenizer.setReader(new StringReader(text));
				tokenizer.reset();

				CharTermAttribute    termAttr = tokenizer.addAttribute(CharTermAttribute.class);
				OffsetAttribute    offsetAttr = tokenizer.addAttribute(OffsetAttribute.class);
				BaseFormAttribute    baseAttr = tokenizer.addAttribute(BaseFormAttribute.class);
				PartOfSpeechAttribute posAttr = tokenizer.addAttribute(PartOfSpeechAttribute.class);
				ReadingAttribute    readAttr  = tokenizer.addAttribute(ReadingAttribute.class);

				int sequence = 1;

				while (tokenizer.incrementToken()) {

					String surface  = termAttr.toString();
					String baseForm = baseAttr.getBaseForm();   // null の場合あり
					String reading  = readAttr.getReading();    // null の場合あり
					String pos      = posAttr.getPartOfSpeech(); // "名詞-代名詞-一般" 形式
					int    begin    = offsetAttr.startOffset();
					int    end      = offsetAttr.endOffset();

					logger.debug("{} {} {} {}", surface, baseForm, reading, pos);

					DefaultKeyword kwd = new DefaultKeyword();

					// baseForm が null（未知語等）の場合は表層形で代替
					kwd.setLex(baseForm != null ? baseForm : surface);
					kwd.setStr(surface);
					// reading が null の場合は "*" で代替（既存の英字補完ロジックと整合）
					kwd.setReading(reading != null ? reading : "*");

					// 英字トークン：lex が表層形と異なる or baseForm が null の場合に補完
					// @since 1.2.0.1
					if ("*".equals(kwd.getLex()) && "*".equals(kwd.getReading())
							&& ALPHA_PATTERN.matcher(kwd.getStr()).matches()) {
						kwd.setLex(kwd.getStr());
					}

					// ユーザー辞書エントリで lex が指定されている場合は反映
					// （Lucene のユーザー辞書は原形を持てないため後処理で置換する）
					String userLexValue = userLex.get(surface);
					if (userLexValue != null) {
						kwd.setLex(userLexValue);
					}

					kwd.setBegin(begin);
					kwd.setEnd(end);

					// 品詞は "-" 区切りの先頭要素（例: "名詞-代名詞-一般" → "名詞"）
					if (pos != null) {
						int dash = pos.indexOf('-');
						kwd.setFacet(dash >= 0 ? pos.substring(0, dash) : pos);
					}

					kwd.setSequence(sequence);
					doc.addKeyword(kwd);
					sequence++;
				}

				tokenizer.end();
			}
		}

		long time2 = System.currentTimeMillis();
		logger.debug("processing document ... done " + (time2 - time1));
	}
}
