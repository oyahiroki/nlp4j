package nlp4j.wiki.parser;

import java.util.List;
import java.util.Optional;

/** Raw template data: no MediaWiki expansion has been performed. */
public record WikiTemplate(String name, WikiTextRange range, List<WikiParameter> parameters) {
    public WikiTemplate { parameters = List.copyOf(parameters); }
    public Optional<String> getParameter(String name) {
        return parameters.stream().filter(p -> name.equals(p.name()))
                .reduce((a, b) -> b).map(WikiParameter::rawValue);
    }
    public Optional<String> getArgument(int number) {
        return parameters.stream().filter(p -> p.positional() && p.position() == number)
                .findFirst().map(WikiParameter::rawValue);
    }
    public String raw(String source) { return range.extract(source); }
}
