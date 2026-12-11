import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.util.Map;

/**
 * Main application window and coordinator for the panels and stored data.
 */
public class ExpenseTracker extends JFrame {
    private static final Color SIDEBAR = new Color(248, 250, 252);
    private static final Color BACKGROUND = new Color(244, 247, 251);
    private static final Color PRIMARY = new Color(45, 111, 211);
    private final FileManager fileManager = new FileManager();
    private final BillsManager billsManager = new BillsManager();
    private final BudgetManager budgetManager = new BudgetManager();
    private final GoalsManager goalsManager = new GoalsManager();
    private final List<Transaction> transactions = new ArrayList<>();
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentCards = new JPanel(cardLayout);
    private final DashboardPanel dashboardPanel;
    private final TransactionPanel transactionPanel;
    private final ReportPanel reportPanel;
    private final BudgetPanel budgetPanel;
    private final SavingsGoalsPanel savingsGoalsPanel;
    private final BillRemindersPanel billRemindersPanel;
    private List<Bill> bills = new ArrayList<>();
    private long nextId = 1;
    private double monthlyBudget;
    private final JLabel pageTitle = new JLabel();
    private final JLabel pageSubtitle = new JLabel();
    private final Map<String, JButton> navigationButtons = new java.util.LinkedHashMap<>();
    private JPanel sidebar;
    private JPanel main;

    public ExpenseTracker() throws IOException {
        super("SpendWise – Personal Expense Tracker");
        transactions.addAll(fileManager.loadTransactions());
        budgetManager.loadBudgets();
        monthlyBudget = budgetManager.getBudget(java.time.YearMonth.now());
        List<SavingsGoal> loadedGoals = goalsManager.loadGoals();
        bills.addAll(billsManager.loadBills());
        nextId = transactions.stream().mapToLong(Transaction::getId).max().orElse(0) + 1;
        reportPanel = new ReportPanel(this);
        transactionPanel = new TransactionPanel(this);
        dashboardPanel = new DashboardPanel(this);
        billRemindersPanel = new BillRemindersPanel(this);
        budgetPanel = new BudgetPanel(budgetManager, monthlyBudget);
        savingsGoalsPanel = new SavingsGoalsPanel(goalsManager, loadedGoals);
        buildInterface();
        refreshPanels();
    }

