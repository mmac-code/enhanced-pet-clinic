package sample.ui.config.export;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.apache.commons.lang3.StringUtils;

/**
 * Simple CSV export utility.
 * Replaces the former Dandelion-based CsvExport.
 */
public class CsvExport {

	private static final String SEPARATOR_CHAR = ",";

	public static void writeCsv(OutputStream output, List<String> headers, List<List<String>> rows) throws IOException {
		PrintWriter writer = new PrintWriter(new OutputStreamWriter(output, StandardCharsets.UTF_8));

		if (headers != null && !headers.isEmpty()) {
			writer.println(headers.stream()
					.map(CsvExport::escapeField)
					.reduce((a, b) -> a + SEPARATOR_CHAR + b)
					.orElse(""));
		}

		for (List<String> row : rows) {
			writer.println(row.stream()
					.map(CsvExport::escapeField)
					.reduce((a, b) -> a + SEPARATOR_CHAR + b)
					.orElse(""));
		}

		writer.flush();
	}

	private static String escapeField(String value) {
		if (StringUtils.isBlank(value)) {
			return "\"\"";
		}
		return "\"" + value.replace("\"", "\"\"") + "\"";
	}
}
