import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

public class DashboardPanel extends JPanel {
    private static final Color PRIMARY = new Color(45, 111, 211);
    private static final Color INCOME = new Color(25, 135, 84);
    private static final Color EXPENSE = new Color(205, 73, 73);
    private static final Color BORDER = new Color(226, 232, 240);
    private final ExpenseTracker app;
    private final JComboBox<String> view = new JComboBox<>(new String[]{"Monthly","Yearly"});
    private final JComboBox<String> period = new JComboBox<>();
    private final JLabel income = new JLabel();
    private final JLabel expenses = new JLabel();
    private final JLabel balance = new JLabel();
    private final JLabel savings = new JLabel();
    private final JLabel budgetStatus = new JLabel();
    private final JProgressBar budgetBar = new JProgressBar(0,100);
    private final JLabel goalStatus = new JLabel();
    private final JProgressBar goalBar = new JProgressBar(0,100);
    private final ExpenseChartPanel chart;
    private final DefaultTableModel recent = new DefaultTableModel(
            new Object[]{"Date","Type","Category","Description","Amount"},0) {
        @Override public boolean isCellEditable(int r,int c){return false;}
    };
    private final DefaultTableModel upcomingBills = new DefaultTableModel(
            new Object[]{"Bill","Due date","Amount","Status"},0) {
        @Override public boolean isCellEditable(int r,int c){return false;}
    };

