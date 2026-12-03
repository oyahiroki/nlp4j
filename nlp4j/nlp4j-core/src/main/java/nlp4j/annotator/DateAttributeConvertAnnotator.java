package nlp4j.annotator;

import java.lang.invoke.MethodHandles;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import nlp4j.AbstractDocumentAnnotator;
import nlp4j.Document;
import nlp4j.DocumentAnnotator;
import nlp4j.FieldAnnotator;

/**
 * 文字列形式の日付を java.util.Date に変換する<br>
 * プロパティ<br>
 * target: 対象のフィールド<br>
 * format: SimpleDateFormat形式<br>
 * 
 * @author Hiroki Oya
 * @since 1.3
 *
 */
public class DateAttributeConvertAnnotator extends AbstractDocumentAnnotator
		implements DocumentAnnotator, FieldAnnotator {

	private static final Logger logger = LogManager.getLogger(MethodHandles.lookup().lookupClass());

	private String target = "date";
	private String format = null;
	private SimpleDateFormat sdf = null;

	@Override
	public void setProperty(String key, String value) {

		super.setProperty(key, value);

		if (key.equals("target")) {
			this.target = value;
		} //
		else if (key.equals("format")) {
			this.format = value;
		}

	}

	@Override
	public void annotate(Document doc) throws Exception {

		if (this.target == null) {
			return;
		}
		if (this.format == null) {
			return;
		}

		Object obj = doc.getAttribute(target);

		if (obj != null && obj instanceof Date == false) {
			String value = obj.toString();

			if (value == null) {
				logger.info("value: null");
				return;
			}
			if (value.isEmpty()) {
				logger.info("value: {empty}");
				return;
			}

			if (this.sdf == null) {
				sdf = new SimpleDateFormat(this.format);
			}

			try {
				Date d = sdf.parse(value);
				doc.putAttribute(target, d);
			} catch (ParseException e) {
				System.err.println("info: value is not date: " + value);
				e.printStackTrace();
				doc.remove(target);
			}

		}

	}

}
