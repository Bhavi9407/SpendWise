import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Loads and saves savings goals in data/savings-goals.csv.
 */
public class GoalsManager {
    private final Path goalsFile = Paths.get("data", "savings-goals.csv");
    private final List<String> loadWarnings = new ArrayList<>();

    public List<SavingsGoal> loadGoals() throws IOException {
        List<SavingsGoal> goals = new ArrayList<>();
        Set<Long> goalIds = new HashSet<>();
        loadWarnings.clear();
        Files.createDirectories(goalsFile.getParent());
        if (!Files.exists(goalsFile)) {
            saveGoals(goals);
            return goals;
        }

        try (BufferedReader reader = Files.newBufferedReader(goalsFile, StandardCharsets.UTF_8)) {
            reader.readLine();
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }
                try {
                    List<String> fields = CsvSupport.parseLine(line);
                    if (fields.size() != 4) {
                        throw new IllegalArgumentException("Expected 4 columns");
                    }
                    long id = Long.parseLong(fields.get(0));
                    String name = fields.get(1);
                    double target = Double.parseDouble(fields.get(2));
                    double saved = Double.parseDouble(fields.get(3));
                    if (id <= 0 || !goalIds.add(id) || name.isBlank() || !Double.isFinite(target)
                            || target <= 0 || !Double.isFinite(saved) || saved < 0) {
                        throw new IllegalArgumentException("Invalid goal values");
                    }
                    goals.add(new SavingsGoal(id, name, target, saved));
                } catch (RuntimeException exception) {
                    loadWarnings.add("Skipped invalid savings goal on line " + lineNumber + ".");
                }
            }
        }
        return goals;
    }

    public void saveGoals(List<SavingsGoal> goals) throws IOException {
        Files.createDirectories(goalsFile.getParent());
        try (BufferedWriter writer = Files.newBufferedWriter(goalsFile, StandardCharsets.UTF_8)) {
            writer.write("id,name,target_amount,saved_amount");
            writer.newLine();
            for (SavingsGoal goal : goals) {
                writer.write(goal.getId() + "," + CsvSupport.escape(goal.getName()) + ","
                        + goal.getTargetAmount() + "," + goal.getSavedAmount());
                writer.newLine();
            }
        }
    }

    public List<String> getLoadWarnings() {
        return new ArrayList<>(loadWarnings);
    }
}
