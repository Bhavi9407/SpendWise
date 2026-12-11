import java.util.ArrayList;
import java.util.List;

/**
 * Small CSV helpers shared by the local data managers.
 */
public final class CsvSupport {
    private CsvSupport() {
    }

    public static String escape(String value) {
        String escaped = value.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\"")
                || escaped.contains("\n") || escaped.contains("\r")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }

    public static List<String> parseLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean insideQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char current = line.charAt(i);
            if (current == '"') {
                if (insideQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    field.append('"');
                    i++;
                } else {
                    insideQuotes = !insideQuotes;
                }
            } else if (current == ',' && !insideQuotes) {
                fields.add(field.toString());
                field.setLength(0);
            } else {
                field.append(current);
            }
        }
        if (insideQuotes) {
            throw new IllegalArgumentException("Unclosed quoted CSV field");
        }
        fields.add(field.toString());
        return fields;
    }

    public static List<List<String>> parseRecords(String csv) {
        List<List<String>> records = new ArrayList<>();
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        boolean recordStarted = false;

        for (int i = 0; i < csv.length(); i++) {
            char current = csv.charAt(i);
            if (current == '"') {
                if (quoted && i + 1 < csv.length() && csv.charAt(i + 1) == '"') {
                    field.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
                recordStarted = true;
            } else if (current == ',' && !quoted) {
                fields.add(field.toString());
                field.setLength(0);
                recordStarted = true;
            } else if ((current == '\n' || current == '\r') && !quoted) {
                fields.add(field.toString());
                field.setLength(0);
                records.add(fields);
                fields = new ArrayList<>();
                recordStarted = false;
                if (current == '\r' && i + 1 < csv.length() && csv.charAt(i + 1) == '\n') i++;
            } else {
                field.append(current);
                recordStarted = true;
            }
        }
        if (quoted) throw new IllegalArgumentException("Unclosed quoted CSV field");
        if (recordStarted || field.length() > 0 || !fields.isEmpty()) {
            fields.add(field.toString());
            records.add(fields);
        }
        return records;
    }
}
