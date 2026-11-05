# nlp4j-azure

NLP4J Library for Microsoft Azure Cloud Services.

`nlp4j-azure` connects [NLP4J](https://github.com/oyahiroki/nlp4j) to
[Azure AI Search (Azure Cognitive Search)](https://learn.microsoft.com/en-us/azure/search/) through its REST API.
It lets you index NLP4J `Document`s, search them, and manage indexes and documents from Java.

## Features

- **Data Importer** for Azure Search: uploads NLP4J documents in batches (`AzureSearchDocumentImporter`)
- **Search Client** for Azure Search: full-text search, facets, and keyword/deviation analysis (`AzureSearch`)
- **Admin tools**: delete documents by query, and download / upload / delete index definitions
  (`AzureSearchDocumentAdmin`, `AzureSearchIndexAdmin`)

## Requirements

- Java (as required by the parent project `org.nlp4j:nlp4j`)
- Maven
- An Azure Search service, an index, and an **admin key**

Main dependencies (see [`pom.xml`](pom.xml)):

| Artifact | Version |
|---|---|
| `org.nlp4j:nlp4j-core` | 1.3.7.16 |
| `com.azure:azure-search-documents` | 11.7.3 |
| `com.squareup.okhttp3:okhttp` | 4.11.0 |

REST API version used: `2024-07-01`.

## Maven

```xml
<dependency>
  <groupId>org.nlp4j</groupId>
  <artifactId>nlp4j-azure</artifactId>
  <version>1.0.0.0</version>
</dependency>
```

## Properties

All classes that talk to the index (`AzureSearchDocumentImporter`, `AzureSearch`, `AzureSearchDocumentAdmin`)
are configured with `setProperty(key, value)`.

| Property | Required | Description |
|---|---|---|
| `service_name` | yes | Azure Search service name (`https://<service_name>.search.windows.net`) |
| `index_name` | yes | Target index name |
| `admin_key` | yes | Admin API key (sent as the `api-key` header) |
| `commit_size` | no | Importer only. Maximum number of documents sent in one request. Default: `500` |

An `InvalidPropertyException` is thrown if a required property is missing.

## Usage

### Import documents

`AzureSearchDocumentImporter` buffers documents and uploads them in batches. Each document is added to the
`value` array of the request (`@search.action = upload`). When the number of buffered documents reaches
`commit_size`, they are sent in a single request. **Call `commit()` at the end** to upload the remaining
documents.

```java
AzureSearchDocumentImporter importer = new AzureSearchDocumentImporter();
importer.setProperty("service_name", "my-service");
importer.setProperty("index_name", "my-index");
importer.setProperty("admin_key", "my-admin-key");
importer.setProperty("commit_size", "100"); // optional

for (Document doc : docs) {
    importer.importDocument(doc); // sent automatically every 100 documents
}
importer.commit(); // uploads the remaining documents
importer.close();
```

Notes:

- If the `id` attribute is not a `String`, it is converted to a `String`.
- When `debug` is enabled, documents are only printed and nothing is sent.
- The buffer is cleared before each request is posted; if the server returns a non-200 response an
  `IOException` is thrown and those documents are not re-sent.

### Search

```java
AzureSearch searcher = new AzureSearch();
searcher.setProperty("service_name", "my-service");
searcher.setProperty("index_name", "my-index");
searcher.setProperty("admin_key", "my-admin-key");

JsonObject res = searcher.search("{'search':'hello', 'count':true, 'top':10}");
```

The request is the JSON body of the
[Search Documents (POST)](https://learn.microsoft.com/en-us/rest/api/searchservice/documents/search-post) API.
`AzureSearch` also provides `searchDeviation(...)` (facet counts over a date facet and a second facet) and
`searchFacet(...)`.

### Delete documents

```java
AzureSearchDocumentAdmin admin = new AzureSearchDocumentAdmin();
admin.setProperty("service_name", "my-service");
admin.setProperty("index_name", "my-index");
admin.setProperty("admin_key", "my-admin-key");

// Search with the given query, then delete the hits by id
admin.searchDelete(requestObj);
```

### Manage index definitions

`AzureSearchIndexAdmin` downloads, uploads, and deletes index definitions (JSON):

```java
AzureSearchIndexAdmin indexAdmin = new AzureSearchIndexAdmin();
indexAdmin.get(adminKey, serviceName, indexName, "collections/search1/index.json");
indexAdmin.post(adminKey, serviceName, "collections/search1/index.json");
indexAdmin.delete(adminKey, serviceName, indexName);
```

## Project Structure

```
src/main/java/nlp4j/azure/search/
├── AzureSearchClient.java            # HTTP client (OkHttp) for the Azure Search REST API
├── importer/
│   └── AzureSearchDocumentImporter.java
├── searcher/
│   └── AzureSearch.java
└── admin/
    ├── AzureSearchDocumentAdmin.java
    ├── AzureSearchIndexAdmin.java
    └── AzureSearchIndexAdmin_ApiVersion20190506.java
```

Sample index definitions are in `src/test/resources/collections/search1/`.

## Tests

The tests under `src/test` call a real Azure Search service. Set the service name, index name, and admin key in
`nlp4j.azure.search.TestEnv` before running them.

```
mvn test
```

## Build for Release

```
mvn -DperformRelease=true clean deploy
```

## References

- [Add, Update or Delete Documents (REST API)](https://learn.microsoft.com/en-us/rest/api/searchservice/addupdate-or-delete-documents)
- [Index operations (REST API)](https://learn.microsoft.com/en-us/rest/api/searchservice/index-operations)
- [Azure SDK for Java - Search](https://github.com/Azure/azure-sdk-for-java/tree/main/sdk/search)
