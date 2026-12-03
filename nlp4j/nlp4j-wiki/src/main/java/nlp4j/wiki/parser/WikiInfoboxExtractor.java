package nlp4j.wiki.parser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Extracts ordered key/value fields from top-level infobox-like templates. */
public final class WikiInfoboxExtractor {
    private final WikiTextRenderer renderer = new WikiTextRenderer();

    /** Raw values, including nested WikiText. Duplicates: last value wins, retaining first key position. */
    public Optional<Map<String, String>> extract(WikiDocument doc, String templateName) {
        return doc.getTemplate(templateName).map(t -> fields(t, false, false));
    }

    /** Raw values, optionally excluding empty fields. */
    public Optional<Map<String, String>> extract(WikiDocument doc, String templateName,
                                                  boolean omitEmpty) {
        return doc.getTemplate(templateName).map(t -> fields(t, false, omitEmpty));
    }

    /** Best-effort plain text; unknown template markup is preserved to avoid silent data loss. */
    public Optional<Map<String, String>> extractNormalized(WikiDocument doc, String templateName) {
        return extractNormalized(doc, templateName, false);
    }

    public Optional<Map<String, String>> extractNormalized(WikiDocument doc, String templateName,
                                                            boolean omitEmpty) {
        return doc.getTemplate(templateName).map(t -> fields(t, true, omitEmpty));
    }

    /** Finds all recognized top-level infoboxes, including ActorActress and 基礎情報 variants. */
    public List<WikiInfobox> extractAll(WikiDocument doc) {
        List<WikiInfobox> found = new ArrayList<>();
        for (WikiTemplate template : doc.templates()) {
            if (isInfoboxName(template.name()) && isTopLevel(doc, template)) {
                found.add(new WikiInfobox(template.name(), fields(template, false, false)));
            }
        }
        return List.copyOf(found);
    }

    /** Normalized form of extractAll; unknown markup remains visible. */
    public List<WikiInfobox> extractAllNormalized(WikiDocument doc) {
        List<WikiInfobox> found = new ArrayList<>();
        for (WikiTemplate template : doc.templates()) {
            if (isInfoboxName(template.name()) && isTopLevel(doc, template)) {
                found.add(new WikiInfobox(template.name(), fields(template, true, false)));
            }
        }
        return List.copyOf(found);
    }

    private boolean isTopLevel(WikiDocument doc, WikiTemplate template) {
        return doc.nodes().stream().anyMatch(n -> n.kind() == WikiNode.Kind.TEMPLATE
                && n.depth() == 1 && n.range().equals(template.range()));
    }

    /** Extensible heuristic; this is not a complete catalog of Japanese infobox templates. */
    public static boolean isInfoboxName(String name) {
        String s = name.strip().replace('_', ' ').toLowerCase(Locale.ROOT);
        return s.startsWith("infobox") || s.startsWith("基礎情報")
                || s.equals("actoractress");
    }

    private Map<String, String> fields(WikiTemplate template, boolean normalize, boolean omitEmpty) {
        Map<String, String> values = new LinkedHashMap<>();
        for (WikiParameter parameter : template.parameters()) {
            if (parameter.name() == null || parameter.name().isBlank()) continue;
            String value = normalize ? renderer.renderValue(parameter.rawValue()) : parameter.rawValue();
            // A later duplicate overrides earlier value. Empty values can be omitted as an option.
            if (omitEmpty && value.isBlank()) {
                values.remove(parameter.name());
            } else {
                values.put(parameter.name(), value);
            }
        }
        return Collections.unmodifiableMap(values);
    }
}