    private void buildInterface() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(980, 650));
        setSize(1280, 820);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        sidebar = new JPanel();
        sidebar.setBackground(SIDEBAR);
        sidebar.setPreferredSize(new Dimension(230, 0));
        sidebar.setLayout(new BorderLayout());
        JPanel sidebarContents = new JPanel();
        sidebarContents.setOpaque(false);
        sidebarContents.setBorder(BorderFactory.createEmptyBorder(26, 16, 16, 16));
        sidebarContents.setLayout(new javax.swing.BoxLayout(sidebarContents, javax.swing.BoxLayout.Y_AXIS));
        JLabel brand = new JLabel("<html><span style='color:#2D6FD3'>Spend</span><span style='color:#263445'>Wise</span></html>");
        brand.setFont(new Font("Segoe UI", Font.BOLD, 25));
        brand.setBorder(BorderFactory.createEmptyBorder(4, 8, 34, 0));
        sidebarContents.add(brand);
        sidebarContents.add(createNavigationButton("Dashboard", "dashboard", "Your money, at a glance"));
        sidebarContents.add(createNavigationButton("Transactions", "transactions", "Record and manage transactions"));
        sidebarContents.add(createNavigationButton("Reports", "reports", "Understand your financial trends"));
        sidebarContents.add(createNavigationButton("Budgets", "budget", "Plan and control monthly spending"));
        sidebarContents.add(createNavigationButton("Savings Goals", "goals", "Track progress toward your targets"));
        sidebarContents.add(createNavigationButton("Bill Reminders", "bills", "Manage upcoming bill payments"));
        sidebar.add(sidebarContents, BorderLayout.NORTH);
        contentCards.setOpaque(false);
        contentCards.add(dashboardPanel, "dashboard");
        contentCards.add(transactionPanel, "transactions");
        contentCards.add(reportPanel, "reports");
        contentCards.add(budgetPanel, "budget");
        contentCards.add(savingsGoalsPanel, "goals");
        contentCards.add(billRemindersPanel, "bills");

        main = new JPanel(new BorderLayout(0, 20));
        main.setBorder(BorderFactory.createEmptyBorder(28, 30, 28, 30));
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        pageTitle.setFont(new Font("Segoe UI", Font.BOLD, 25));
        pageSubtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        JPanel headingText = new JPanel(new java.awt.GridLayout(2, 1, 0, 4));
        headingText.setOpaque(false);
        headingText.add(pageTitle);
        headingText.add(pageSubtitle);
        heading.add(headingText, BorderLayout.WEST);
        main.add(heading, BorderLayout.NORTH);
        main.add(contentCards, BorderLayout.CENTER);

        add(sidebar, BorderLayout.WEST);
        add(main, BorderLayout.CENTER);
        configureLightAppearance();
        showPage("dashboard", "Your money, at a glance");
    }

    private JButton createNavigationButton(String text, String card, String subtitle) {
        JButton button = new JButton(text);
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setMargin(new Insets(0, 12, 0, 0));
        button.setFont(new Font("Segoe UI", Font.BOLD, 14));
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.addActionListener(event -> showPage(card, subtitle));
        navigationButtons.put(card, button);
        return button;
    }

    private void showPage(String card, String subtitle) {
        cardLayout.show(contentCards, card);
        pageTitle.setText(card.equals("dashboard") ? "Dashboard"
                : card.equals("transactions") ? "Transactions"
                : card.equals("reports") ? "Reports"
                : card.equals("budget") ? "Budgets"
                : card.equals("bills") ? "Bill Reminders"
                : "Savings Goals");
        pageSubtitle.setText(subtitle);
        for (Map.Entry<String, JButton> entry : navigationButtons.entrySet()) {
            boolean active = entry.getKey().equals(card);
            entry.getValue().setBackground(active ? new Color(226, 238, 255) : SIDEBAR);
            entry.getValue().setForeground(active ? PRIMARY : new Color(71, 85, 105));
        }
    }

    private void configureLightAppearance() {
        getContentPane().setBackground(BACKGROUND);
        sidebar.setBackground(SIDEBAR);
        main.setBackground(BACKGROUND);
        contentCards.setBackground(BACKGROUND);
        pageTitle.setForeground(new Color(38, 52, 69));
        pageSubtitle.setForeground(new Color(100, 116, 139));
        for (JButton button : navigationButtons.values()) {
            button.setBackground(SIDEBAR);
            button.setForeground(new Color(71, 85, 105));
        }
    }

    public List<Transaction> getTransactions() {
        return new ArrayList<>(transactions);
    }

    public long addTransaction(LocalDate date, Transaction.Type type, String category,
                               String description, double amount) {
        validateTransaction(date, type, category, description, amount);
        Transaction transaction = new Transaction(nextId, date, type, category, description, amount);
        transactions.add(transaction);
        try {
            fileManager.saveTransactions(transactions);
            nextId++;
            refreshPanels();
            return transaction.getId();
        } catch (IOException exception) {
            transactions.remove(transaction);
            showStorageError(exception);
            return 0;
        }
    }

    public void updateTransaction(long id, LocalDate date, Transaction.Type type, String category,
                                 String description, double amount) {
        validateTransaction(date, type, category, description, amount);
        int index = -1;
        for (int i = 0; i < transactions.size(); i++) {
            if (transactions.get(i).getId() == id) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            return;
        }

        Transaction previous = transactions.set(index,
                new Transaction(id, date, type, category, description, amount));
        try {
            fileManager.saveTransactions(transactions);
            refreshPanels();
        } catch (IOException exception) {
            transactions.set(index, previous);
            showStorageError(exception);
        }
    }

    public void deleteTransaction(long id) {
        Transaction removed = transactions.stream()
                .filter(transaction -> transaction.getId() == id)
                .findFirst().orElse(null);
        if (removed == null) {
            return;
        }
        transactions.remove(removed);
        try {
            fileManager.saveTransactions(transactions);
            refreshPanels();
        } catch (IOException exception) {
            transactions.add(removed);
            showStorageError(exception);
        }
    }

    private void refreshPanels() {
        dashboardPanel.refresh(transactions);
        transactionPanel.refresh(transactions);
        reportPanel.refresh(transactions);
        budgetPanel.refresh(transactions);
        billRemindersPanel.refresh();
    }

    private void validateTransaction(LocalDate date, Transaction.Type type, String category,
                                     String description, double amount) {
        if (date == null || type == null || category == null || category.isBlank()
                || !Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Transaction details are incomplete or invalid.");
        }
    }

    public void showDataWarnings() {
        List<String> warnings = new ArrayList<>(fileManager.getLoadWarnings());
        warnings.addAll(goalsManager.getLoadWarnings());
        warnings.addAll(billsManager.getLoadWarnings());
        if (budgetManager.getLoadWarning() != null) {
            warnings.add(budgetManager.getLoadWarning());
        }
        if (!warnings.isEmpty()) {
            String message = String.join("\n", warnings);
            JOptionPane.showMessageDialog(this,
                    message + "\nThe remaining valid data is still available.",
                    "Some saved data could not be loaded", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void showStorageError(IOException exception) {
        JOptionPane.showMessageDialog(this,
                "SpendWise could not save your data:\n" + exception.getMessage(),
                "Storage error", JOptionPane.ERROR_MESSAGE);
    }

    public BudgetManager getBudgetManager() {
        return budgetManager;
    }

    public GoalsManager getGoalsManager() {
        return goalsManager;
    }

    public List<Bill> getBills() {
        return new ArrayList<>(bills);
    }

    public boolean saveBills(List<Bill> updated) {
        try {
            billsManager.saveBills(updated);
            bills = new ArrayList<>(updated);
            billRemindersPanel.refresh();
            dashboardPanel.refresh(transactions);
            return true;
        } catch (IOException exception) {
            showStorageError(exception);
            return false;
        }
    }

    public void updateBillStatus(long id, Bill.Status status, long transactionId) {
        List<Bill> updated = new ArrayList<>(bills);
        for (int i = 0; i < updated.size(); i++) {
            Bill bill = updated.get(i);
            if (bill.getId() == id) {
                updated.set(i, bill.withStatus(status, transactionId));
                saveBills(updated);
                return;
            }
        }
    }

    public void recordBillExpense(Bill bill) {
        if (bill.hasExpenseTransaction()) {
            JOptionPane.showMessageDialog(this, "This bill is already linked to an expense transaction.",
                    "Expense already recorded", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        transactionPanel.openBillExpense(bill);
    }

    public long addBillExpense(Bill bill, LocalDate date, String description) {
        Bill currentBill = bills.stream().filter(item -> item.getId() == bill.getId())
                .findFirst().orElse(null);
        if (currentBill == null || currentBill.hasExpenseTransaction()) {
            JOptionPane.showMessageDialog(this, "This bill is already linked to an expense transaction.",
                    "Expense already recorded", JOptionPane.INFORMATION_MESSAGE);
            return 0;
        }
        long transactionId = addTransaction(date, Transaction.Type.EXPENSE,
                bill.getCategory(), description, bill.getAmount());
        if (transactionId <= 0) return 0;
        List<Bill> updated = new ArrayList<>(bills);
        for (int i = 0; i < updated.size(); i++) {
            Bill current = updated.get(i);
            if (current.getId() == bill.getId()) {
                if (current.hasExpenseTransaction()) {
                    deleteTransaction(transactionId);
                    return 0;
                }
                updated.set(i, current.withStatus(Bill.Status.PAID, transactionId));
                if (saveBills(updated)) return transactionId;
                deleteTransaction(transactionId);
                return 0;
            }
        }
        deleteTransaction(transactionId);
        return 0;
    }
}
