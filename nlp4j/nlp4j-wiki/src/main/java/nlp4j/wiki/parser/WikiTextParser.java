package nlp4j.wiki.parser;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parse structural constructs without expanding the MediaWiki template
 * language.
 */
public final class WikiTextParser {
	private static final Pattern HEADING = Pattern.compile("(?m)^(={2,6})[ \t]*(.*?)[ \t]*\\1[ \t]*$");
	private final WikiTextScanner scanner = new WikiTextScanner();

	public WikiDocument parse(String source) {
		List<WikiNode> nodes = scanner.scan(source);
		List<WikiTemplate> templates = new ArrayList<>();
		for (WikiNode node : nodes) {
			if (node.kind() == WikiNode.Kind.TEMPLATE) {
				templates.add(parseTemplate(source, node.range(), nodes));
			}
		}
		List<WikiHeading> headings = new ArrayList<>();
		Matcher matcher = HEADING.matcher(source);
		while (matcher.find()) {
			int start = matcher.start();
			boolean inside = nodes.stream().anyMatch(n -> n.range().start() <= start && start < n.range().end());
			if (!inside)
				headings.add(new WikiHeading(matcher.group(1).length(), matcher.group(2).trim(),
						new WikiTextRange(matcher.start(), matcher.end())));
		}
		return new WikiDocument(source, nodes, templates, headings);
	}

	private WikiTemplate parseTemplate(String source, WikiTextRange range, List<WikiNode> nodes) {
		int begin = range.start() + 2, end = range.end() - 2;
		List<Integer> separators = scanner.topLevelDelimiters(source, begin, end, '|', nodes);
		int firstEnd = separators.isEmpty() ? end : separators.get(0);
		String name = source.substring(begin, firstEnd).trim().replace('_', ' ');
		List<WikiParameter> params = new ArrayList<>();
		int positional = 0;
		for (int j = 0; j < separators.size(); j++) {
			int argStart = separators.get(j) + 1;
			int argEnd = j + 1 < separators.size() ? separators.get(j + 1) : end;
			List<Integer> equals = scanner.topLevelDelimiters(source, argStart, argEnd, '=', nodes);
			if (equals.isEmpty()) {
				params.add(new WikiParameter(null, source.substring(argStart, argEnd).trim(), ++positional));
			} else {
				int eq = equals.get(0);
				params.add(new WikiParameter(source.substring(argStart, eq).trim(),
						source.substring(eq + 1, argEnd).trim(), 0));
			}
		}
		return new WikiTemplate(name, range, params);
	}
}
