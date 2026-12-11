import java.time.LocalDate;

public final class Bill {
    public enum Status {
        PENDING,
        PAID
    }

    private final long id;
    private final String name;
    private final double amount;
    private final String category;
    private final LocalDate dueDate;
    private final String description;
    private final Status status;
    private final long expenseTransactionId;

    public Bill(long id, String name, double amount, String category, LocalDate dueDate,
                String description, Status status, long expenseTransactionId) {
        this.id = id;
        this.name = name == null ? "" : name;
        this.amount = amount;
        this.category = category == null ? "" : category;
        this.dueDate = dueDate;
        this.description = description == null ? "" : description;
        this.status = status;
        this.expenseTransactionId = expenseTransactionId;
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public double getAmount() { return amount; }
    public String getCategory() { return category; }
    public LocalDate getDueDate() { return dueDate; }
    public String getDescription() { return description; }
    public Status getStatus() { return status; }
    public long getExpenseTransactionId() { return expenseTransactionId; }
    public boolean hasExpenseTransaction() { return expenseTransactionId > 0; }

    public String getDisplayStatus(LocalDate today) {
        if (status == Status.PAID) return "Paid";
        if (dueDate.isBefore(today)) return "Overdue";
        if (!dueDate.isAfter(today.plusDays(7))) return "Due soon";
        return "Upcoming";
    }

    public Bill withStatus(Status nextStatus, long transactionId) {
        return new Bill(id, name, amount, category, dueDate, description, nextStatus,
                transactionId > 0 ? transactionId : expenseTransactionId);
    }

    public Bill withDetails(String nextName, double nextAmount, String nextCategory,
                            LocalDate nextDueDate, String nextDescription) {
        return new Bill(id, nextName, nextAmount, nextCategory, nextDueDate, nextDescription,
                status, expenseTransactionId);
    }
}
