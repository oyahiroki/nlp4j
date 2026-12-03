package nlp4j.wiki.parser;

/** MediaWiki heading level is 2 through 6. */
public record WikiHeading(int level, String rawTitle, WikiTextRange range) { }
