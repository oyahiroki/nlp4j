package nlp4j.wiki.parser;

/** Template argument. name is null for a positional argument. */
public record WikiParameter(String name, String rawValue, int position) {
    public boolean positional() { return name == null; }
}
