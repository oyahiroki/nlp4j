package nlp4j.util;

import java.io.IOException;
import java.nio.file.Path;

/**
 * A functional interface for validating a file.
 */
@FunctionalInterface
public interface FileValidator {

	/**
	 * Validates the specified file.
	 *
	 * @param file the file to validate
	 * @return true if the file is valid
	 * @throws IOException if an I/O error occurs
	 */
	boolean validate(Path file) throws IOException;

}