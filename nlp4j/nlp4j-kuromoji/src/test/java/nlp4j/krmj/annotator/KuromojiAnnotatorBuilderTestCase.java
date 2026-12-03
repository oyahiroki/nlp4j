package nlp4j.krmj.annotator;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import junit.framework.TestCase;
import nlp4j.Document;
import nlp4j.Keyword;
import nlp4j.impl.DefaultDocument;
import nlp4j.ja.JapaneseUserDicEntry;
import nlp4j.krmj.annotator.KuromojiAnnotator.TokenizeMode;

/**
 * {@link KuromojiAnnotator.Builder} のテスト
 *
 * @since 1.3.7.24
 */
public class KuromojiAnnotatorBuilderTestCase extends TestCase {

	private static List<String> strs(Document doc) {
		List<String> list = new ArrayList<>();
		for (Keyword kwd : doc.getKeywords()) {
			list.add(kwd.getStr());
		}
		return list;
	}

	/** デフォルト設定は new KuromojiAnnotator() と同じ結果 */
	public void testBuilderDefault() throws Exception {
		Document doc = new DefaultDocument();
		doc.putAttribute("text", "私は学校に行きました。");
		KuromojiAnnotator ann = KuromojiAnnotator.builder().target("text").build();
		ann.annotate(doc);

		assertEquals(8, doc.getKeywords().size());
		assertEquals("私", doc.getKeywords().get(0).getLex());
		assertEquals("行く", doc.getKeywords().get(4).getLex());
	}

	/** 句読点を捨てる */
	public void testBuilderDiscardPunctuation() throws Exception {
		Document doc = new DefaultDocument();
		doc.putAttribute("text", "私は学校に行きました。");
		KuromojiAnnotator ann = KuromojiAnnotator.builder().target("text").discardPunctuation(true).build();
		ann.annotate(doc);

		assertEquals(7, doc.getKeywords().size());
		assertFalse(strs(doc).contains("。"));
	}

	/** ユーザー辞書（InputStream） */
	public void testBuilderUserDictionaryInputStream() throws Exception {
		Document doc = new DefaultDocument();
		doc.putAttribute("text", "令和の米騒動");
		try (InputStream is = getClass().getResourceAsStream("/userDic.csv")) {
			KuromojiAnnotator ann = KuromojiAnnotator.builder() //
					.mode(TokenizeMode.SEARCH) //
					.userDictionary(is) //
					.target("text") //
					.build();
			ann.annotate(doc);
		}

		List<String> strs = strs(doc);
		assertTrue(strs.toString(), strs.contains("令和"));
		assertTrue(strs.toString(), strs.contains("米騒動"));
	}

	/** ユーザー辞書（File） */
	public void testBuilderUserDictionaryFile() throws Exception {
		Document doc = new DefaultDocument();
		doc.putAttribute("text", "令和の米騒動");
		File file = new File("src/test/resources/userDic.csv");
		KuromojiAnnotator ann = KuromojiAnnotator.builder() //
				.userDictionary(file) //
				.target("text") //
				.build();
		ann.annotate(doc);

		List<String> strs = strs(doc);
		assertEquals("[令和, の, 米騒動]", strs.toString());
	}

	/** UserDicEntry によるユーザー辞書（CSV ファイル不要） */
	public void testBuilderAddUserDicEntry() throws Exception {
		Document doc = new DefaultDocument();
		doc.putAttribute("text", "令和の米騒動");
		KuromojiAnnotator ann = KuromojiAnnotator.builder() //
				.addUserDicEntry(JapaneseUserDicEntry.builder().word("令和").reading("レイワ").pos("名詞").build()) //
				.addUserDicEntry(JapaneseUserDicEntry.builder().word("米騒動").lex("米騒動X").reading("コメソウドウ").build()) //
				.target("text") //
				.build();
		ann.annotate(doc);

		for (Keyword kwd : doc.getKeywords()) {
			System.err.println(kwd);
		}
		assertEquals("[令和, の, 米騒動]", strs(doc).toString());
		assertEquals("令和", doc.getKeywords().get(0).getLex());
		assertEquals("レイワ", doc.getKeywords().get(0).getReading());
		assertEquals("名詞", doc.getKeywords().get(0).getFacet());
		assertEquals("米騒動X", doc.getKeywords().get(2).getLex()); // lex 指定が反映される
	}

	/** 複数 target */
	public void testBuilderMultipleTargets() throws Exception {
		Document doc = new DefaultDocument();
		doc.putAttribute("a", "私");
		doc.putAttribute("b", "学校");
		KuromojiAnnotator ann = KuromojiAnnotator.builder().target("a").target("b").build();
		ann.annotate(doc);

		assertEquals(2, doc.getKeywords().size());
	}
}
