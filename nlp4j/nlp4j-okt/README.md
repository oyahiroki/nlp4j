# nlp4j-okt

Korean morphological analysis plugin for [NLP4J](https://github.com/oyahiroki/nlp4j), built on [Open Korean Text](https://github.com/open-korean-text/open-korean-text) (OKT).

It provides `OktAnnotator`, a `DocumentAnnotator` that normalizes and tokenizes Korean text and adds the resulting tokens to an NLP4J `Document` as `Keyword`s.

## Coordinates

```xml
<dependency>
  <groupId>org.nlp4j</groupId>
  <artifactId>nlp4j-okt</artifactId>
  <version>1.0.0.0</version>
</dependency>
```

## Dependencies

| Artifact | Version |
|---|---|
| `org.nlp4j:nlp4j-core` | 1.3.7.16 |
| `org.openkoreantext:open-korean-text` | 2.1.0 |
| `junit:junit` (test) | 3.8.2 |

## Usage

```java
import nlp4j.Document;
import nlp4j.DocumentBuilder;
import nlp4j.Keyword;
import nlp4j.okt.annotator.OktAnnotator;

OktAnnotator ann = new OktAnnotator();
ann.setProperty("target", "text");   // document attribute(s) to analyze

Document doc = new DocumentBuilder()
        .text("오늘은 날씨가 좋아서 걸어서 학교에 갔다.")
        .build();

ann.annotate(doc);

for (Keyword kwd : doc.getKeywords()) {
    System.out.println(kwd);
}
```

## How it works

[`OktAnnotator`](src/main/java/nlp4j/okt/annotator/OktAnnotator.java) (package `nlp4j.okt.annotator`) processes each attribute listed in the `target` property:

1. Reads the attribute value as a string.
2. Normalizes it with `OpenKoreanTextProcessorJava.normalize`.
3. Tokenizes it with `OpenKoreanTextProcessorJava.tokenize`.
4. For each token, builds a `Keyword` and adds it to the document:

| Keyword field | Source |
|---|---|
| `begin` / `end` | token offset / offset + length |
| `lex` | token stem (falls back to the surface text if the stem is empty) |
| `str` | token surface text |
| `upos`, `facet` | Universal POS mapped from the OKT part of speech |

### POS mapping

| Open Korean Text POS | NLP4J `UPOS20` |
|---|---|
| `Noun` | `NOUN` |
| `Verb` | `VERB` |
| `Adjective` | `ADV` |
| `Josa` (particle) | `ADP` |
| `Punctuation` | `PUNCT` |
| anything else | `X` |

## Project layout

```
src/
├── main/java/nlp4j/okt/
│   ├── package-info.java
│   └── annotator/OktAnnotator.java
└── test/java/
    ├── hello/                      # Open Korean Text sample programs
    │   ├── HelloOpenKoreanTextMain.java
    │   └── HelloOpenKoreanTextMain2.java
    └── nlp4j/okt/annotator/OktAnnotatorTestCase.java
```

## Build and test

```
mvn clean test
mvn package
```

`OktAnnotatorTestCase` runs the annotator on several Korean sentences and prints the resulting JSON document and keywords.

## License

Apache License, Version 2.0

### TAGS
韓国語 KOREAN KO 한국어

