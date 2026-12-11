import java.time.LocalDate;

/**
 * One income or expense entry.
 */
public class Transaction {
    public enum Type {
        INCOME, EXPENSE
    }

    private final long id;
    private final LocalDate date;
    private final Type type;
    private final String category;
    private final String description;
    private final double amount;

    public Transaction(long id, LocalDate date, Type type, String category,
                       String description, double amount) {
        this.id = id;
        this.date = date;
        this.type = type;
        this.category = category;
        this.description = description == null ? "" : description;
        this.amount = amount;
    }

    public long getId() {
        return id;
    }

    public LocalDate getDate() {
        return date;
    }

    public Type getType() {
        return type;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public double getAmount() {
        return amount;
    }
}
