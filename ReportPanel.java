import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import javax.swing.JTextField;

public class ReportPanel extends JPanel {
    private final ExpenseTracker app;
    private final JComboBox<String> viewSelector = new JComboBox<>(new String[]{"Monthly","Yearly"});
    private final JComboBox<String> periodSelector = new JComboBox<>();
    private final JLabel incomeValue = new JLabel();
    private final JLabel expensesValue = new JLabel();
    private final JLabel savingsValue = new JLabel();
    private final ExpenseChartPanel categoryChart = new ExpenseChartPanel("Expenses by category",true);
    private final ExpenseChartPanel monthlyChart = new ExpenseChartPanel("Income versus expenses",false);
    private final ExpenseChartPanel yearlyChart = new ExpenseChartPanel("Monthly income versus expenses",false);
    private final DefaultTableModel monthlyModel = new DefaultTableModel(
            new Object[]{"Month","Income","Expenses","Savings"},0) {
        @Override public boolean isCellEditable(int r,int c){return false;}
    };
    private final DefaultTableModel categoryModel = new DefaultTableModel(
            new Object[]{"Category","Expenses"},0) {
        @Override public boolean isCellEditable(int r,int c){return false;}
    };
    private List<Transaction> transactions=List.of();
    private final Color primary=new Color(45,111,211);
    private final Color border=new Color(226,232,240);

    public ReportPanel(ExpenseTracker app) {
        this.app=app;
        setLayout(new BorderLayout(0,14));
        setOpaque(false);
        JPanel controls=new JPanel(new FlowLayout(FlowLayout.LEFT,8,0));
        controls.setOpaque(false);
        controls.add(viewSelector); controls.add(periodSelector);
        JPanel exports=new JPanel(new FlowLayout(FlowLayout.RIGHT,7,0));
        exports.setOpaque(false);
        JButton monthlyExport=exportButton("Export Monthly PDF");
        JButton yearlyExport=exportButton("Export Yearly PDF");
        JButton customExport=exportButton("Export Custom Range");
        exports.add(monthlyExport);exports.add(yearlyExport);exports.add(customExport);
        JPanel totals=new JPanel(new GridLayout(1,3,12,0));
        totals.setOpaque(false);
        totals.add(createCard("TOTAL INCOME",incomeValue,new Color(25,135,84)));
        totals.add(createCard("TOTAL EXPENSES",expensesValue,new Color(205,73,73)));
        totals.add(createCard("TOTAL SAVINGS",savingsValue,primary));
        JPanel north=new JPanel(new BorderLayout());
        north.setOpaque(false);
        JPanel selectors=new JPanel(new BorderLayout());selectors.setOpaque(false);
        selectors.add(controls,BorderLayout.WEST);selectors.add(exports,BorderLayout.EAST);
        north.add(totals,BorderLayout.CENTER);north.add(selectors,BorderLayout.SOUTH);
        JPanel charts=new JPanel(new GridLayout(1,2,14,0));
        charts.setOpaque(false); charts.add(categoryChart); charts.add(monthlyChart);
        JTabbedPane tabs=new JTabbedPane();
        tabs.addTab("Visual analytics",charts);
        tabs.addTab("By category",table(categoryModel));
        tabs.addTab("Monthly summary",table(monthlyModel));
        add(north,BorderLayout.NORTH); add(tabs,BorderLayout.CENTER);
        viewSelector.addActionListener(e->rebuildPeriods());
        periodSelector.addActionListener(e->refresh(transactions));
        monthlyExport.addActionListener(e->exportSelectedMonth());
        yearlyExport.addActionListener(e->exportSelectedYear());
        customExport.addActionListener(e->exportCustomRange());
        rebuildPeriods();
    }

