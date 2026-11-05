# nlp4j-yahoojp

Yahoo! JAPAN Japanese Language Analysis (JLP) module for [NLP4J](https://www.nlp4j.org/).

This library wraps the [Yahoo! JAPAN Developer Network Text Analytics Web APIs](https://developer.yahoo.co.jp/webapi/jlp/) as NLP4J `NlpService` and `DocumentAnnotator` implementations, so Japanese text can be analyzed (morphological analysis and dependency analysis) and turned into NLP4J `Keyword` objects with a few lines of Java.

- Group ID / Artifact ID: `org.nlp4j` / `nlp4j-yahoojp`
- Parent: `org.nlp4j:nlp4j:1.3.1.0`
- Depends on: [`nlp4j-core`](https://mvnrepository.com/artifact/org.nlp4j/nlp4j-core) 1.3.7.16
- Java: 1.8 or later
- License: Apache License, Version 2.0
- Maven Repository: <https://mvnrepository.com/artifact/org.nlp4j/nlp4j-yahoojp>
- API docs (Javadoc): [`docs/index.html`](docs/index.html)

## Features

| Class (package `nlp4j.yhoo_jp`) | Type | Description |
| --- | --- | --- |
| [`YJpMaServiceV2`](src/main/java/nlp4j/yhoo_jp/YJpMaServiceV2.java) | `NlpService` | Calls the Yahoo! JAPAN **Morphological Analysis V2** API (`https://jlp.yahooapis.jp/MAService/V2/parse`). Returns a flat list of `Keyword`s (surface `str`, `lex`, `reading`, part of speech as `facet`). |
| [`YJpDaServiceV2`](src/main/java/nlp4j/yhoo_jp/YJpDaServiceV2.java) | `NlpService` | Calls the Yahoo! JAPAN **Dependency Analysis V2** API (`https://jlp.yahooapis.jp/DAService/V2/parse`). Returns a tree of `KeywordWithDependency`. |
| [`YJpMaAnnotator`](src/main/java/nlp4j/yhoo_jp/YJpMaAnnotator.java) | `DocumentAnnotator` | Annotates a `Document` with morphological analysis results. Analyzes `doc.getText()` by default, or the attributes listed in `targets`. |
| [`YJpDaAnnotatorV2`](src/main/java/nlp4j/yhoo_jp/YJpDaAnnotatorV2.java) | `DocumentAnnotator`, `DependencyAnnotator` | Annotates a `Document` with dependency analysis results. |
| [`YjpAllAnnotator`](src/main/java/nlp4j/yhoo_jp/YjpAllAnnotator.java) | `DocumentAnnotator` | Merges morphological and dependency analysis. In addition to the plain morphemes, it adds dependency-based compound keywords such as `名詞...動詞` (noun...verb) or `名詞...形容詞` (noun...adjective), with negation handling (e.g. `読む...ない`). |
| [`YJpMaServiceResponseHandler`](src/main/java/nlp4j/yhoo_jp/YJpMaServiceResponseHandler.java), [`YJpDaServiceResponseHandlerV2`](src/main/java/nlp4j/yhoo_jp/YJpDaServiceResponseHandlerV2.java) | Response parsers | Parse Yahoo! JAPAN API responses into `Keyword` / `KeywordWithDependency` objects. |
| [`NlpConsole`](src/main/java/nlp4j/yhoo_jp/NlpConsole.java) | CLI | Interactive console that runs `YJpDaAnnotatorV2` through NLP4J's `NlpCLI`. |

The old V1 (XML) service/annotator classes are kept for reference under [`src/deprecated`](src/deprecated) and are not part of the build.

## Requirements

1. Java 8+ and Maven.
2. A Yahoo! JAPAN **Application ID (Client ID)**. Create one at <https://e.developer.yahoo.co.jp/dashboard/>.
3. Network access to `https://jlp.yahooapis.jp/`.

## Installation

Add the dependency to your `pom.xml` (check [Maven Repository](https://mvnrepository.com/artifact/org.nlp4j/nlp4j-yahoojp) for the latest version):

```xml
<dependency>
    <groupId>org.nlp4j</groupId>
    <artifactId>nlp4j-yahoojp</artifactId>
    <version>1.3.7.13</version>
</dependency>
```

## Configuration

The Application ID is read from the Java system property `yhoo_jp.appid`:

```
java -Dyhoo_jp.appid={your_app_id} ...
```

If the property is not set, the services fall back to `DefaultEnv.YHOO_JP_API_ID` from `nlp4j-core` and print a warning to `System.err`. Use your own Application ID for any real use. The ID is sent in the `User-Agent` header (`Yahoo AppID: <id>`) of each JSON-RPC 2.0 request.

## Usage

### Morphological analysis

```java
String text = "今日は走って学校に行きました。";

YJpMaServiceV2 service = new YJpMaServiceV2();
List<Keyword> kwds = service.getKeywords(text);
for (Keyword kwd : kwds) {
    System.out.println(kwd);
}
```

Output:

```
Keyword [facet=名詞, lex=今日, str=今日, reading=きょう, begin=0, end=2]
Keyword [facet=助詞, lex=は, str=は, reading=は, begin=2, end=3]
Keyword [facet=動詞, lex=走る, str=走っ, reading=はしっ, begin=3, end=5]
Keyword [facet=助詞, lex=て, str=て, reading=て, begin=5, end=6]
Keyword [facet=名詞, lex=学校, str=学校, reading=がっこう, begin=6, end=8]
Keyword [facet=助詞, lex=に, str=に, reading=に, begin=8, end=9]
Keyword [facet=動詞, lex=行く, str=行き, reading=いき, begin=9, end=11]
Keyword [facet=助動詞, lex=ます, str=まし, reading=まし, begin=11, end=13]
Keyword [facet=助動詞, lex=た, str=た, reading=た, begin=13, end=14]
Keyword [facet=特殊, lex=。, str=。, reading=。, begin=14, end=15]
```

### Dependency analysis

```java
YJpDaServiceV2 service = new YJpDaServiceV2();
NlpServiceResponse response = service.process("今日はいい天気です");

for (Keyword kwd : response.getKeywords()) {
    System.out.println(((KeywordWithDependency) kwd).toStringAsXml());
}
```

`response.getOriginalResponseBody()` returns the raw JSON returned by the API.

### Document annotators

```java
Document doc = new DefaultDocument();
doc.setText("私は本を読まない。");

DocumentAnnotator annotator = new YjpAllAnnotator(); // or YJpMaAnnotator / YJpDaAnnotatorV2
annotator.annotate(doc);

for (Keyword kwd : doc.getKeywords("名詞...動詞")) {
    System.out.println(kwd.getFacet() + ":" + kwd.getLex());
}
```

### Keyword extraction with NLP4J indexer

```java
List<Document> docs = new ArrayList<>();
// ... create documents with doc.setText(...) and doc.putAttribute("item", ...)

DocumentAnnotator annotator = new YJpMaAnnotator();
annotator.annotate(docs);

DocumentIndexer index = new SimpleDocumentIndex();
index.addDocuments(docs);

List<Keyword> kwds = index.getKeywords("名詞", "item=Nissan");
for (Keyword kwd : kwds) {
    System.out.println(String.format("%.1f,%s", kwd.getCorrelation(), kwd.getLex()));
}
```

See the full runnable example in [`HelloTextMiningMain1`](src/test/java/example/HelloTextMiningMain1.java).

### Interactive console

Run `nlp4j.yhoo_jp.NlpConsole` with `-Dyhoo_jp.appid={your_app_id}` to type Japanese sentences and see dependency analysis output.

## Examples

Located in [`src/test/java/example`](src/test/java/example):

- `YJpMorphologicalAnalysisExampleMain1` / `2` / `3` - morphological analysis
- `HelloTextMiningMain1` / `2` - keyword extraction with annotator + indexer
- `DocumentProcessExample1Main` - document processing

## Project layout

```
src/main/java/nlp4j/yhoo_jp/   Library source (services, annotators, response handlers, console)
src/test/java/                 JUnit 4 test cases and example programs
src/test/resources/            Sample API responses (XML / JSON) used by the tests
src/deprecated/                Deprecated V1 (XML API) classes, not compiled
docs/                          Generated Javadoc
```

## Build and test

```
mvn test
```

Note: tests such as `YjpAllAnnotatorTestCase`, `YJpMaAnnotatorTestCase` and `YJpMaServiceV2TestCase` call the live Yahoo! JAPAN API, so they need network access and a valid `yhoo_jp.appid`. Pass it to the test JVM, e.g. `mvn test -DargLine="-Dyhoo_jp.appid={your_app_id}"`. The response handler tests run against the saved responses in `src/test/resources`.

## Build for release

```
mvn -DperformRelease=true clean deploy
```

## Links

- NLP4J: <https://www.nlp4j.org/> / <https://github.com/oyahiroki/nlp4j>
- Yahoo! JAPAN Text Analytics Web API: <https://developer.yahoo.co.jp/webapi/jlp/>
- Morphological Analysis V2: <https://developer.yahoo.co.jp/webapi/jlp/ma/v2/parse.html>
- Dependency Analysis V2: <https://developer.yahoo.co.jp/webapi/jlp/da/v2/parse.html>

## Author

Hiroki Oya (<oyahiroki@gmail.com>)
