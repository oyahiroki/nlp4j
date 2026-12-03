package nlp4j.wiki.parser;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** One infobox result: template name plus ordered immutable fields. */
public record WikiInfobox(String templateName, Map<String, String> fields) {
    public WikiInfobox {
        fields = Collections.unmodifiableMap(new LinkedHashMap<>(fields));
    }
}
