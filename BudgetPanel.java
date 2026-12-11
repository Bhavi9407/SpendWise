import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.text.NumberFormat;
import java.time.YearMonth;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JTextField;

public class BudgetPanel extends JPanel {
    private final BudgetManager manager;
    private final ExpenseTracker app;
    private final JComboBox<String> monthSelector = new JComboBox<>();
    private final JTextField budgetField = new JTextField(12);
    private final JLabel spentValue = new JLabel();
    private final JLabel remainingValue = new JLabel();
    private final JLabel statusLabel = new JLabel();
    private final JProgressBar progressBar = new JProgressBar(0,100);
    private List<Transaction> transactions = List.of();

    public BudgetPanel(BudgetManager manager, double ignored) {
        this(manager, null);
    }

    public BudgetPanel(BudgetManager manager, ExpenseTracker app) {
        this.manager = manager;
        this.app = app;
        setLayout(new BorderLayout());
        setOpaque(false);
        JPanel card = new JPanel(new BorderLayout(0,18));
        card.setBorder(BorderFactory.createEmptyBorder(24,24,24,24));
        JLabel heading = new JLabel("Monthly expense budget");
        heading.setFont(new Font("Segoe UI",Font.BOLD,20));
        JPanel values = new JPanel(new GridLayout(1,2,20,0));
        values.setOpaque(false);
        values.add(createValueBlock("SPENT",spentValue));
        values.add(createValueBlock("REMAINING",remainingValue));
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT,10,0));
        controls.setOpaque(false);
        rebuildMonths();
        controls.add(new JLabel("Month")); controls.add(monthSelector);
        controls.add(new JLabel("Budget")); controls.add(budgetField);
        JButton save = new JButton("Save budget");
        JButton reset = new JButton("Reset monthly budget");
        style(save,new Color(34,154,111)); style(reset,new Color(218,91,91));
        controls.add(save); controls.add(reset);
        progressBar.setStringPainted(true);
        progressBar.setPreferredSize(new java.awt.Dimension(400,26));
        JPanel progress = new JPanel(new BorderLayout(0,8));
        progress.setOpaque(false);
        progress.add(progressBar,BorderLayout.NORTH);
        progress.add(statusLabel,BorderLayout.CENTER);
        card.add(heading,BorderLayout.NORTH);
        JPanel details = new JPanel(new BorderLayout(0,18));
        details.setOpaque(false);
        details.add(values,BorderLayout.NORTH);
        details.add(controls,BorderLayout.CENTER);
        details.add(progress,BorderLayout.SOUTH);
        card.add(details,BorderLayout.CENTER);
        add(card,BorderLayout.NORTH);
        monthSelector.addActionListener(e -> updateDisplay());
        save.addActionListener(e -> saveBudget());
        reset.addActionListener(e -> resetBudget());
    }

    private void rebuildMonths() {
        monthSelector.removeAllItems();
        YearMonth now = YearMonth.now();
        for (int i=11;i>=0;i--) monthSelector.addItem(now.minusMonths(i).toString());
    }

    private JPanel createValueBlock(String title,JLabel value) {
        JPanel block = new JPanel(new BorderLayout(0,6));
        block.setOpaque(false);
        JLabel label = new JLabel(title);
        label.setFont(new Font("Segoe UI",Font.BOLD,10));
        value.setFont(new Font("Segoe UI",Font.BOLD,23));
        block.add(label,BorderLayout.NORTH); block.add(value,BorderLayout.CENTER);
        return block;
    }

    private void saveBudget() {
        try {
            double amount = Double.parseDouble(budgetField.getText().trim());
            if (!Double.isFinite(amount) || amount < 0) throw new IllegalArgumentException("Enter a non-negative budget.");
            manager.setBudget(selectedMonth(),amount);
            updateDisplay();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,"Enter a valid budget amount.","Invalid budget",JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this,ex.getMessage(),"Invalid budget",JOptionPane.WARNING_MESSAGE);
        } catch (java.io.IOException ex) {
            JOptionPane.showMessageDialog(this,"Could not save budget:\n"+ex.getMessage(),"Storage error",JOptionPane.ERROR_MESSAGE);
        }
    }

    private void resetBudget() {
        if (JOptionPane.showConfirmDialog(this,
                "Reset the budget for "+selectedMonth()+" only?\nTransactions and other monthly budgets will not be changed.",
                "Confirm monthly budget reset",JOptionPane.YES_NO_OPTION,JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
        try {
            manager.resetBudget(selectedMonth());
            updateDisplay();
        } catch (java.io.IOException ex) {
            JOptionPane.showMessageDialog(this,"Could not reset budget:\n"+ex.getMessage(),"Storage error",JOptionPane.ERROR_MESSAGE);
        }
    }

    private YearMonth selectedMonth() {
        String value=(String)monthSelector.getSelectedItem();
        return value==null ? YearMonth.now() : YearMonth.parse(value);
    }

    public void refresh(List<Transaction> transactions) {
        this.transactions=transactions;
        updateDisplay();
    }

    private void updateDisplay() {
        double budget=manager.getBudget(selectedMonth());
        double spent=transactions.stream()
                .filter(t->t.getType()==Transaction.Type.EXPENSE)
                .filter(t->YearMonth.from(t.getDate()).equals(selectedMonth()))
                .mapToDouble(Transaction::getAmount).sum();
        NumberFormat currency=NumberFormat.getCurrencyInstance();
        spentValue.setText(currency.format(spent));
        remainingValue.setText(currency.format(Math.max(0,budget-spent)));
        budgetField.setText(budget>0?Double.toString(budget):"");
        int percent=budget>0?(int)Math.min(100,Math.round(spent/budget*100)):0;
        progressBar.setValue(percent);
        progressBar.setString(budget>0?percent+"% used":"No budget set");
        if (budget<=0) {
            progressBar.setForeground(new Color(54,112,190));
            statusLabel.setText("Set a budget for this month.");
        } else if (spent>budget) {
            progressBar.setForeground(new Color(218,91,91));
            statusLabel.setText("Budget exceeded by "+currency.format(spent-budget)+".");
        } else if (spent>=budget*0.8) {
            progressBar.setForeground(new Color(224,153,45));
            statusLabel.setText("Warning: at least 80% of the budget has been used.");
        } else {
            progressBar.setForeground(new Color(34,154,111));
            statusLabel.setText("You are within your monthly budget.");
        }
    }

    private void style(JButton button,Color color) {
        button.setForeground(Color.WHITE); button.setBackground(color);
        button.setFont(new Font("Segoe UI",Font.BOLD,12));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(8,13,8,13));
    }

}
