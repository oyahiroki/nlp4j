package nlp4j.azure.search.importer;

import java.io.IOException;
import java.lang.invoke.MethodHandles;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import nlp4j.AbstractDocumentImporter;
import nlp4j.Document;
import nlp4j.DocumentImporter;
import nlp4j.azure.search.AzureSearchClient;
import nlp4j.impl.DefaultResponse;
import nlp4j.util.DocumentUtil;
import nlp4j.util.JsonUtils;

/**
 * @author Hiroki Oya
 * @since 1.3
 *
 */
public class AzureSearchDocumentImporter extends AbstractDocumentImporter implements DocumentImporter {

	static private Logger logger = LogManager.getLogger(MethodHandles.lookup().lookupClass());

	/**
	 * Property name: max number of documents sent in one request (default: 100)
	 */
	public static final String PROP_COMMIT_SIZE = "commit_size";

	public static final int DEFAULT_COMMIT_SIZE = 500;

	/** Buffered documents ("value" array) waiting to be uploaded */
	private JsonArray requestValueArray = new JsonArray();

	private int getCommitSize() {
		String s = super.props.getProperty(PROP_COMMIT_SIZE);
		if (s == null || s.trim().isEmpty()) {
			return DEFAULT_COMMIT_SIZE;
		}
		int n = Integer.parseInt(s.trim());
		if (n < 1) {
			throw new IllegalArgumentException(PROP_COMMIT_SIZE + " must be >= 1: " + s);
		}
		return n;
	}

	/**
	 * Buffers the document. When the number of buffered documents reaches
	 * "commit_size", they are uploaded together.
	 *
	 * API Document :
	 * https://docs.microsoft.com/en-us/rest/api/searchservice/addupdate-or-delete-documents
	 */
	@Override
	public void importDocument(Document doc) throws IOException {

		if (super.debug == true) {
			super.debugPrint(doc);
			return;
		}

		JsonObject requestDoc = DocumentUtil.toJsonObjectForIndex(doc);

		{ // Convert ID to String
			Object idObj = requestDoc.get("id");
			if (idObj != null && (idObj instanceof String) == false) {
				requestDoc.addProperty("id", idObj.toString().replace("\"", ""));
			}
		}

		requestDoc.addProperty("@search.action", "upload");
		requestValueArray.add(requestDoc);

		if (requestValueArray.size() >= getCommitSize()) {
			flush();
		}
	}

	/**
	 * Uploads all buffered documents in a single request.
	 */
	private void flush() throws IOException {

		if (requestValueArray.size() == 0) {
			return;
		}

		AzureSearchClient az = new AzureSearchClient(super.props);

		JsonObject requestDocs = new JsonObject();
		requestDocs.add("value", requestValueArray);

		// reset buffer before posting so that documents are not re-sent
		requestValueArray = new JsonArray();

		logger.info("<request/>");
		if (logger.isDebugEnabled()) {
			logger.debug("<request>");
			logger.debug(JsonUtils.prettyPrint(requestDocs));
			logger.debug("</request>");
		}

		JsonObject res = az.post("index", requestDocs);

		DefaultResponse r = new DefaultResponse();
		r.setMessage(res.get("@message").getAsString());
		r.setResponseCode(res.get("@code").getAsInt());
		r.setOriginalResponseBody(res.toString());

		if (r.getResponseCode() != 200) {
			logger.info("<response responsecode='" + r.getResponseCode() + "'>");
			logger.info(res);
			logger.info("</response>");
			throw new IOException("" + r.getResponseCode() + "," + r.getMessage());
		} else {
			logger.info("<response responsecode='" + r.getResponseCode() + "' />");
		}

	}

	/**
	 * Uploads the remaining buffered documents.
	 */
	@Override
	public void commit() throws IOException {
		logger.info("commit");
		flush();
	}

	@Override
	public void close() {
		logger.info("close");
	}

}
