import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Reads and writes transactions in a simple CSV file.
 */
public class FileManager {
    private final Path dataFile = Paths.get("data", "transactions.csv");
    private final List<String> loadWarnings = new ArrayList<>();

    public List<Transaction> loadTransactions() throws IOException {
        List<Transaction> transactions = new ArrayList<>();
        Set<Long> transactionIds = new HashSet<>();
        loadWarnings.clear();
        Files.createDirectories(dataFile.getParent());

        if (!Files.exists(dataFile)) {
            saveTransactions(transactions);
            return transactions;
        }

        try (BufferedReader reader = Files.newBufferedReader(dataFile, StandardCharsets.UTF_8)) {
            String line = reader.readLine(); // Skip the column headings.
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }

                try {
                    List<String> fields = CsvSupport.parseLine(line);
                    if (fields.size() != 6) {
                        throw new IllegalArgumentException("Expected 6 columns");
                    }
                    long id = Long.parseLong(fields.get(0));
                    LocalDate date = LocalDate.parse(fields.get(1));
                    Transaction.Type type = Transaction.Type.valueOf(fields.get(2));
                    double amount = Double.parseDouble(fields.get(5));
                    if (id <= 0 || !Double.isFinite(amount) || amount <= 0
                            || !transactionIds.add(id)) {
                        throw new IllegalArgumentException("Invalid or duplicate transaction");
                    }
                    transactions.add(new Transaction(id, date, type, fields.get(3),
                            fields.get(4), amount));
                } catch (RuntimeException exception) {
                    loadWarnings.add("Skipped invalid transaction on line " + lineNumber + ".");
                }
            }
        }
        return transactions;
    }

    public void saveTransactions(List<Transaction> transactions) throws IOException {
        Files.createDirectories(dataFile.getParent());
        try (BufferedWriter writer = Files.newBufferedWriter(dataFile, StandardCharsets.UTF_8)) {
            writer.write("id,date,type,category,description,amount");
            writer.newLine();
            for (Transaction transaction : transactions) {
                writer.write(transaction.getId() + ","
                        + transaction.getDate() + ","
                        + transaction.getType() + ","
                        + CsvSupport.escape(transaction.getCategory()) + ","
                        + CsvSupport.escape(transaction.getDescription()) + ","
                        + transaction.getAmount());
                writer.newLine();
            }
        }
    }

    public List<String> getLoadWarnings() {
        return new ArrayList<>(loadWarnings);
    }
}
