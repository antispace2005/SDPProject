package awesometeam.subsystems;

import java.io.IOException;
import java.io.PushbackReader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Reads and writes the store's UTF-8 CSV records. */
final class CsvFile {
    /** Prevents construction of the CSV utility class. */
    private CsvFile() {
    }

    /**
     * Validates the header and passes each subsequent record to the consumer.
     * A missing file supplies no records. Diagnostics use logical CSV row numbers.
     *
     * @param file the file to read
     * @param header the expected column names in order
     * @param consumer the handler for each data row
     * @throws IOException if the file is unreadable or a record is invalid
     */
    static void read(Path file, List<String> header, RowConsumer consumer) throws IOException {
        try (PushbackReader reader = new PushbackReader(Files.newBufferedReader(file))) {
            if (!header.equals(readRow(reader, file, 1))) {
                throw rowError(file, 1, "Expected header " + String.join(",", header), null);
            }
            for (int rowNumber = 2; ; rowNumber++) {
                List<String> row = readRow(reader, file, rowNumber);
                if (row == null) {
                    break;
                }
                if (row.size() != header.size()) {
                    throw rowError(file, rowNumber, "Expected " + header.size() + " fields", null);
                }
                try {
                    consumer.accept(row);
                } catch (RuntimeException invalid) {
                    throw rowError(file, rowNumber, invalid.getMessage(), invalid);
                }
            }
        } catch (NoSuchFileException missing) {
            // A directory can start without any saved data.
        }
    }

    /**
     * Writes a row, quoting fields that contain delimiters, quotes, or line breaks.
     *
     * @param writer the CSV output
     * @param row the field values in column order
     * @throws IOException if the row cannot be written
     */
    static void writeRow(Writer writer, List<String> row) throws IOException {
        for (int index = 0; index < row.size(); index++) {
            if (index != 0) {
                writer.write(',');
            }
            String field = row.get(index);
            if (field.indexOf(',') >= 0 || field.indexOf('"') >= 0
                    || field.indexOf('\n') >= 0 || field.indexOf('\r') >= 0) {
                writer.write('"');
                writer.write(field.replace("\"", "\"\""));
                writer.write('"');
            } else {
                writer.write(field);
            }
        }
        writer.write('\n');
    }

    /** Reads one logical record, including quoted line breaks, or returns null at end of input. */
    private static List<String> readRow(PushbackReader reader, Path file, int rowNumber) throws IOException {
        int next = reader.read();
        if (next == -1) {
            return null;
        }
        List<String> fields = new ArrayList<>();
        while (true) {
            StringBuilder field = new StringBuilder();
            if (next == '"') {
                next = readQuotedField(reader, field, file, rowNumber);
            } else {
                while (next != ',' && next != '\n' && next != '\r' && next != -1) {
                    if (next == '"') {
                        throw rowError(file, rowNumber, "Unexpected quote in an unquoted field", null);
                    }
                    field.append((char) next);
                    next = reader.read();
                }
            }
            fields.add(field.toString());

            switch (next) {
                case ',' -> next = reader.read();
                case '\r' -> {
                    int afterCr = reader.read();
                    if (afterCr != '\n' && afterCr != -1) {
                        reader.unread(afterCr);
                    }
                    return fields;
                }
                case '\n', -1 -> {
                    return fields;
                }
                default -> throw rowError(file, rowNumber, "Unexpected character after a quoted field", null);
            }
        }
    }

    /** Decodes doubled quotes and returns the first character after the closing quote. */
    private static int readQuotedField(PushbackReader reader, StringBuilder field, Path file, int rowNumber)
            throws IOException {
        for (int next = reader.read(); next != -1; next = reader.read()) {
            if (next == '"') {
                int afterQuote = reader.read();
                if (afterQuote != '"') {
                    return afterQuote;
                }
            }
            field.append((char) next);
        }
        throw rowError(file, rowNumber, "Unterminated quoted field", null);
    }

    /** Builds a parsing error with the file path and logical row number. */
    private static IOException rowError(Path file, int row, String reason, Throwable cause) {
        return new IOException(file + " row " + row + ": " + reason, cause);
    }

    /** Consumes a validated row from a CSV file. */
    @FunctionalInterface
    interface RowConsumer {
        /** Accepts the field values in header order. */
        void accept(List<String> row);
    }
}
