import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class BillRemindersPanel extends JPanel {
    private static final Color BLUE = new Color(45,111,211);
    private static final Color RED = new Color(205,73,73);
    private static final Color ORANGE = new Color(224,139,35);
    private static final Color GREEN = new Color(25,135,84);
    private static final String[] CATEGORIES = {
            "Utilities","Rent","Insurance","Subscription","Phone","Internet","Other"
    };

    private final ExpenseTracker app;
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID","Bill","Amount","Category","Due date","Status","Description"},0) {
        @Override public boolean isCellEditable(int row,int column){return false;}
    };
    private final JTable table = new JTable(model);
    private final JComboBox<String> filter = new JComboBox<>(
            new String[]{"All bills","Upcoming","Due soon","Overdue","Paid"});
    private final JLabel pendingCount = new JLabel("0");
    private final JLabel pendingAmount = new JLabel("$0.00");
    private final JLabel upcomingCount = new JLabel("0");
    private final JLabel overdueCount = new JLabel("0");

    public BillRemindersPanel(ExpenseTracker app) {
        this.app=app;
        setLayout(new BorderLayout(0,14));
        setOpaque(false);
        JPanel cards=new JPanel(new GridLayout(1,4,12,0));cards.setOpaque(false);
        cards.add(card("PENDING BILLS",pendingCount,BLUE));
        cards.add(card("PENDING AMOUNT",pendingAmount,ORANGE));
        cards.add(card("UPCOMING BILLS",upcomingCount,GREEN));
        cards.add(card("OVERDUE BILLS",overdueCount,RED));

        JPanel toolbar=new JPanel(new BorderLayout(0,10));toolbar.setOpaque(false);
        JPanel left=new JPanel(new FlowLayout(FlowLayout.LEFT,8,0));left.setOpaque(false);
        left.add(new JLabel("Status"));left.add(filter);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0));actions.setOpaque(false);
        JButton add=button("+ Add bill",BLUE);
        JButton edit=button("Edit",new Color(79,106,145));
        JButton delete=button("Delete",RED);
        JButton paid=button("Mark as Paid",GREEN);
        JButton pending=button("Mark as Pending",ORANGE);
        actions.add(add);actions.add(edit);actions.add(delete);actions.add(paid);actions.add(pending);
        toolbar.add(left,BorderLayout.WEST);toolbar.add(actions,BorderLayout.EAST);

        table.setRowHeight(38);table.setFillsViewportHeight(true);
        table.getTableHeader().setFont(new Font("Segoe UI",Font.BOLD,12));
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(5).setCellRenderer(new StatusRenderer());
        JPanel tableCard=new JPanel(new BorderLayout());
        tableCard.setBackground(Color.WHITE);
        tableCard.setBorder(BorderFactory.createLineBorder(new Color(226,232,240)));
        tableCard.add(new JScrollPane(table),BorderLayout.CENTER);

        JPanel top=new JPanel(new BorderLayout(0,12));top.setOpaque(false);
        top.add(cards,BorderLayout.NORTH);top.add(toolbar,BorderLayout.SOUTH);
        add(top,BorderLayout.NORTH);add(tableCard,BorderLayout.CENTER);
        filter.addActionListener(e->refresh());
        add.addActionListener(e->editBill(null));
        edit.addActionListener(e->editSelected());
        delete.addActionListener(e->deleteSelected());
        paid.addActionListener(e->markPaid());
        pending.addActionListener(e->markPending());
        refresh();
    }

    private JPanel card(String title,JLabel value,Color accent) {
        JPanel card=new JPanel(new BorderLayout(0,7));card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,4,0,0,accent),
                BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(226,232,240)),
                        BorderFactory.createEmptyBorder(12,14,12,12))));
        JLabel label=new JLabel(title);label.setFont(new Font("Segoe UI",Font.BOLD,10));
        label.setForeground(new Color(100,116,139));value.setFont(new Font("Segoe UI",Font.BOLD,20));
        value.setForeground(new Color(38,52,69));card.add(label,BorderLayout.NORTH);card.add(value,BorderLayout.CENTER);
        return card;
    }

    private JButton button(String text,Color color) {
        JButton button=new JButton(text);button.setBackground(color);button.setForeground(Color.WHITE);
        button.setFont(new Font("Segoe UI",Font.BOLD,12));button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(8,12,8,12));return button;
    }

    private void editBill(Bill bill) {
        JTextField name=new JTextField(bill==null?"":bill.getName(),18);
        JTextField amount=new JTextField(bill==null?"":Double.toString(bill.getAmount()),18);
        JComboBox<String> category=new JComboBox<>(CATEGORIES);
        JTextField dueDate=new JTextField(bill==null?LocalDate.now().toString():bill.getDueDate().toString(),18);
        JTextField description=new JTextField(bill==null?"":bill.getDescription(),18);
        if(bill!=null)category.setSelectedItem(bill.getCategory());
        JPanel form=new JPanel(new GridLayout(0,2,9,9));
        form.add(new JLabel("Bill name"));form.add(name);
        form.add(new JLabel("Amount"));form.add(amount);
        form.add(new JLabel("Category"));form.add(category);
        form.add(new JLabel("Due date (YYYY-MM-DD)"));form.add(dueDate);
        form.add(new JLabel("Description (optional)"));form.add(description);
        if(JOptionPane.showConfirmDialog(this,form,bill==null?"Add bill":"Edit bill",
                JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=JOptionPane.OK_OPTION)return;
        try {
            String billName=name.getText().trim(),billCategory=(String)category.getSelectedItem();
            if(billName.isEmpty())throw new IllegalArgumentException("Bill name is required.");
            if(billCategory==null||billCategory.isBlank())throw new IllegalArgumentException("Category is required.");
            double billAmount=Double.parseDouble(amount.getText().trim());
            if(!Double.isFinite(billAmount)||billAmount<=0)throw new IllegalArgumentException("Amount must be greater than zero.");
            LocalDate due=LocalDate.parse(dueDate.getText().trim());
            List<Bill> updated=new ArrayList<>(app.getBills());
            if(bill==null) {
                long id=updated.stream().mapToLong(Bill::getId).max().orElse(0)+1;
                updated.add(new Bill(id,billName,billAmount,billCategory,due,description.getText().trim(),
                        Bill.Status.PENDING,0));
            } else {
                for(int i=0;i<updated.size();i++)if(updated.get(i).getId()==bill.getId())
                    updated.set(i,bill.withDetails(billName,billAmount,billCategory,due,description.getText().trim()));
            }
            app.saveBills(updated);
        } catch(NumberFormatException ex) {
            showError("Enter a valid bill amount.");
        } catch(java.time.format.DateTimeParseException ex) {
            showError("Enter a valid due date in YYYY-MM-DD format.");
        } catch(IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void editSelected(){Bill bill=selected();if(bill!=null)editBill(bill);}

    private void deleteSelected() {
        Bill bill=selected();if(bill==null)return;
        String message="Delete bill \""+bill.getName()+"\"? Its transaction history, if any, will remain unchanged.";
        if(JOptionPane.showConfirmDialog(this,message,"Delete bill",
                JOptionPane.YES_NO_OPTION,JOptionPane.WARNING_MESSAGE)!=JOptionPane.YES_OPTION)return;
        List<Bill> updated=new ArrayList<>(app.getBills());updated.removeIf(b->b.getId()==bill.getId());
        app.saveBills(updated);
    }

    private void markPaid() {
        Bill bill=selected();if(bill==null)return;
        if(bill.getStatus()==Bill.Status.PAID)return;
        if(bill.hasExpenseTransaction()) {
            if(confirm("This bill was already recorded as an expense. Mark it as paid without creating another transaction?"))
                app.updateBillStatus(bill.getId(),Bill.Status.PAID,0);
            return;
        }
        Object[] options={"Record expense","Paid only","Cancel"};
        int answer=JOptionPane.showOptionDialog(this,
                "Mark \""+bill.getName()+"\" as paid? You can also record it as an expense.",
                "Mark bill paid",JOptionPane.DEFAULT_OPTION,JOptionPane.QUESTION_MESSAGE,
                null,options,options[0]);
        if(answer==0)app.recordBillExpense(bill);
        else if(answer==1)app.updateBillStatus(bill.getId(),Bill.Status.PAID,0);
    }

    private void markPending() {
        Bill bill=selected();if(bill==null)return;
        if(bill.getStatus()==Bill.Status.PENDING)return;
        app.updateBillStatus(bill.getId(),Bill.Status.PENDING,0);
    }

    private boolean confirm(String message) {
        return JOptionPane.showConfirmDialog(this,message,"Bill already recorded",
                JOptionPane.YES_NO_OPTION,JOptionPane.QUESTION_MESSAGE)==JOptionPane.YES_OPTION;
    }

    private Bill selected() {
        int row=table.getSelectedRow();
        if(row<0){JOptionPane.showMessageDialog(this,"Select a bill first.","No bill selected",
                JOptionPane.INFORMATION_MESSAGE);return null;}
        long id=((Number)model.getValueAt(row,0)).longValue();
        return app.getBills().stream().filter(b->b.getId()==id).findFirst().orElse(null);
    }

    public void refresh() {
        List<Bill> bills=app.getBills();
        LocalDate today=LocalDate.now();
        NumberFormat currency=NumberFormat.getCurrencyInstance();
        long pending=bills.stream().filter(b->b.getStatus()==Bill.Status.PENDING).count();
        double amount=bills.stream().filter(b->b.getStatus()==Bill.Status.PENDING)
                .mapToDouble(Bill::getAmount).sum();
        long upcoming=bills.stream().filter(b->b.getStatus()==Bill.Status.PENDING)
                .filter(b->b.getDueDate().isAfter(today.plusDays(7))).count();
        long overdue=bills.stream().filter(b->b.getStatus()==Bill.Status.PENDING)
                .filter(b->b.getDueDate().isBefore(today)).count();
        pendingCount.setText(Long.toString(pending));pendingAmount.setText(currency.format(amount));
        upcomingCount.setText(Long.toString(upcoming));overdueCount.setText(Long.toString(overdue));
        String selected=(String)filter.getSelectedItem();
        model.setRowCount(0);
        bills.stream().sorted((a,b)->a.getDueDate().compareTo(b.getDueDate()))
                .filter(b->matchesFilter(b,selected,today))
                .forEach(b->model.addRow(new Object[]{b.getId(),b.getName(),currency.format(b.getAmount()),
                        b.getCategory(),b.getDueDate(),b.getDisplayStatus(today),b.getDescription()}));
    }

    private boolean matchesFilter(Bill bill,String selected,LocalDate today) {
        if("Paid".equals(selected))return bill.getStatus()==Bill.Status.PAID;
        if(bill.getStatus()==Bill.Status.PAID)return "All bills".equals(selected);
        return switch(selected==null?"All bills":selected) {
            case "Upcoming" -> bill.getDueDate().isAfter(today.plusDays(7));
            case "Due soon" -> !bill.getDueDate().isBefore(today)&&!bill.getDueDate().isAfter(today.plusDays(7));
            case "Overdue" -> bill.getDueDate().isBefore(today);
            default -> true;
        };
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this,message,"Invalid bill",JOptionPane.WARNING_MESSAGE);
    }

    private static final class StatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table,Object value,boolean selected,
                                                        boolean focus,int row,int column) {
            Component component=super.getTableCellRendererComponent(table,value,selected,focus,row,column);
            if(!selected) {
                String status=String.valueOf(value);
                setForeground("Overdue".equals(status)?RED
                        :"Due soon".equals(status)?ORANGE
                        :"Paid".equals(status)?GREEN:new Color(71,85,105));
            }
            setFont(getFont().deriveFont(Font.BOLD));
            return component;
        }
    }
}
