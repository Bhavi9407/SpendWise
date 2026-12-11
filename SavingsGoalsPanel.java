import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

public class SavingsGoalsPanel extends JPanel {
    private final GoalsManager goalsManager;
    private List<SavingsGoal> goals;
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Goal", "Target", "Saved", "Remaining", "Progress"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final JLabel totalTarget = new JLabel();
    private final JLabel totalSaved = new JLabel();

    public SavingsGoalsPanel(GoalsManager goalsManager, List<SavingsGoal> goals) {
        this.goalsManager = goalsManager;
        this.goals = new ArrayList<>(goals);
        setLayout(new BorderLayout(0, 14));
        setOpaque(false);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
        toolbar.setOpaque(false);
        JButton addButton = createButton("＋ New goal", new Color(39, 111, 210));
        JButton updateButton = createButton("Update saved amount", new Color(34, 145, 105));
        JButton editButton = createButton("Edit goal", new Color(54,112,190));
        JButton deleteButton = createButton("Delete goal", new Color(215, 83, 83));
        toolbar.add(addButton);
        toolbar.add(updateButton);
        toolbar.add(editButton);
        toolbar.add(deleteButton);
        JPanel summary = new JPanel(new java.awt.GridLayout(1,2,12,0));
        summary.setOpaque(false);
        summary.add(goalCard("TOTAL TARGET",totalTarget,new Color(45,111,211)));
        summary.add(goalCard("TOTAL SAVED",totalSaved,new Color(25,135,84)));
        JPanel north=new JPanel(new java.awt.BorderLayout(0,12));
        north.setOpaque(false);
        north.add(summary,java.awt.BorderLayout.NORTH);
        north.add(toolbar,java.awt.BorderLayout.SOUTH);

        table.setRowHeight(40);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.getColumnModel().getColumn(5).setCellRenderer(new ProgressRenderer());
        table.getColumnModel().getColumn(0).setMinWidth(0);
        table.getColumnModel().getColumn(0).setMaxWidth(0);
        table.getColumnModel().getColumn(0).setPreferredWidth(0);

        JPanel container = new JPanel(new BorderLayout());
        container.setBackground(Color.WHITE);
        container.setBorder(BorderFactory.createLineBorder(new Color(229, 234, 240)));
        container.add(new JScrollPane(table), BorderLayout.CENTER);
        add(north, BorderLayout.NORTH);
        add(container, BorderLayout.CENTER);

        addButton.addActionListener(event -> createGoal());
        updateButton.addActionListener(event -> updateSavedAmount());
        editButton.addActionListener(event -> editGoal());
        deleteButton.addActionListener(event -> deleteGoal());
        refresh();
    }

