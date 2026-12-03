package nlp4j.wiki.parser;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Run with: java -ea -cp build nlp4j.wiki.parser.WikiDocumentInfoboxTest */
public final class HelloWikiDocumentInfoboxTest1 {
	public static void main(String[] args) {
		WikiTextParser parser = new WikiTextParser();
		WikiDocument doc = parser.parse("{{Otheruses}}\n" //
				+ "{{Hatnote|「'''鈴木一朗'''」はこの項目へ[[Wikipedia:リダイレクト|転送]]されています。\n" //
				+ "*[[File:Confusion grey.svg|25px|曖昧さ回避]] 「[[鈴木一郎]]」とは別人です。\n" //
				+ "*[[File:Disambig gray.svg|25px|曖昧さ回避]] その他の同名の人物については「[[鈴木一朗 (曖昧さ回避)]]」をご覧ください。\n" //
				+ "}} \n" //
				+ "{{Infobox baseball player\n" //
				+ "| 選手名 = イチロー\n" //
				+ "| 本名 = 鈴木 一朗\n" //
				+ "| 所属球団 = シアトル・マリナーズ\n" //
				+ "| 背番号 = \n" //
				+ "| 画像 = Ichiro Suzuki (51007034081) (cropped).jpg\n" //
				+ "| 画像サイズ = \n" //
				+ "| 画像説明 = [[シアトル・マリナーズ]]選手時代<br />（2011年9月22日）\n" //
				+ "| 国籍 = {{JPN}}\n" //
				+ "| 出身地 = [[愛知県]][[西春日井郡]][[豊山町]]<ref name=\"number20170202\">{{#invoke:cite|web |和書 |url=https://number.bunshun.jp/articles/-/827372 |title=「人と比較せず自分の中で少し頑張る」イチローが野球少年に送った人生訓 |website=Number Web |publisher=文藝春秋 |date=2017-02-02 |access-date=2017-02-02}}</ref><ref name=\"sanspo20160616\">{{#invoke:cite|web  |和書 |url=http://www.sanspo.com/geino/news/20160616/sot16061610170003-n1.html |title=イチロー出身地の愛知・豊山町は喜びに沸く「郷土の誇りだ」 |website=サンケイスポーツ |date=2016-06-16 |access-date=2016-06-20 |archive-url=https://web.archive.org/web/20160619170514/http://www.sanspo.com/geino/news/20160616/sot16061610170003-n1.html |archive-date=2016-06-19}}</ref>\n" //
				+ "| 生年月日 = {{生年月日と年齢|1973|10|22}}\n" //
				+ "| 没年月日 = \n" //
				+ "| 身長 = {{フィートとcm (身長用変換)|5|11}}\n" //
				+ "| 体重 = {{ポンドとkg (体重用変換)|175}}\n" //
				+ "| 利き腕 = 右\n" //
				+ "| 打席 = 左\n" //
				+ "| 守備位置 = [[外野手]]{{R|mlb}}\n" //
				+ "| プロ入り年度 = {{NPBドラフト|1991}}\n" //
				+ "| ドラフト順位 = ドラフト4位\n" //
				+ "| 初出場 = NPB / 1992年7月11日<br /> MLB / 2001年4月2日\n" //
				+ "| 最終出場 = NPB / 2000年10月13日<br /> MLB / 2019年3月21日（引退試合）\n" //
				+ "| 経歴 = \n" //
				+ "* [[愛知工業大学名電中学校・高等学校|愛知工業大学名電高等学校]]\n" //
				+ "* [[オリックス・ブルーウェーブ]] (1992 - 2000)\n" //
				+ "* [[シアトル・マリナーズ]] (2001 - 2012)\n" //
				+ "* [[ニューヨーク・ヤンキース]] (2012 - 2014)\n" //
				+ "* [[マイアミ・マーリンズ]] (2015 - 2017)\n" //
				+ "* シアトル・マリナーズ (2018 - 2019)\n" //
				+ "| 代表チーム = {{Flagicon|JPN}} [[野球日本代表|日本]]\n" //
				+ "| WBC = [[2006 ワールド・ベースボール・クラシック|2006年]]、[[2009 ワールド・ベースボール・クラシック|2009年]]\n" //
				+ "| 選出国 = アメリカ\n" //
				+ "| 選出年 = {{by|2025年}}\n" //
				+ "| 得票率 = 99.75%（394票中393票）{{R|hochi20250123}}\n" //
				+ "| 選出方法 = [[全米野球記者協会|BBWAA]]選出\n" //
				+ "| 選出国2 = 日本\n" //
				+ "| 選出年2 = 2025年\n" //
				+ "| 得票率2 = 92.6%（349票中323票）{{R|nhk20250116}}\n" //
				+ "| 選出方法2 = 競技者表彰（プレーヤー部門）\n" //
				+ "}}\n" //
				+ "{{MedalTableTop}}\n" //
				+ "{{MedalSport|男子 [[野球]]}}\n" //
				+ "{{MedalCountry|{{JPN}}}}\n" //
				+ "{{MedalCompetition|[[ワールド・ベースボール・クラシック]]}}\n" //
				+ "{{MedalGold|[[2006 ワールド・ベースボール・クラシック|2006]]}}\n" //
				+ "{{MedalGold|[[2009 ワールド・ベースボール・クラシック|2009]]}}\n" //
				+ "{{MedalBottom}}\n" //
				+ "'''イチロー'''こと'''鈴木 一朗'''（すずき いちろう、[[1973年]]〈[[昭和]]48年〉[[10月22日]]<ref name=\"mlb\">{{#invoke:cite|web |url=http://m.mlb.com/player/400085/ichiro-suzuki#sectionType=career |title=Ichiro Suzuki Stats, Fantasy & News |website=MLB.com |publisher=MLB Advanced Media, LP |date= |access-date=2017-02-02}}</ref> - ）は、[[愛知県]][[西春日井郡]][[豊山町]]出身{{R|number20170202|sanspo20160616}}の元[[プロ野球選手]]（[[外野手]]、右投左打）。"); //

		System.out.println(doc.hasInfobox());
		System.out.println(doc.getInfobox().templateName());
		System.out.println(doc.getInfoboxes().size());

		{
//			Map<String, String> fields = doc.getInfoboxFields();
//			System.out.println(fields);
		}
		
		{

			String firstSentence =
			    new WikiLeadExtractor().extractFirstSentence(doc);

			System.out.println(firstSentence);
		}

		boolean debug = true;

		if (debug) {
			return;
		} else {

		}

		check(true, doc.hasInfobox());
		check("Infobox 人物", doc.getInfobox().templateName());
		check(2, doc.getInfoboxes().size());
		check("ActorActress", doc.getInfoboxes().get(1).templateName());
		Map<String, String> fields = doc.getInfoboxFields();
		check("玉木 康裕", fields.get("氏名"));
		check("", fields.get("画像"));
		check("{{生年月日と年齢|1950|1|4}}", fields.get("生年月日"));
		check(List.of("氏名", "画像", "生年月日", "生誕地", "職業", "その他"), new ArrayList<>(fields.keySet()));
		check("1950-01-04", doc.getNormalizedInfoboxFields().get("生年月日"));
		check("日本、福岡県筑後市", doc.getNormalizedInfoboxFields().get("生誕地"));
		check("{{未知のテンプレート|a}}", doc.getNormalizedInfoboxFields().get("その他"));
		check("Infobox 人物", doc.getNormalizedInfobox().templateName());
		check(2, doc.getNormalizedInfoboxes().size());
		try {
			fields.put("x", "y");
			throw new AssertionError("fields must be immutable");
		} catch (UnsupportedOperationException expected) {
		}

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
