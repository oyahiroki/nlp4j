package examples;

import nlp4j.lucene.LocalSearch;

/**
 * autoAnalyze=true のとき、文を追加すると自動で定義されるフィールドを確認するサンプル。
 *
 * @since 1.5
 */
public class Example26_AutoAnalyzeFields {

	public static void main(String[] args) throws Exception {

		try (LocalSearch search = LocalSearch.builder("ja").autoAnalyze(true).build()) {

			// 文を追加
			search.add("1", "今日はいい天気です");
			search.commit();

			// 自動で定義されたフィールドを全件表示
			System.out.println("=== getFields() ===");
			java.util.List<String> fields = search.getFields();
			for (String f : fields) {
				System.out.println(f);
			}

			System.out.println("--- getAggregatableFields() ---");
			java.util.List<String> aggFields = search.getAggregatableFields();
			for (String f : aggFields) {
				System.out.println(f);
			}
		}

	}

}
// Expected output:
// === getFields() ===
// id
// body
// text
// text_en
// text_ja
// data
// word.noun
// word.adj
// word.verb
// word
// --- getAggregatableFields() ---
// word.noun
// word.adj
// word.verb
// word
