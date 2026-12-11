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

public final class BillsManager {
    private final Path billsFile = Paths.get("data", "bills.csv");
    private final List<String> loadWarnings = new ArrayList<>();
    private boolean writesAllowed = true;

    public List<Bill> loadBills() throws IOException {
        loadWarnings.clear();
        writesAllowed = true;
        Files.createDirectories(billsFile.getParent());
        if (!Files.exists(billsFile)) {
            saveBills(List.of());
            return new ArrayList<>();
        }

        List<Bill> bills = new ArrayList<>();
        Set<Long> ids = new HashSet<>();
        List<List<String>> records;
        try {
            records = CsvSupport.parseRecords(Files.readString(billsFile, StandardCharsets.UTF_8));
        } catch (RuntimeException exception) {
            writesAllowed = false;
            loadWarnings.add("The bills file contains malformed CSV; it was not overwritten.");
            return bills;
        }
        for (int i = 1; i < records.size(); i++) {
            List<String> fields = records.get(i);
            if (fields.size() == 1 && fields.get(0).isBlank()) continue;
            try {
                if (fields.size() != 8) throw new IllegalArgumentException("Expected 8 columns");
                long id = Long.parseLong(fields.get(0));
                String name = fields.get(1);
                double amount = Double.parseDouble(fields.get(2));
                String category = fields.get(3);
                LocalDate dueDate = LocalDate.parse(fields.get(4));
                String description = fields.get(5);
                Bill.Status status = Bill.Status.valueOf(fields.get(6));
                long transactionId = fields.get(7).isBlank() ? 0 : Long.parseLong(fields.get(7));
                if (id <= 0 || !ids.add(id) || name.isBlank() || category.isBlank()
                        || !Double.isFinite(amount) || amount <= 0 || transactionId < 0) {
                    throw new IllegalArgumentException("Invalid bill values");
                }
                bills.add(new Bill(id, name, amount, category, dueDate, description,
                        status, transactionId));
            } catch (RuntimeException exception) {
                writesAllowed = false;
                loadWarnings.add("Skipped invalid bill on CSV record " + (i + 1) + ".");
            }
        }
        return bills;
    }

    public void saveBills(List<Bill> bills) throws IOException {
        if (!writesAllowed) {
            throw new IOException("The bills file contains invalid records and was left unchanged.");
        }
        Files.createDirectories(billsFile.getParent());
        StringBuilder csv = new StringBuilder("id,name,amount,category,due_date,description,status,transaction_id\n");
        for (Bill bill : bills) {
            csv.append(bill.getId()).append(',')
                    .append(CsvSupport.escape(bill.getName())).append(',')
                    .append(bill.getAmount()).append(',')
                    .append(CsvSupport.escape(bill.getCategory())).append(',')
                    .append(bill.getDueDate()).append(',')
                    .append(CsvSupport.escape(bill.getDescription())).append(',')
                    .append(bill.getStatus()).append(',')
                    .append(bill.getExpenseTransactionId() == 0 ? "" : bill.getExpenseTransactionId())
                    .append('\n');
        }
        Files.writeString(billsFile, csv.toString(), StandardCharsets.UTF_8);
    }

    public List<String> getLoadWarnings() {
        return new ArrayList<>(loadWarnings);
    }
}
