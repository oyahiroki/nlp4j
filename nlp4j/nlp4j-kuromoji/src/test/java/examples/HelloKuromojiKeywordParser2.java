package examples;

import java.util.List;

import nlp4j.Keyword;
import nlp4j.KeywordParser;
import nlp4j.ja.JapaneseUserDicEntry;
import nlp4j.krmj.annotator.KuromojiAnnotator;

public class HelloKuromojiKeywordParser2 {

	static public void main(String[] args) throws Exception {
		String s = "令和の米騒動で大変でした。";

		try (KeywordParser parser = new KeywordParser(KuromojiAnnotator.builder() //
				.addUserDicEntry(JapaneseUserDicEntry.builder().word("令和").reading("レイワ").pos("名詞").build()) //
				.addUserDicEntry(JapaneseUserDicEntry.builder().word("米騒動").lex("米騒動").reading("コメソウドウ").build()) //
				.target("text") //
				.build());) {
			List<Keyword> kwds = parser.parse(s);
			for (Keyword kwd : kwds) {
				System.err.println(kwd);
			}
		}
	}

}