    public DashboardPanel(ExpenseTracker app) {
        this.app=app;
        setLayout(new BorderLayout(0,16));
        setOpaque(false);
        JPanel controls=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0));
        controls.setOpaque(false);
        JButton previous=new JButton("\u25C0");
        JButton next=new JButton("\u25B6");
        styleIcon(previous); styleIcon(next);
        controls.add(view); controls.add(previous); controls.add(period); controls.add(next);
        previous.addActionListener(e->movePeriod(-1));
        next.addActionListener(e->movePeriod(1));
        view.addActionListener(e->rebuildPeriod());
        period.addActionListener(e->refresh(app.getTransactions()));

        JPanel cards=new JPanel(new GridLayout(1,4,12,0)); cards.setOpaque(false);
        cards.add(card("TOTAL INCOME",income,INCOME));
        cards.add(card("TOTAL EXPENSES",expenses,EXPENSE));
        cards.add(card("CURRENT BALANCE",balance,PRIMARY));
        cards.add(card("PERIOD SAVINGS",savings,PRIMARY));
        JPanel north=new JPanel(new BorderLayout()); north.setOpaque(false);
        north.add(cards,BorderLayout.CENTER); north.add(controls,BorderLayout.SOUTH);

        chart=new ExpenseChartPanel("Income vs Expenses",false);
        chart.setMinimumSize(new Dimension(300,250));
        JTable table=new JTable(recent); table.setRowHeight(36); table.setFillsViewportHeight(true);
        table.getTableHeader().setFont(new Font("Segoe UI",Font.BOLD,12));
        JPanel recentCard=panel("Recent transactions"); recentCard.add(new JScrollPane(table),BorderLayout.CENTER);

        JPanel progressCard=panel("Progress overview");
        JPanel progressGrid=new JPanel(new GridLayout(2,1,0,14)); progressGrid.setOpaque(false);
        budgetBar.setStringPainted(true); goalBar.setStringPainted(true);
        progressGrid.add(progressBlock("Monthly budget",budgetStatus,budgetBar));
        progressGrid.add(progressBlock("Savings goals",goalStatus,goalBar));
        progressCard.add(progressGrid,BorderLayout.CENTER);

        JTable billsTable=new JTable(upcomingBills);billsTable.setRowHeight(32);billsTable.setFillsViewportHeight(true);
        JPanel billsCard=panel("Upcoming bills");billsCard.add(new JScrollPane(billsTable),BorderLayout.CENTER);
        JPanel bottom=new JPanel(new GridLayout(2,2,12,12)); bottom.setOpaque(false);
        bottom.add(chart); bottom.add(recentCard); bottom.add(progressCard);bottom.add(billsCard);
        add(north,BorderLayout.NORTH); add(bottom,BorderLayout.CENTER);
        rebuildPeriod();
    }

    private JPanel card(String title,JLabel value,Color accent) {
        JPanel card=panel(""); card.setLayout(new BorderLayout(0,8));
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,4,0,0,accent),
                BorderFactory.createEmptyBorder(14,14,14,12)));
        JLabel label=new JLabel(title); label.setFont(new Font("Segoe UI",Font.BOLD,10));
        label.setForeground(new Color(100,116,139));
        value.setFont(new Font("Segoe UI",Font.BOLD,21)); value.setForeground(new Color(38,52,69));
        card.add(label,BorderLayout.NORTH); card.add(value,BorderLayout.CENTER); return card;
    }

    private JPanel panel(String title) {
        JPanel p=new JPanel(new BorderLayout(0,10)); p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(14,14,14,14)));
        if(!title.isEmpty()) {
            JLabel h=new JLabel(title); h.setFont(new Font("Segoe UI",Font.BOLD,15));
            h.setForeground(new Color(38,52,69)); p.add(h,BorderLayout.NORTH);
        }
        return p;
    }

    private JPanel progressBlock(String title,JLabel status,JProgressBar bar) {
        JPanel p=new JPanel(new BorderLayout(0,6)); p.setOpaque(false);
        JLabel h=new JLabel(title); h.setFont(new Font("Segoe UI",Font.BOLD,12)); h.setForeground(new Color(38,52,69));
        status.setFont(new Font("Segoe UI",Font.PLAIN,11)); status.setForeground(new Color(100,116,139));
        bar.setForeground(PRIMARY); bar.setBackground(new Color(235,240,246)); bar.setPreferredSize(new Dimension(100,18));
        p.add(h,BorderLayout.NORTH); p.add(bar,BorderLayout.CENTER); p.add(status,BorderLayout.SOUTH); return p;
    }

    private void styleIcon(JButton b) {
        b.setPreferredSize(new Dimension(34,28)); b.setForeground(PRIMARY); b.setBackground(Color.WHITE);
        b.setBorder(BorderFactory.createLineBorder(BORDER)); b.setFocusPainted(false);
    }

    private void rebuildPeriod() {
        period.removeAllItems();
        if("Monthly".equals(view.getSelectedItem())) {
            YearMonth now=YearMonth.now();
            for(int i=24;i>=0;i--) period.addItem(now.minusMonths(i).toString());
            period.setSelectedItem(now.toString());
        } else {
            int now=java.time.LocalDate.now().getYear();
            for(int y=now+1;y>=now-20;y--) period.addItem(Integer.toString(y));
            period.setSelectedItem(Integer.toString(now));
        }
        refresh(app.getTransactions());
    }

    private void movePeriod(int direction) {
        int index=period.getSelectedIndex();
        int next=index+direction;
        if(next>=0 && next<period.getItemCount()) period.setSelectedIndex(next);
    }

    public void refresh(List<Transaction> transactions) {
        NumberFormat currency=NumberFormat.getCurrencyInstance();
        double in=0,out=0;
        int count=0;
        java.util.Map<YearMonth,double[]> totals=new java.util.TreeMap<>();
        boolean monthly="Monthly".equals(view.getSelectedItem());
        String selected=(String)period.getSelectedItem();
        for(Transaction t:transactions) {
            boolean match=monthly
                    ? YearMonth.from(t.getDate()).toString().equals(selected)
                    : Integer.toString(t.getDate().getYear()).equals(selected);
            if(match) {
                count++;
                if(t.getType()==Transaction.Type.INCOME) in+=t.getAmount();
                else out+=t.getAmount();
            }
            YearMonth key=YearMonth.from(t.getDate());
            double[] v=totals.computeIfAbsent(key,k->new double[2]);
            if(t.getType()==Transaction.Type.INCOME)v[0]+=t.getAmount();else v[1]+=t.getAmount();
        }
        income.setText(currency.format(in)); expenses.setText(currency.format(out));
        balance.setText(currency.format(in-out)); savings.setText(currency.format(in-out));
        java.util.Map<YearMonth,Double> incomeMap=new java.util.TreeMap<>();
        java.util.Map<YearMonth,Double> expenseMap=new java.util.TreeMap<>();
        if(monthly) {
            YearMonth ym=selected==null?YearMonth.now():YearMonth.parse(selected);
            double[] v=totals.getOrDefault(ym,new double[2]);
            incomeMap.put(ym,v[0]); expenseMap.put(ym,v[1]);
        } else {
            int year=selected==null?java.time.LocalDate.now().getYear():Integer.parseInt(selected);
            for(int m=1;m<=12;m++){YearMonth ym=YearMonth.of(year,m);double[]v=totals.getOrDefault(ym,new double[2]);incomeMap.put(ym,v[0]);expenseMap.put(ym,v[1]);}
        }
        chart.setComparisonData(incomeMap,expenseMap);
        recent.setRowCount(0);
        transactions.stream().sorted((a,b)->b.getDate().compareTo(a.getDate())).limit(8)
                .forEach(t->recent.addRow(new Object[]{t.getDate(),t.getType(),t.getCategory(),t.getDescription(),currency.format(t.getAmount())}));
        upcomingBills.setRowCount(0);
        LocalDate today=LocalDate.now();
        app.getBills().stream().filter(b->b.getStatus()==Bill.Status.PENDING)
                .sorted((a,b)->a.getDueDate().compareTo(b.getDueDate())).limit(5)
                .forEach(b->upcomingBills.addRow(new Object[]{b.getName(),b.getDueDate(),
                        currency.format(b.getAmount()),b.getDisplayStatus(today)}));
        updateProgress(transactions,currency,monthly,selected);
    }

    private void updateProgress(List<Transaction> transactions,NumberFormat currency,boolean monthly,String selected) {
        YearMonth ym=monthly && selected!=null?YearMonth.parse(selected):YearMonth.now();
        double budget=app.getBudgetManager().getBudget(ym);
        double spent=transactions.stream().filter(t->t.getType()==Transaction.Type.EXPENSE)
                .filter(t->YearMonth.from(t.getDate()).equals(ym)).mapToDouble(Transaction::getAmount).sum();
        int pct=budget>0?(int)Math.min(100,Math.round(spent/budget*100)):0;
        budgetBar.setValue(pct); budgetBar.setString(pct+"%");
        budgetStatus.setText(budget>0?currency.format(spent)+" spent of "+currency.format(budget):"No budget set");
        budgetBar.setForeground(pct>=100?EXPENSE:pct>=80?new Color(224,153,45):PRIMARY);
        try {
            List<SavingsGoal> goals=app.getGoalsManager().loadGoals();
            double saved=goals.stream().mapToDouble(SavingsGoal::getSavedAmount).sum();
            double target=goals.stream().mapToDouble(SavingsGoal::getTargetAmount).sum();
            int gp=target>0?(int)Math.min(100,Math.round(saved/target*100)):0;
            goalBar.setValue(gp); goalBar.setString(gp+"%");
            goalStatus.setText(goals.isEmpty()?"No savings goals":currency.format(saved)+" saved of "+currency.format(target));
        } catch(IOException e) {
            goalStatus.setText("Savings goals unavailable"); goalBar.setValue(0); goalBar.setString("0%");
        }
    }
}
