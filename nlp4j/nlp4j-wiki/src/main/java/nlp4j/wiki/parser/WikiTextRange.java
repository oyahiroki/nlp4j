package nlp4j.wiki.parser;

/** Half-open UTF-16 offsets [start, end) into the original WikiText. */
public record WikiTextRange(int start, int end) {
    public WikiTextRange {
        if (start < 0 || end < start) throw new IllegalArgumentException("Invalid range");
    }
    public String extract(String source) { return source.substring(start, end); }
    public boolean contains(int offset) { return start <= offset && offset < end; }
}
