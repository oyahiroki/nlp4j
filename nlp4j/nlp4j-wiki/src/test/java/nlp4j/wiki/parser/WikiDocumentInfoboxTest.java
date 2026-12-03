package nlp4j.wiki.parser;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Run with: java -ea -cp build nlp4j.wiki.parser.WikiDocumentInfoboxTest */
public final class WikiDocumentInfoboxTest {
    public static void main(String[] args) {
        WikiTextParser parser = new WikiTextParser();
        WikiDocument doc = parser.parse("{{Infobox 人物\n"
                + "|氏名 = 玉木 康裕\n"
                + "|画像 = \n"
                + "|生年月日 = {{生年月日と年齢|1950|1|4}}\n"
                + "|生誕地 = {{JPN}}、[[福岡県]][[筑後市]]\n"
                + "|職業 = [[実業家]]\n"
                + "|その他 = {{未知のテンプレート|a}}\n"
                + "}}\n"
                + "{{ActorActress|芸名=財津 一郎}}\n"
                + "{{Wrapper|x={{Infobox person|name=should-not-detect}}}}\n");
        check(true, doc.hasInfobox());
        check("Infobox 人物", doc.getInfobox().templateName());
        check(2, doc.getInfoboxes().size());
        check("ActorActress", doc.getInfoboxes().get(1).templateName());
        Map<String, String> fields = doc.getInfoboxFields();
        check("玉木 康裕", fields.get("氏名"));
        check("", fields.get("画像"));
        check("{{生年月日と年齢|1950|1|4}}", fields.get("生年月日"));
        check(List.of("氏名", "画像", "生年月日", "生誕地", "職業", "その他"),
                new ArrayList<>(fields.keySet()));
        check("1950-01-04", doc.getNormalizedInfoboxFields().get("生年月日"));
        check("日本、福岡県筑後市", doc.getNormalizedInfoboxFields().get("生誕地"));
        check("{{未知のテンプレート|a}}", doc.getNormalizedInfoboxFields().get("その他"));
        check("Infobox 人物", doc.getNormalizedInfobox().templateName());
        check(2, doc.getNormalizedInfoboxes().size());
        try {
            fields.put("x", "y");
            throw new AssertionError("fields must be immutable");
        } catch (UnsupportedOperationException expected) { }

        WikiDocument empty = parser.parse("本文です。{{JPN}}\n{{Wrap|x={{Infobox 人物|氏名=入れ子}}}}\n");
        check(false, empty.hasInfobox());
        check(null, empty.getInfobox());
        check(List.of(), empty.getInfoboxes());
        check(Map.of(), empty.getInfoboxFields());
        check(null, empty.getNormalizedInfobox());
        check(List.of(), empty.getNormalizedInfoboxes());
        check(Map.of(), empty.getNormalizedInfoboxFields());
        System.out.println("WIKI DOCUMENT INFOBOX TESTS PASSED");
    }

    private static void check(Object expected, Object actual) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError("expected=" + expected + ", actual=" + actual);
        }
    }
}