    private JButton createButton(String text, Color color) {
        JButton button = new JButton(text);
        button.setForeground(Color.WHITE);
        button.setBackground(color);
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(9, 13, 9, 13));
        return button;
    }

    private JPanel goalCard(String title,JLabel value,Color accent) {
        JPanel card=new JPanel(new BorderLayout(0,6));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0,4,0,0,accent),
                BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(226,232,240)),
                        BorderFactory.createEmptyBorder(12,14,12,12))));
        JLabel label=new JLabel(title); label.setFont(new Font("Segoe UI",Font.BOLD,10));
        label.setForeground(new Color(100,116,139));
        value.setFont(new Font("Segoe UI",Font.BOLD,20)); value.setForeground(new Color(38,52,69));
        card.add(label,BorderLayout.NORTH);card.add(value,BorderLayout.CENTER);return card;
    }

    private void createGoal() {
        JTextField nameField = new JTextField(18);
        JTextField targetField = new JTextField(18);
        JTextField savedField = new JTextField("0", 18);
        JPanel form = new JPanel(new java.awt.GridLayout(0, 2, 10, 10));
        form.add(new JLabel("Goal name"));
        form.add(nameField);
        form.add(new JLabel("Target amount"));
        form.add(targetField);
        form.add(new JLabel("Already saved"));
        form.add(savedField);
        if (JOptionPane.showConfirmDialog(this, form, "Create savings goal",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            String name = nameField.getText().trim();
            if (name.isEmpty()) {
                throw new IllegalArgumentException("Goal name cannot be empty.");
            }
            double target = parseAmount(targetField.getText(), "Target amount", true);
            double saved = parseAmount(savedField.getText(), "Saved amount", false);
            long nextId = goals.stream().mapToLong(SavingsGoal::getId).max().orElse(0) + 1;
            List<SavingsGoal> updated = new ArrayList<>(goals);
            updated.add(new SavingsGoal(nextId, name, target, saved));
            persist(updated);
        } catch (IllegalArgumentException exception) {
            showValidationError(exception.getMessage());
        }
    }

    private void updateSavedAmount() {
        SavingsGoal selected = getSelectedGoal();
        if (selected == null) {
            return;
        }
        String input = JOptionPane.showInputDialog(this, "Enter the current saved amount:",
                Double.toString(selected.getSavedAmount()));
        if (input == null) {
            return;
        }
        try {
            double saved = parseAmount(input, "Saved amount", false);
            List<SavingsGoal> updated = new ArrayList<>();
            for (SavingsGoal goal : goals) {
                updated.add(goal.getId() == selected.getId()
                        ? new SavingsGoal(goal.getId(), goal.getName(), goal.getTargetAmount(), saved)
                        : goal);
            }
            persist(updated);
        } catch (IllegalArgumentException exception) {
            showValidationError(exception.getMessage());
        }
    }

    private void editGoal() {
        SavingsGoal selected=getSelectedGoal();
        if(selected==null)return;
        JTextField name=new JTextField(selected.getName(),18);
        JTextField target=new JTextField(Double.toString(selected.getTargetAmount()),18);
        JTextField saved=new JTextField(Double.toString(selected.getSavedAmount()),18);
        JPanel form=new JPanel(new java.awt.GridLayout(0,2,10,10));
        form.add(new JLabel("Goal name")); form.add(name);
        form.add(new JLabel("Target amount")); form.add(target);
        form.add(new JLabel("Already saved")); form.add(saved);
        if(JOptionPane.showConfirmDialog(this,form,"Edit savings goal",
                JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=JOptionPane.OK_OPTION)return;
        try {
            String goalName=name.getText().trim();
            if(goalName.isEmpty())throw new IllegalArgumentException("Goal name cannot be empty.");
            double targetAmount=parseAmount(target.getText(),"Target amount",true);
            double savedAmount=parseAmount(saved.getText(),"Saved amount",false);
            List<SavingsGoal> updated=new ArrayList<>();
            for(SavingsGoal goal:goals)updated.add(goal.getId()==selected.getId()
                    ?new SavingsGoal(goal.getId(),goalName,targetAmount,savedAmount):goal);
            persist(updated);
        } catch(IllegalArgumentException ex){showValidationError(ex.getMessage());}
    }

    private void deleteGoal() {
        SavingsGoal selected = getSelectedGoal();
        if (selected == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Delete the savings goal \"" + selected.getName() + "\"?",
                "Confirm deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        List<SavingsGoal> updated = new ArrayList<>(goals);
        updated.removeIf(goal -> goal.getId() == selected.getId());
        persist(updated);
    }

    private SavingsGoal getSelectedGoal() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a savings goal first.",
                    "No goal selected", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        long id = ((Number) tableModel.getValueAt(row, 0)).longValue();
        return goals.stream().filter(goal -> goal.getId() == id).findFirst().orElse(null);
    }

    private double parseAmount(String input, String label, boolean mustBePositive) {
        try {
            double amount = Double.parseDouble(input.trim());
            if (!Double.isFinite(amount) || amount < 0 || (mustBePositive && amount == 0)) {
                throw new IllegalArgumentException(label + (mustBePositive
                        ? " must be greater than zero." : " cannot be negative."));
            }
            return amount;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Enter a valid " + label.toLowerCase() + ".");
        }
    }

    private void persist(List<SavingsGoal> updated) {
        try {
            goalsManager.saveGoals(updated);
            goals = updated;
            refresh();
        } catch (java.io.IOException exception) {
            JOptionPane.showMessageDialog(this, "Could not save savings goals:\n"
                    + exception.getMessage(), "Storage error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showValidationError(String message) {
        JOptionPane.showMessageDialog(this, message, "Invalid savings goal",
                JOptionPane.WARNING_MESSAGE);
    }

    private void refresh() {
        NumberFormat currency = NumberFormat.getCurrencyInstance();
        tableModel.setRowCount(0);
        double target=0,saved=0;
        for (SavingsGoal goal : goals) {
            target+=goal.getTargetAmount();saved+=goal.getSavedAmount();
            int progress = goal.getTargetAmount() > 0
                    ? (int) Math.min(100, Math.round(goal.getSavedAmount()
                            / goal.getTargetAmount() * 100))
                    : 0;
            tableModel.addRow(new Object[]{goal.getId(), goal.getName(),
                    currency.format(goal.getTargetAmount()), currency.format(goal.getSavedAmount()),
                    currency.format(goal.getRemainingAmount()), progress});
        }
        totalTarget.setText(currency.format(target));
        totalSaved.setText(currency.format(saved));
    }

    private static class ProgressRenderer extends JProgressBar implements TableCellRenderer {
        private ProgressRenderer() {
            super(0, 100);
            setStringPainted(true);
            setFont(new Font("Segoe UI", Font.PLAIN, 11));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            int progress = value instanceof Number number ? number.intValue() : 0;
            setValue(progress);
            setString(progress + "%");
            setForeground(progress >= 100 ? new Color(34, 154, 111) : new Color(54, 112, 190));
            setBackground(isSelected ? table.getSelectionBackground() : Color.WHITE);
            return this;
        }
    }
}
