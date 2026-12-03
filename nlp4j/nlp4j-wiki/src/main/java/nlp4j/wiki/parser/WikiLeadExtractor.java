package nlp4j.wiki.parser;

import java.util.Comparator;
import java.util.List;

/** Extract the first prose sentence after skipping initial metadata templates. */
public final class WikiLeadExtractor {
    private final WikiTextRenderer renderer = new WikiTextRenderer();

    public String extractFirstSentence(WikiDocument doc) {
        String source = doc.source();
        int cursor = 0;
        List<WikiNode> outer = doc.nodes().stream()
                .filter(n -> n.depth() == 1)
                .sorted(Comparator.comparingInt(n -> n.range().start())).toList();
        // Skip only initial standalone metadata templates and comments; retain inline display templates.
        boolean advanced;
        do {
            advanced = false;
            while (cursor < source.length() && Character.isWhitespace(source.charAt(cursor))) cursor++;
            for (WikiNode node : outer) {
                if (node.range().start() != cursor) continue;
                if (node.kind() == WikiNode.Kind.COMMENT ||
                   (node.kind() == WikiNode.Kind.TEMPLATE && shouldSkip(doc, node))) {
                    cursor = node.range().end(); advanced = true; break;
                }
            }
        } while (advanced);
        int end = source.length();
        for (WikiHeading h : doc.headings()) if (h.range().start() >= cursor) {
            end = Math.min(end, h.range().start()); break;
        }
        // Drop stray table-syntax lines (e.g. rows whose "{|" opener lives inside a template).
        String prose = renderer.renderRange(doc, cursor, end)
                .replaceAll("(?m)^[ \\t]*[|!].*(\\r?\\n|$)", "").stripLeading();
        int dot = prose.indexOf('。');
        return dot >= 0 ? prose.substring(0, dot + 1).trim() : prose.strip();
    }

    private boolean shouldSkip(WikiDocument doc, WikiNode node) {
        return doc.templates().stream().filter(t -> t.range().equals(node.range()))
            .anyMatch(t -> {
                String name = t.name().toLowerCase(java.util.Locale.ROOT);
                return name.startsWith("infobox") || name.equals("actoractress")
                        || name.startsWith("基礎情報") || name.equals("出典の明記")
                        || name.equals("複数の問題") || name.equals("独自研究");
            });
    }
}
