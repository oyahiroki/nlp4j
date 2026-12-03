package nlp4j.wiki.parser;

/** A recognized balanced construct, or a protected HTML/comment region. */
public record WikiNode(Kind kind, WikiTextRange range, int depth) {
    public enum Kind { TEMPLATE, PARAMETER, LINK, TABLE, COMMENT, PROTECTED_TAG }
    public String raw(String source) { return range.extract(source); }
}
