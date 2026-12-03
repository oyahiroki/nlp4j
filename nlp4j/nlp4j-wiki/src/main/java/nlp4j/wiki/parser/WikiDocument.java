package nlp4j.wiki.parser;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Immutable parsed view preserving the original WikiText. */
public record WikiDocument(String source, List<WikiNode> nodes,
                           List<WikiTemplate> templates, List<WikiHeading> headings) {
    public WikiDocument {
        nodes = List.copyOf(nodes);
        templates = List.copyOf(templates);
        headings = List.copyOf(headings);
    }

    /** Finds a top-level template by exact name (case-insensitive). */
    public Optional<WikiTemplate> getTemplate(String name) {
        return templates.stream().filter(t -> t.name().equalsIgnoreCase(name))
                .filter(t -> nodes.stream().anyMatch(n -> n.kind() == WikiNode.Kind.TEMPLATE
                        && n.range().equals(t.range()) && n.depth() == 1))
                .findFirst();
    }

    /** Whether a recognized, top-level infobox exists. Detection is heuristic. */
    public boolean hasInfobox() {
        return getInfobox() != null;
    }

    /** First recognized top-level infobox, or null if absent. Values are raw WikiText. */
    public WikiInfobox getInfobox() {
        List<WikiInfobox> boxes = getInfoboxes();
        return boxes.isEmpty() ? null : boxes.get(0);
    }

    /** All recognized top-level infoboxes in source order; values are raw WikiText. */
    public List<WikiInfobox> getInfoboxes() {
        return new WikiInfoboxExtractor().extractAll(this);
    }

    /** Raw ordered fields of the first infobox, or an empty map if none exists. */
    public Map<String, String> getInfoboxFields() {
        WikiInfobox infobox = getInfobox();
        return infobox == null ? Map.of() : infobox.fields();
    }

    /** First infobox with best-effort normalized values, or null if absent. */
    public WikiInfobox getNormalizedInfobox() {
        List<WikiInfobox> boxes = getNormalizedInfoboxes();
        return boxes.isEmpty() ? null : boxes.get(0);
    }

    /** All infoboxes with best-effort normalized values in source order. */
    public List<WikiInfobox> getNormalizedInfoboxes() {
        return new WikiInfoboxExtractor().extractAllNormalized(this);
    }

    /** Best-effort normalized fields of the first infobox, or an empty map. */
    public Map<String, String> getNormalizedInfoboxFields() {
        WikiInfobox infobox = getNormalizedInfobox();
        return infobox == null ? Map.of() : infobox.fields();
    }
}
