import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

public class TransactionPanel extends JPanel {
    private static final String[] CATEGORIES = {
            "Salary","Food","Travel","Shopping","Education","Bills","Entertainment","Health","Other"
    };
    private final ExpenseTracker app;
    private final JComboBox<String> typeFilter = new JComboBox<>(new String[]{"All types","Income","Expense"});
    private final JComboBox<String> categoryFilter = new JComboBox<>();
    private final JComboBox<String> monthFilter = new JComboBox<>();
    private final JTextField searchField = new JTextField(16);
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID","Date","Type","Category","Description","Amount","Actions"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(tableModel);

    public TransactionPanel(ExpenseTracker app) {
        this.app = app;
        setLayout(new BorderLayout(0, 12));
        setOpaque(false);
        categoryFilter.addItem("All categories");
        for (String category : CATEGORIES) categoryFilter.addItem(category);
        rebuildMonthFilter();

        JPanel toolbar = new JPanel(new BorderLayout(0, 8));
        toolbar.setOpaque(false);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.setOpaque(false);
        filters.add(new JLabel("Type")); filters.add(typeFilter);
        filters.add(new JLabel("Category")); filters.add(categoryFilter);
        filters.add(new JLabel("Month")); filters.add(monthFilter);
        filters.add(new JLabel("Search")); filters.add(searchField);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton income = styledButton("+ Add income", new Color(34,154,111));
        JButton expense = styledButton("+ Add expense", new Color(218,91,91));
        JButton edit = styledButton("Edit", new Color(54,112,190));
        JButton delete = styledButton("Delete", new Color(190,61,61));
        actions.add(income); actions.add(expense); actions.add(edit); actions.add(delete);
        toolbar.add(filters, BorderLayout.CENTER);
        toolbar.add(actions, BorderLayout.SOUTH);

        table.setRowHeight(38);
        table.setFillsViewportHeight(true);
        JPanel container = new JPanel(new BorderLayout());
        container.setBorder(BorderFactory.createLineBorder(new Color(229,234,240)));
        container.add(new JScrollPane(table), BorderLayout.CENTER);
        add(toolbar, BorderLayout.NORTH);
        add(container, BorderLayout.CENTER);

        typeFilter.addActionListener(e -> refresh(app.getTransactions()));
        categoryFilter.addActionListener(e -> refresh(app.getTransactions()));
        monthFilter.addActionListener(e -> refresh(app.getTransactions()));
        searchField.getDocument().addDocumentListener(new SimpleDocumentListener(() -> refresh(app.getTransactions())));
        income.addActionListener(e -> showDialog(null, Transaction.Type.INCOME));
        expense.addActionListener(e -> showDialog(null, Transaction.Type.EXPENSE));
        edit.addActionListener(e -> editSelected());
        delete.addActionListener(e -> deleteSelected());
    }

    private void rebuildMonthFilter() {
        monthFilter.removeAllItems();
        monthFilter.addItem("All months");
        for (Transaction transaction : app.getTransactions()) {
            String month = YearMonth.from(transaction.getDate()).toString();
            if (!containsMonth(month)) monthFilter.addItem(month);
        }
    }

    private boolean containsMonth(String month) {
        for (int i = 0; i < monthFilter.getItemCount(); i++)
            if (month.equals(monthFilter.getItemAt(i))) return true;
        return false;
    }

