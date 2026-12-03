package nlp4j.wiki.parser;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Run with java -ea -cp build nlp4j.wiki.parser.WikiInfoboxExtractorTest */
public final class WikiInfoboxExtractorTest {
    public static void main(String[] args) {
        String source = "{{Infobox 人物\n"
            + "|氏名 = 玉木 康裕\n"
            + "|画像 = \n"
            + "|生年月日 = {{生年月日と年齢|1950|1|4}}\n"
            + "|生誕地 = {{JPN}}、[[福岡県]][[筑後市]]\n"
            + "|職業 = [[実業家]]\n"
            + "|その他 = {{謎のテンプレート|a|b}}\n"
            + "|没年月日 = <!-- {{死亡年月日と没年齢|XXXX|XX|XX}} -->\n"
            + "|氏名 = 最終名称\n"
            + "}}\n"
            + "{{ActorActress|芸名=財津 一郎|身長=176 [[センチメートル|cm]]}}\n"
            + "{{Box|x={{Infobox person|name=nested}}}}\n";
        WikiDocument doc = new WikiTextParser().parse(source);
        WikiInfoboxExtractor ex = new WikiInfoboxExtractor();
        Map<String, String> raw = ex.extract(doc, "Infobox 人物").orElseThrow();
        check("最終名称", raw.get("氏名"));
        check("", raw.get("画像"));
        check("{{生年月日と年齢|1950|1|4}}", raw.get("生年月日"));
        check("{{謎のテンプレート|a|b}}", raw.get("その他"));
        check(List.of("氏名", "画像", "生年月日", "生誕地", "職業", "その他", "没年月日"),
              new ArrayList<>(raw.keySet()));
        Map<String, String> normalized = ex.extractNormalized(doc, "Infobox 人物").orElseThrow();
        check("1950-01-04", normalized.get("生年月日"));
        check("日本、福岡県筑後市", normalized.get("生誕地"));
        check("実業家", normalized.get("職業"));
        check("{{謎のテンプレート|a|b}}", normalized.get("その他"));
        check("", normalized.get("没年月日"));
        if (ex.extract(doc, "Infobox 人物", true).orElseThrow().containsKey("画像"))
            throw new AssertionError("empty field should be omitted");
        List<WikiInfobox> all = ex.extractAll(doc);
        check(2, all.size());
        check("Infobox 人物", all.get(0).templateName());
        check("ActorActress", all.get(1).templateName());
        check("176 cm", ex.extractAllNormalized(doc).get(1).fields().get("身長"));
        if (!WikiInfoboxExtractor.isInfoboxName("基礎情報 人物")) throw new AssertionError();
        try {
            raw.put("X", "Y");
            throw new AssertionError("result should be immutable");
        } catch (UnsupportedOperationException expected) { }
        System.out.println("INFOBOX TESTS PASSED");
    }
    private static void check(Object expected, Object actual) {
        if (!expected.equals(actual)) throw new AssertionError("expected=" + expected + ", actual=" + actual);
    }
}
