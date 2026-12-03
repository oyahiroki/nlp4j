package nlp4j.wiki.parser;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lightweight structural scanner. It does not expand templates or implement
 * the full MediaWiki grammar. Original offsets are preserved.
 */
public final class WikiTextScanner {
    private static final Pattern OPEN_TAG = Pattern.compile(
        "<\\s*(nowiki|pre|source|syntaxhighlight|math|code|ref)\\b[^>]*>", Pattern.CASE_INSENSITIVE);
    private static final Set<String> PROTECTED = Set.of("nowiki", "pre", "source", "syntaxhighlight", "math", "code", "ref");
    private record Frame(WikiNode.Kind kind, int start, int depth) {}

    public List<WikiNode> scan(String text) {
        if (text == null) throw new IllegalArgumentException("text is null");
        List<WikiNode> nodes = new ArrayList<>();
        Deque<Frame> stack = new ArrayDeque<>();
        for (int i = 0; i < text.length();) {
            if (text.startsWith("<!--", i)) {
                int close = text.indexOf("-->", i + 4);
                int end = close < 0 ? text.length() : close + 3;
                nodes.add(new WikiNode(WikiNode.Kind.COMMENT, new WikiTextRange(i, end), stack.size()));
                i = end; continue;
            }
            if (text.charAt(i) == '<') {
                Matcher match = OPEN_TAG.matcher(text);
                match.region(i, text.length());
                if (match.lookingAt()) {
                    String tag = match.group(1).toLowerCase(Locale.ROOT);
                    if (PROTECTED.contains(tag)) {
                        int end = match.end();
                        if (!text.substring(i, end).matches("(?s).*?/\\s*>")) {
                            Pattern closing = Pattern.compile("</\\s*" + tag + "\\s*>", Pattern.CASE_INSENSITIVE);
                            Matcher cm = closing.matcher(text);
                            end = cm.find(end) ? cm.end() : text.length();
                        }
                        nodes.add(new WikiNode(WikiNode.Kind.PROTECTED_TAG, new WikiTextRange(i, end), stack.size()));
                        i = end; continue;
                    }
                }
            }
            if (text.startsWith("{{{", i)) {
                stack.push(new Frame(WikiNode.Kind.PARAMETER, i, stack.size()+1)); i += 3; continue;
            }
            if (text.startsWith("{{", i)) {
                stack.push(new Frame(WikiNode.Kind.TEMPLATE, i, stack.size()+1)); i += 2; continue;
            }
            if (text.startsWith("[[", i)) {
                stack.push(new Frame(WikiNode.Kind.LINK, i, stack.size()+1)); i += 2; continue;
            }
            if (text.startsWith("{|", i) && isLineStart(text, i)) {
                stack.push(new Frame(WikiNode.Kind.TABLE, i, stack.size()+1)); i += 2; continue;
            }
            if (!stack.isEmpty()) {
                Frame top = stack.peek();
                String ending = switch (top.kind()) {
                    case PARAMETER -> "}}}";
                    case TEMPLATE -> "}}";
                    case LINK -> "]]";
                    case TABLE -> "|}";
                    default -> "";
                };
                if (text.startsWith(ending, i) && (top.kind() != WikiNode.Kind.TABLE || isLineStart(text, i))) {
                    stack.pop();
                    nodes.add(new WikiNode(top.kind(), new WikiTextRange(top.start(), i + ending.length()), top.depth()));
                    i += ending.length(); continue;
                }
            }
            i++;
        }
        nodes.sort(Comparator.comparingInt((WikiNode n) -> n.range().start())
                .thenComparing((a,b) -> Integer.compare(b.range().end(), a.range().end())));
        return List.copyOf(nodes);
    }

    /** True if only spaces/tabs precede index i on its line. */
    private static boolean isLineStart(String text, int i) {
        for (int k = i - 1; k >= 0; k--) {
            char c = text.charAt(k);
            if (c == '\n' || c == '\r') return true;
            if (c != ' ' && c != '\t') return false;
        }
        return true;
    }

    /** Returns positions of delimiters outside nested constructs, within [start,end). */
    public List<Integer> topLevelDelimiters(String source, int start, int end, char delimiter, List<WikiNode> nodes) {
        List<Integer> positions = new ArrayList<>();
        int j = 0;
        for (int i = start; i < end;) {
            while (j < nodes.size() && nodes.get(j).range().start() < i) j++;
            if (j < nodes.size()) {
                WikiTextRange range = nodes.get(j).range();
                if (range.start() == i && range.end() <= end && range.end() > i) {
                    i = range.end();
                    j++;
                    continue;
                }
            }
            if (source.charAt(i) == delimiter) positions.add(i);
            i++;
        }
        return positions;
    }
}
