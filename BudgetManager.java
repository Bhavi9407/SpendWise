import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.YearMonth;
import java.util.Map;
import java.util.TreeMap;

/**
 * Persists the recurring monthly expense budget in data/budget.csv.
 */
public class BudgetManager {
    private final Path budgetFile = Paths.get("data", "budget.csv");
    private String loadWarning;
    private final Map<YearMonth, Double> budgets = new TreeMap<>();

    public Map<YearMonth, Double> loadBudgets() throws IOException {
        Files.createDirectories(budgetFile.getParent());
        if (!Files.exists(budgetFile)) {
            saveBudgets();
            return new TreeMap<>(budgets);
        }

        try (BufferedReader reader = Files.newBufferedReader(budgetFile, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            String line = reader.readLine();
            if (header != null && header.startsWith("month,budget")) {
                int lineNumber = 1;
                while (line != null) {
                    lineNumber++;
                    if (!line.isBlank()) {
                        try {
                            java.util.List<String> fields = CsvSupport.parseLine(line);
                            if (fields.size() == 2) {
                                YearMonth month = YearMonth.parse(fields.get(0));
                                double amount = Double.parseDouble(fields.get(1));
                                if (Double.isFinite(amount) && amount >= 0) {
                                    budgets.put(month, amount);
                                }
                            }
                        } catch (RuntimeException ignored) {
                            loadWarning = "One or more monthly budget rows could not be loaded.";
                        }
                    }
                    line = reader.readLine();
                }
            } else if (line != null && !line.isBlank()) {
                try {
                    double amount = Double.parseDouble(CsvSupport.parseLine(line).get(0));
                    if (Double.isFinite(amount) && amount >= 0) {
                        budgets.put(YearMonth.now(), amount);
                        saveBudgets();
                    }
                } catch (RuntimeException ignored) {
                    loadWarning = "The monthly budget file was invalid; no budget was loaded.";
                }
            }
        }
        return new TreeMap<>(budgets);
    }

    public double loadBudget() throws IOException {
        return getBudget(YearMonth.now());
    }

    public double getBudget(YearMonth month) {
        return budgets.getOrDefault(month, 0.0);
    }

    public void setBudget(YearMonth month, double amount) throws IOException {
        if (!Double.isFinite(amount) || amount < 0) {
            throw new IllegalArgumentException("Budget must be zero or a positive amount.");
        }
        budgets.put(month, amount);
        saveBudgets();
    }

    public void resetBudget(YearMonth month) throws IOException {
        budgets.remove(month);
        saveBudgets();
    }

    public void saveBudget(double amount) throws IOException {
        setBudget(YearMonth.now(), amount);
    }

    private void saveBudgets() throws IOException {
        Files.createDirectories(budgetFile.getParent());
        try (BufferedWriter writer = Files.newBufferedWriter(budgetFile, StandardCharsets.UTF_8)) {
            writer.write("month,budget");
            writer.newLine();
            for (Map.Entry<YearMonth, Double> entry : budgets.entrySet()) {
                writer.write(entry.getKey() + "," + entry.getValue());
                writer.newLine();
            }
        }
    }

    public String getLoadWarning() {
        return loadWarning;
    }
}