    private JButton styledButton(String text, Color color) {
        JButton button = new JButton(text);
        button.setForeground(Color.WHITE);
        button.setBackground(color);
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(9,13,9,13));
        return button;
    }

    public void openBillExpense(Bill bill) {
        showDialog(null, Transaction.Type.EXPENSE, bill);
    }

    private void showDialog(Transaction existing, Transaction.Type forcedType) {
        showDialog(existing, forcedType, null);
    }

    private void showDialog(Transaction existing, Transaction.Type forcedType, Bill bill) {
        JTextField amount = new JTextField(14);
        JComboBox<String> category = new JComboBox<>(CATEGORIES);
        JTextField description = new JTextField(14);
        JTextField date = new JTextField(LocalDate.now().toString(), 14);
        if (existing != null) {
            amount.setText(Double.toString(existing.getAmount()));
            category.setSelectedItem(existing.getCategory());
            description.setText(existing.getDescription());
            date.setText(existing.getDate().toString());
        } else if (bill != null) {
            amount.setText(Double.toString(bill.getAmount()));
            if (!java.util.Arrays.asList(CATEGORIES).contains(bill.getCategory())) {
                category.addItem(bill.getCategory());
            }
            category.setSelectedItem(bill.getCategory());
            description.setText(bill.getDescription().isBlank() ? bill.getName() : bill.getDescription());
            date.setText(bill.getDueDate().toString());
            amount.setEditable(false);
            category.setEnabled(false);
        }
        JPanel form = new JPanel(new GridLayout(0,2,10,10));
        form.add(new JLabel("Amount")); form.add(amount);
        form.add(new JLabel("Category")); form.add(category);
        form.add(new JLabel("Description (optional)")); form.add(description);
        form.add(new JLabel("Date (YYYY-MM-DD)")); form.add(date);
        String title = bill != null ? "Record bill as expense: " + bill.getName()
                : existing == null
                ? (forcedType == Transaction.Type.INCOME ? "Add income" : "Add expense")
                : "Edit transaction";
        if (JOptionPane.showConfirmDialog(this, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        try {
            double value = Double.parseDouble(amount.getText().trim());
            if (!Double.isFinite(value) || value <= 0)
                throw new IllegalArgumentException("Amount must be a positive number.");
            LocalDate selectedDate;
            try { selectedDate = LocalDate.parse(date.getText().trim()); }
            catch (DateTimeParseException ex) { throw new IllegalArgumentException("Enter a valid date in YYYY-MM-DD format."); }
            Transaction.Type type = existing == null ? forcedType : existing.getType();
            String categoryText = (String) category.getSelectedItem();
            String descriptionText = description.getText().trim();
            if (bill != null) {
                app.addBillExpense(bill, selectedDate, descriptionText);
            } else if (existing == null) app.addTransaction(selectedDate, type, categoryText, descriptionText, value);
            else app.updateTransaction(existing.getId(), selectedDate, type, categoryText, descriptionText, value);
            rebuildMonthFilter();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter a valid amount, such as 25.50.",
                    "Invalid transaction", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Invalid transaction", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void editSelected() {
        Transaction selected = getSelected();
        if (selected != null) showDialog(selected, selected.getType());
    }

    private void deleteSelected() {
        Transaction selected = getSelected();
        if (selected == null) return;
        if (JOptionPane.showConfirmDialog(this, "Delete this transaction?",
                "Confirm deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION)
            app.deleteTransaction(selected.getId());
    }

    private Transaction getSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a transaction first.",
                    "No transaction selected", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        long id = ((Number)tableModel.getValueAt(row,0)).longValue();
        return app.getTransactions().stream().filter(t -> t.getId() == id).findFirst().orElse(null);
    }

    public void refresh(List<Transaction> transactions) {
        tableModel.setRowCount(0);
        String type = (String) typeFilter.getSelectedItem();
        String category = (String) categoryFilter.getSelectedItem();
        String month = (String) monthFilter.getSelectedItem();
        String search = searchField.getText().trim().toLowerCase(Locale.ROOT);
        NumberFormat currency = NumberFormat.getCurrencyInstance();
        transactions.stream().sorted((a,b) -> b.getDate().compareTo(a.getDate()))
                .filter(t -> "All types".equals(type) || t.getType().name().equalsIgnoreCase(type))
                .filter(t -> "All categories".equals(category) || t.getCategory().equals(category))
                .filter(t -> "All months".equals(month) || YearMonth.from(t.getDate()).toString().equals(month))
                .filter(t -> t.getDescription().toLowerCase(Locale.ROOT).contains(search))
                .forEach(t -> tableModel.addRow(new Object[]{
                        t.getId(),t.getDate(),t.getType(),t.getCategory(),t.getDescription(),currency.format(t.getAmount()),"Edit / Delete"}));
    }

    private static class SimpleDocumentListener implements javax.swing.event.DocumentListener {
        private final Runnable action;
        SimpleDocumentListener(Runnable action) { this.action = action; }
        public void insertUpdate(javax.swing.event.DocumentEvent e) { action.run(); }
        public void removeUpdate(javax.swing.event.DocumentEvent e) { action.run(); }
        public void changedUpdate(javax.swing.event.DocumentEvent e) { action.run(); }
    }
}