    private JButton exportButton(String label) {
        JButton button=new JButton(label);
        button.setBackground(primary);button.setForeground(Color.WHITE);
        button.setFont(new Font("Segoe UI",Font.BOLD,11));button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(8,10,8,10));
        return button;
    }

    private void exportSelectedMonth() {
        YearMonth month="Monthly".equals(viewSelector.getSelectedItem())
                ?YearMonth.parse((String)periodSelector.getSelectedItem()):YearMonth.now();
        chooseExport("Monthly report",month.atDay(1),month.atEndOfMonth());
    }

    private void exportSelectedYear() {
        int year="Yearly".equals(viewSelector.getSelectedItem())
                ?Integer.parseInt((String)periodSelector.getSelectedItem()):LocalDate.now().getYear();
        chooseExport("Yearly report",LocalDate.of(year,1,1),LocalDate.of(year,12,31));
    }

    private void exportCustomRange() {
        LocalDate today=LocalDate.now();
        JTextField start=new JTextField(today.withDayOfYear(1).toString(),12);
        JTextField end=new JTextField(today.toString(),12);
        JPanel form=new JPanel(new GridLayout(0,2,8,8));
        form.add(new JLabel("Start date (YYYY-MM-DD)"));form.add(start);
        form.add(new JLabel("End date (YYYY-MM-DD)"));form.add(end);
        if(JOptionPane.showConfirmDialog(this,form,"Custom report date range",
                JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=JOptionPane.OK_OPTION)return;
        try {
            LocalDate from=LocalDate.parse(start.getText().trim());
            LocalDate to=LocalDate.parse(end.getText().trim());
            if(to.isBefore(from))throw new IllegalArgumentException("End date must be on or after start date.");
            chooseExport("Custom date range report",from,to);
        } catch(java.time.format.DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this,"Enter valid dates in YYYY-MM-DD format.",
                    "Invalid date range",JOptionPane.WARNING_MESSAGE);
        } catch(IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this,ex.getMessage(),"Invalid date range",JOptionPane.WARNING_MESSAGE);
        }
    }

    private void chooseExport(String type,LocalDate start,LocalDate end) {
        JFileChooser chooser=new JFileChooser();
        chooser.setDialogTitle("Save "+type);
        chooser.setSelectedFile(new java.io.File("SpendWise-"+start+"-to-"+end+".pdf"));
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("PDF files (*.pdf)","pdf"));
        if(chooser.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        Path target=chooser.getSelectedFile().toPath();
        if(!target.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".pdf"))
            target=target.resolveSibling(target.getFileName()+".pdf");
        try {
            PdfReportExporter.export(target,type,start,end,app.getTransactions());
            JOptionPane.showMessageDialog(this,"Report exported to:\n"+target,
                    "PDF report exported",JOptionPane.INFORMATION_MESSAGE);
        } catch(IOException|IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this,"Could not export PDF:\n"+ex.getMessage(),
                    "Export failed",JOptionPane.ERROR_MESSAGE);
        }
    }

    private JPanel createCard(String title,JLabel value,Color accent) {
        JPanel card=new JPanel(new BorderLayout(0,8));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0,4,0,0,accent),
                BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(border),
                        BorderFactory.createEmptyBorder(12,14,12,12))));
        JLabel label=new JLabel(title);
        label.setFont(new Font("Segoe UI",Font.BOLD,10));
        value.setFont(new Font("Segoe UI",Font.BOLD,20));
        card.add(label,BorderLayout.NORTH); card.add(value,BorderLayout.CENTER);
        return card;
    }

    private JPanel table(DefaultTableModel model) {
        JTable table=new JTable(model); table.setRowHeight(36); table.setFillsViewportHeight(true);
        JPanel panel=new JPanel(new BorderLayout()); panel.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));
        panel.add(new JScrollPane(table),BorderLayout.CENTER); return panel;
    }

    private void rebuildPeriods() {
        periodSelector.removeAllItems();
        if ("Monthly".equals(viewSelector.getSelectedItem())) {
            YearMonth now=YearMonth.now();
            for(int i=11;i>=0;i--) periodSelector.addItem(now.minusMonths(i).toString());
        } else {
            int now=java.time.LocalDate.now().getYear();
            for(int y=now;y>=now-10;y--) periodSelector.addItem(Integer.toString(y));
        }
        refresh(transactions);
    }

    public void refresh(List<Transaction> list) {
        this.transactions=list;
        NumberFormat currency=NumberFormat.getCurrencyInstance();
        Map<String,Double> categories=new LinkedHashMap<>();
        Map<YearMonth,Double> expenseMonths=new TreeMap<>();
        Map<YearMonth,Double> incomeMonths=new TreeMap<>();
        Map<YearMonth,double[]> monthlyTotals=new TreeMap<>();
        boolean monthly="Monthly".equals(viewSelector.getSelectedItem());
        String period=(String)periodSelector.getSelectedItem();
        double income=0,expenses=0;
        for(Transaction t:list) {
            boolean inPeriod=false;
            if(period!=null) {
                inPeriod=monthly
                        ? YearMonth.from(t.getDate()).toString().equals(period)
                        : Integer.toString(t.getDate().getYear()).equals(period);
            }
            if(inPeriod) {
                if(t.getType()==Transaction.Type.INCOME) income+=t.getAmount();
                else {
                    expenses+=t.getAmount();
                    categories.merge(t.getCategory(),t.getAmount(),Double::sum);
                }
            }
            YearMonth key=YearMonth.from(t.getDate());
            double[] totals=monthlyTotals.computeIfAbsent(key,k->new double[2]);
            if(t.getType()==Transaction.Type.INCOME) totals[0]+=t.getAmount();
            else totals[1]+=t.getAmount();
        }
        incomeValue.setText(currency.format(income));
        expensesValue.setText(currency.format(expenses));
        savingsValue.setText(currency.format(income-expenses));
        categoryChart.setCategoryData(categories);
        categoryModel.setRowCount(0);
        categories.forEach((k,v)->categoryModel.addRow(new Object[]{k,currency.format(v)}));
        monthlyModel.setRowCount(0);
        if(monthly) {
            YearMonth ym=period==null?YearMonth.now():YearMonth.parse(period);
            double[] selected=monthlyTotals.getOrDefault(ym,new double[2]);
            monthlyModel.addRow(new Object[]{ym, currency.format(selected[0]),currency.format(selected[1]),currency.format(selected[0]-selected[1])});
            expenseMonths.put(ym,selected[1]); incomeMonths.put(ym,selected[0]);
        } else {
            int year=period==null?java.time.LocalDate.now().getYear():Integer.parseInt(period);
            for(int m=1;m<=12;m++) {
                YearMonth ym=YearMonth.of(year,m);
                double[] totals=monthlyTotals.getOrDefault(ym,new double[2]);
                monthlyModel.addRow(new Object[]{ym,currency.format(totals[0]),currency.format(totals[1]),currency.format(totals[0]-totals[1])});
                incomeMonths.put(ym,totals[0]); expenseMonths.put(ym,totals[1]);
            }
        }
        monthlyChart.setComparisonData(incomeMonths, expenseMonths);
        repaint();
    }

}
