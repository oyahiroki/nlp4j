package nlp4j.wiki.parser;

import nlp4j.wiki.client.MediaWikiClient;
import nlp4j.wiki.util.MediaWikiTextUtils;

public class Hello {

	public static void main(String[] args) {
		String lang = "ja";
		String host = "ja.wikipedia.org";
		String wikipage_title = "イチロー";
		try (MediaWikiClient client = new MediaWikiClient(host)) {

			String wiki_content;
			wiki_content = client.getPageContentByTitle(wikipage_title);

			{
				String wiki_content_rootNodeText = MediaWikiTextUtils.getRootNodeTextFirstSentence(wiki_content,
						wikipage_title, lang);

				System.out.println(wiki_content_rootNodeText);
			}
			System.out.println("---");
			{
				WikiTextParser parser = new WikiTextParser();
				WikiDocument doc = parser.parse(wiki_content); //

				System.out.println(doc.hasInfobox());
				System.out.println(doc.getInfobox().templateName());
				System.out.println(doc.getInfoboxes().size());
				{

					String firstSentence = new WikiLeadExtractor().extractFirstSentence(doc);

					System.out.println(firstSentence);
				}

			}

		} catch (Exception e) {
			e.printStackTrace();
		}

	}

}
