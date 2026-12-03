package nlp4j.wiki.parser;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Conservative plain-text renderer. Body rendering drops unsupported templates;
 * value rendering preserves them to avoid silent loss in extracted infobox fields.
 * No MediaWiki template expansion or Lua execution is performed.
 */
public final class WikiTextRenderer {
    private final WikiTextParser parser = new WikiTextParser();

    /** Body rendering: unsupported templates are removed. */
    public String render(String wikiText) {
        return renderRange(parser.parse(wikiText), 0, wikiText.length());
    }

    /** Infobox value rendering: unsupported templates are retained verbatim. */
    public String renderValue(String wikiText) {
        return renderRange(parser.parse(wikiText), 0, wikiText.length(), true);
    }

    public String renderRange(WikiDocument doc, int start, int end) {
        return renderRange(doc, start, end, false);
    }

    private String renderRange(WikiDocument doc, int start, int end, boolean preserveUnknown) {
        String text = doc.source();
        List<WikiNode> top = doc.nodes().stream()
                .filter(n -> n.range().start() >= start && n.range().end() <= end)
                .filter(n -> doc.nodes().stream().noneMatch(parent -> parent != n
                    && parent.range().start() >= start && parent.range().end() <= end
                    && parent.range().start() <= n.range().start()
                    && parent.range().end() >= n.range().end()
                    && (parent.range().start() != n.range().start() || parent.range().end() != n.range().end())))
                .sorted(Comparator.comparingInt(n -> n.range().start())).toList();
        StringBuilder out = new StringBuilder();
        int cursor = start;
        for (WikiNode node : top) {
            if (node.range().start() < cursor) continue;
            out.append(text, cursor, node.range().start());
            String raw = node.raw(text);
            switch (node.kind()) {
                case COMMENT, PROTECTED_TAG -> { /* ignore comments and references */ }
                case TABLE -> { if (preserveUnknown) out.append(raw); }
                case PARAMETER -> { if (preserveUnknown) out.append(raw); }
                case LINK -> {
                    String inside = raw.substring(2, raw.length()-2);
                    String[] parts = inside.split("\\|", -1);
                    if (!inside.startsWith("Category:") && !inside.startsWith("File:")
                            && !inside.startsWith("ファイル:") && !inside.startsWith("カテゴリ:")) {
                        out.append(preserveUnknown ? renderValue(parts[parts.length-1])
                                : render(parts[parts.length-1]));
                    }
                }
                case TEMPLATE -> out.append(renderTemplate(raw, preserveUnknown));
            }
            cursor = node.range().end();
        }
        out.append(text, cursor, end);
        return clean(out.toString()).trim();
    }

    private String renderTemplate(String raw, boolean preserveUnknown) {
        WikiDocument parsed = parser.parse(raw);
        WikiTemplate template = parsed.templates().stream()
                .filter(t -> t.range().start() == 0 && t.range().end() == raw.length())
                .findFirst().orElse(null);
        if (template == null) return preserveUnknown ? raw : "";
        String name = template.name();
        if (name.equalsIgnoreCase("JPN")) return "日本";
        if (name.equals("生年月日と年齢") || name.equals("生年月日")) {
            String date = isoDate(template);
            if (date != null) return date;
        }
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.equals("lang") || lower.startsWith("lang-")) {
            // {{lang|en|X}} -> X (2nd arg); {{lang-en|X}}, {{lang-fr-short|X}} -> X (1st arg)
            int index = lower.equals("lang") ? 2 : 1;
            Optional<String> text = template.getArgument(index);
            if (text.isPresent()) return render(text.get());
        }
        if (name.equals("読み仮名 ruby不使用")) {
            String display = template.getArgument(1).map(this::render).orElse("");
            String reading = template.getArgument(2).map(this::render).orElse("");
            String extra = template.getArgument(3).map(this::render).orElse("");
            return display + "（" + reading + (extra.isBlank() ? "" : "、" + extra.strip()) + "）";
        }
        return preserveUnknown ? raw : "";
    }

    private String isoDate(WikiTemplate template) {
        try {
            String y = template.getArgument(1).orElseThrow().trim();
            String m = template.getArgument(2).orElseThrow().trim();
            String d = template.getArgument(3).orElseThrow().trim();
            if (!y.matches("[0-9]{1,4}") || !m.matches("[0-9]{1,2}") || !d.matches("[0-9]{1,2}")) return null;
            int year = Integer.parseInt(y), month = Integer.parseInt(m), day = Integer.parseInt(d);
            java.time.LocalDate date = java.time.LocalDate.of(year, month, day);
            return String.format(Locale.ROOT, "%04d-%02d-%02d", date.getYear(), date.getMonthValue(), date.getDayOfMonth());
        } catch (RuntimeException ex) { return null; }
    }

    private String clean(String input) {
        return input.replace("'''''", "").replace("'''", "").replace("''", "")
                .replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("(?s)<[^>]*>", "")
                .replace("&nbsp;", " ").replace("&amp;", "&")
                .replaceAll("[ \\t]+", " ");
    }
}
