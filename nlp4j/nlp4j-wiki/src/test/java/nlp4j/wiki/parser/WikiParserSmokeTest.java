package nlp4j.wiki.parser;

/** Run: java -ea nlp4j.wiki.parser.WikiParserSmokeTest */
public final class WikiParserSmokeTest {
    public static void main(String[] args) {
        WikiTextParser parser = new WikiTextParser();
        String a = "{{出典の明記|date=2023-10}}\n"
            + "{{ActorActress\n| 芸名 = 財津 一郎\n| 出生地 = {{JPN}}・[[熊本県]][[熊本市]]\n"
            + "| 血液型 = [[ABO式血液型|O型]]\n"
            + "| 著名な家族 = <ref>{{Cite web|title=Foo|url=https://a.example?a=1}}</ref>\n}}\n"
            + "'''財津 一郎'''は、[[日本]]の[[俳優]]。\n== 経歴 ==\n本文。";
        WikiDocument da = parser.parse(a);
        WikiTemplate ta = da.getTemplate("ActorActress").orElseThrow();
        eq("財津 一郎", ta.getParameter("芸名").orElseThrow());
        eq("{{JPN}}・[[熊本県]][[熊本市]]", ta.getParameter("出生地").orElseThrow());
        eq("[[ABO式血液型|O型]]", ta.getParameter("血液型").orElseThrow());
        eq(1, da.headings().size());
        eq("財津 一郎は、日本の俳優。", new WikiLeadExtractor().extractFirstSentence(da));
        eq("{{ActorActress", ta.raw(a).substring(0, 14));
        String b = "{{Infobox 人物\n|氏名 = 玉木 康裕\n|生年月日 = {{生年月日と年齢|1950|1|4}}\n"
            + "|没年月日 = <!-- {{死亡年月日と没年齢|XXXX|XX|XX|YYYY|YY|YY}} -->\n"
            + "|職業 = [[実業家]]\n}}\n"
            + "{{読み仮名_ruby不使用|'''玉木 康裕'''|たまき やすひろ|[[1950年]][[1月4日]] - }}"
            + "は、日本の実業家。[[タマホーム]]創業者。\n== 人物・来歴 ==";
        WikiDocument db = parser.parse(b);
        eq(1L, db.templates().stream().filter(t -> t.name().equals("Infobox 人物")).count());
        eq(0L, db.templates().stream().filter(t -> t.name().startsWith("死亡年月日")).count());
        eq("<!-- {{死亡年月日と没年齢|XXXX|XX|XX|YYYY|YY|YY}} -->",
            db.getTemplate("Infobox 人物").orElseThrow().getParameter("没年月日").orElseThrow());
        eq("玉木 康裕（たまき やすひろ、1950年1月4日 -）は、日本の実業家。",
            new WikiLeadExtractor().extractFirstSentence(db));
        String c = "{{Test|x={{Nested|a|b}}|y=[[target|label]]|z=<nowiki>|=literal</nowiki>}}";
        WikiTemplate tc = parser.parse(c).getTemplate("Test").orElseThrow();
        eq("{{Nested|a|b}}", tc.getParameter("x").orElseThrow());
        eq("[[target|label]]", tc.getParameter("y").orElseThrow());
        eq("<nowiki>|=literal</nowiki>", tc.getParameter("z").orElseThrow());
        String malformed = "{{Broken|1=x\n==Fake==\n";
        eq(1, parser.parse(malformed).headings().size()); // known limitation: unbalanced template
        System.out.println("ALL TESTS PASSED");
    }
    static void eq(Object expected, Object actual) {
        if (!expected.equals(actual)) throw new AssertionError("expected=" + expected + " actual=" + actual);
    }
}
