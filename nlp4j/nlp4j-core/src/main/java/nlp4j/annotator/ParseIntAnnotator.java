package nlp4j.annotator;

import java.lang.invoke.MethodHandles;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import nlp4j.AbstractDocumentAnnotator;
import nlp4j.Document;
import nlp4j.DocumentAnnotator;
import nlp4j.FieldAnnotator;

/**
 * 指定したフィールドを整数に変換する
 * 
 * @author Hiroki Oya
 *
 */
public class ParseIntAnnotator extends AbstractDocumentAnnotator implements DocumentAnnotator, FieldAnnotator {

	private static final Logger logger = LogManager.getLogger(MethodHandles.lookup().lookupClass());

	private String target;

	static private final String regex = "[^0-9]";

	@Override
	public void setProperty(String key, String value) {

		super.setProperty(key, value);

		if (key != null && key.equals("target")) {
			target = value;
		}
	}

	@Override
	public void annotate(Document doc) throws Exception {

		if (target != null) {
			Object val = doc.getAttribute(target);
			if (val != null) {
				String val2 = val.toString().replaceAll(regex, "");

				if (val2 == null) {
					logger.info("value: null");
					doc.remove(target);
					return;
				}
				if (val2.isEmpty()) {
					logger.info("value: {empty}");
					doc.remove(target);
					return;
				}

				try {
					int n = Integer.parseInt(val2);
					doc.putAttribute(target, n);
				} catch (NumberFormatException e) {
//					e.printStackTrace();
					logger.warn("info: value is not integer: " + val2);
					doc.remove(target);
				}
			}
		}

	}

}
