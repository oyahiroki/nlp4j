package examples;

import nlp4j.lucene.FieldTypeDef;
import nlp4j.lucene.LocalSearch;
import nlp4j.lucene.SearchResult;

/**
 * Example: Field Search and Filtering
 *
 * <p>
 * LocalSearch supports Lucene-style query syntax, including field queries,
 * boolean queries, date range queries and boosting.
 * </p>
 *
 * <p>
 * A boost value of zero (^0) can be used with AND to restrict matching
 * documents without contributing to their relevance scores.
 * </p>
 */
public class Example03_FieldSearch2 {

	public static void main(String[] args) throws Exception {

		try (LocalSearch search = //

				LocalSearch.builder("en") //
				// .field("id", FieldTypeDef.integer()) // id is pre-defined
//						.field("body", FieldTypeDef.text()) // body is pre-defined
						.field("category", FieldTypeDef.keyword()) //
						.field("country", FieldTypeDef.keyword()) //
						.field("date", FieldTypeDef.date()) //
						.build() //

		) {

			// ドキュメント登録（id, body, 追加フィールド）
			search.addJson("""
					{"id":"1","body":"Kyoto is a historic city in Japan.",
					 "category":"city","country":"Japan","date":"2027-01-01"}
					""");
			search.addJson("""
					{"id":"2","body":"Nintendo is headquartered in Kyoto, Japan.",
					 "category":"company","country":"Japan","date":"2027-01-02"}
					""");
			search.addJson("""
					{"id":"3","body":"Tokyo is the capital city of Japan.",
					 "category":"city","country":"Japan","date":"2027-01-03"}
					""");
			search.addJson("""
					{"id":"4","body":"Paris is the capital city of France.",
					 "category":"city","country":"France","date":"2027-01-04"}
					""");
			search.addJson("""
					{"id":"5","body":"Sony is a Japanese multinational company.",
					 "category":"company","country":"Japan","date":"2027-01-05"}
					""");
			search.commit();

			System.out.println("=== Keyword Search: \"Kyoto\" ===");
			{
				SearchResult[] r1 = search.search("Kyoto", 10);
				printResults(r1);
			}

			// --- category Field Search ---
			System.out.println("=== Field Search: category=\"city\" ===");
			{
				SearchResult[] r1 = search.search("category:city", 10);
				printResults(r1);
			}

			System.out.println("=== Field Search: category=\"company\" ===");
			{
				SearchResult[] r2 = search.search("category:company", 10);
				printResults(r2);
			}

			// --- country Field Search ---
			System.out.println("=== Field Search: country=\"Japan\" ===");
			{
				SearchResult[] r3 = search.search("country:Japan", 10);
				printResults(r3);
			}

			System.out.println("=== Field Search: country=\"France\" ===");
			{
				SearchResult[] r4 = search.search("country:France", 10);
				printResults(r4);
			}

			// --- Field Search NOT FOUND ---
			System.out.println("=== Field Search: category=\"sports\" ===");
			{
				SearchResult[] r5 = search.search("category:sports", 10);
				printResults(r5);
			}

			// "date:[2027-01-01 TO 2027-01-02]"
			System.out.println("=== Date Range: date:[2027-01-01 TO 2027-01-02] ===");
			{
				SearchResult[] r6 = search.search("date:[2027-01-01 TO 2027-01-02]", 10);
				printResults(r6);
			}

			System.out.println("=== TRY filter ===");
			{
				SearchResult[] r6 = search.search("body:kyoto", 10);
				printResults(r6);
			}
			{
				SearchResult[] r6 = search.search("body:kyoto country:Japan", 10);
				printResults(r6);
			}
			{
				SearchResult[] r6 = search.search("body:kyoto AND country:Japan^0", 10);
				printResults(r6);
			}
			{
				SearchResult[] r6 = search.search("body:kyoto AND country:France^0", 10);
				printResults(r6);
			}
			{
				SearchResult[] r6 = search.search("country:Japan^0", 10);
				printResults(r6);
			}
//			// '#' Filter not work
//			{
//				SearchResult[] r6 = search.search("+body:kyoto #country:Japan", 10);
//				printResults(r6);
//			}
//			{
//				SearchResult[] r6 = search.search("+body:kyoto #country:France", 10);
//				printResults(r6);
//			}
		}
	}

	private static void printResults(SearchResult[] results) {
		System.out.println("  hits: " + results.length);
		for (int n = 0; n < results.length; n++) {
			System.out.printf("  [%d] id=%-3s score=%.4f  body=%s%n", n, results[n].id, results[n].score,
					results[n].body);
		}
		System.out.println();
	}
}
