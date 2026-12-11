import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

/**
 * Draws the category pie chart or monthly expense bar chart without libraries.
 */
public class ExpenseChartPanel extends JPanel {
    private static final Color[] CHART_COLORS = {
            new Color(54, 112, 190), new Color(34, 154, 111), new Color(224, 153, 45),
            new Color(140, 101, 190), new Color(218, 91, 91), new Color(56, 164, 174),
            new Color(112, 126, 145)
    };
    private final String title;
    private final boolean pieChart;
    private Map<String, Double> categoryData = new LinkedHashMap<>();
    private Map<YearMonth, Double> monthlyData = new TreeMap<>();
    private Map<YearMonth, Double> comparisonIncome = new TreeMap<>();
    private boolean comparisonMode;

    public ExpenseChartPanel(String title, boolean pieChart) {
        this.title = title;
        this.pieChart = pieChart;
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(229, 234, 240)),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)));
        setMinimumSize(new java.awt.Dimension(250, 220));
    }

    public void setCategoryData(Map<String, Double> categoryData) {
        this.categoryData = new LinkedHashMap<>(categoryData);
        repaint();
    }

    public void setMonthlyData(Map<YearMonth, Double> monthlyData) {
        this.monthlyData = new TreeMap<>(monthlyData);
        comparisonMode = false;
        repaint();
    }

    public void setComparisonData(Map<YearMonth, Double> incomeData,
                                  Map<YearMonth, Double> expenseData) {
        this.comparisonIncome = new TreeMap<>(incomeData);
        this.monthlyData = new TreeMap<>(expenseData);
        comparisonMode = true;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(38, 52, 69));
        g.setFont(new Font("Segoe UI", Font.BOLD, 15));
        g.drawString(title, 18, 27);
        if (pieChart) {
            paintPieChart(g);
        } else {
            paintBarChart(g);
        }
        g.dispose();
    }

    private void paintPieChart(Graphics2D g) {
        double total = categoryData.values().stream().mapToDouble(Double::doubleValue).sum();
        if (total <= 0) {
            drawEmptyMessage(g, "No expense data to display.");
            return;
        }

        int diameter = Math.max(100, Math.min(205, Math.min(getHeight() - 70, getWidth() / 2)));
        int x = 25;
        int y = Math.max(42, (getHeight() - diameter) / 2 + 8);
        int startAngle = 0;
        int index = 0;
        List<Map.Entry<String, Double>> entries = new ArrayList<>(categoryData.entrySet());
        for (int i = 0; i < entries.size(); i++) {
            Map.Entry<String, Double> entry = entries.get(i);
            int angle = i == entries.size() - 1
                    ? 360 - startAngle : (int) Math.round(entry.getValue() / total * 360);
            g.setColor(CHART_COLORS[index++ % CHART_COLORS.length]);
            g.fillArc(x, y, diameter, diameter, startAngle, angle);
            startAngle += angle;
        }

        int legendX = x + diameter + 22;
        int legendY = Math.max(65, y + 13);
        int maxLegendWidth = Math.max(80, getWidth() - legendX - 10);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        NumberFormatHelper formatter = new NumberFormatHelper();
        index = 0;
        for (Map.Entry<String, Double> entry : entries) {
            int rowY = legendY + index * 24;
            if (rowY > getHeight() - 12) {
                break;
            }
            g.setColor(CHART_COLORS[index % CHART_COLORS.length]);
            g.fillRoundRect(legendX, rowY - 10, 11, 11, 3, 3);
            g.setColor(new Color(55, 68, 84));
            String label = entry.getKey() + "  " + formatter.format(entry.getValue());
            g.drawString(clip(label, maxLegendWidth), legendX + 18, rowY);
            index++;
        }
    }

    private void paintBarChart(Graphics2D g) {
        if (monthlyData.isEmpty()) {
            drawEmptyMessage(g, "No monthly expense data to display.");
            return;
        }

        List<Map.Entry<YearMonth, Double>> entries = new ArrayList<>(monthlyData.entrySet());
        if (entries.size() > 12) {
            entries = new ArrayList<>(entries.subList(entries.size() - 12, entries.size()));
        }
        int left = 58;
        int right = Math.max(left + 40, getWidth() - 20);
        int top = 52;
        int bottom = getHeight() - 48;
        double max = entries.stream().mapToDouble(Map.Entry::getValue).max().orElse(0);
        if (comparisonMode) {
            max = Math.max(max, comparisonIncome.values().stream()
                    .mapToDouble(Double::doubleValue).max().orElse(0));
        }
        if (max <= 0) {
            max = 1;
        }

        g.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        g.setStroke(new BasicStroke(1));
        for (int tick = 0; tick <= 4; tick++) {
            int y = bottom - (bottom - top) * tick / 4;
            g.setColor(new Color(229, 234, 240));
            g.drawLine(left, y, right, y);
            g.setColor(new Color(111, 126, 145));
            String valueLabel = new NumberFormatHelper().format(max * tick / 4.0);
            g.drawString(valueLabel, 5, y + 4);
        }

        int slotWidth = Math.max(1, (right - left) / entries.size());
        int barWidth = Math.max(8, Math.min(34, slotWidth - 10));
        int labelStep = Math.max(1, (int) Math.ceil(45.0 / slotWidth));
        int index = 0;
        for (Map.Entry<YearMonth, Double> entry : entries) {
            int barHeight = (int) Math.round((bottom - top) * entry.getValue() / max);
            int barX = left + index * slotWidth + (slotWidth - barWidth) / 2;
            if (comparisonMode) {
                int incomeHeight = (int) Math.round((bottom - top)
                        * comparisonIncome.getOrDefault(entry.getKey(), 0.0) / max);
                int pairWidth = Math.max(6, barWidth / 2);
                g.setColor(new Color(34, 154, 111));
                g.fillRoundRect(barX - pairWidth / 2, bottom - incomeHeight,
                        pairWidth, incomeHeight, 5, 5);
                g.setColor(new Color(218, 91, 91));
                g.fillRoundRect(barX + pairWidth / 2, bottom - barHeight,
                        pairWidth, barHeight, 5, 5);
            } else {
                g.setColor(new Color(54, 112, 190));
                g.fillRoundRect(barX, bottom - barHeight, barWidth, barHeight, 7, 7);
            }
            g.setColor(new Color(75, 88, 104));
            if (index % labelStep == 0) {
                String month = entry.getKey().getMonth().getDisplayName(TextStyle.SHORT, Locale.getDefault());
                String year = Integer.toString(entry.getKey().getYear()).substring(2);
                String label = month + " '" + year;
                Rectangle2D bounds = g.getFontMetrics().getStringBounds(label, g);
                g.drawString(label,
                        left + index * slotWidth + (float) (slotWidth - bounds.getWidth()) / 2,
                        bottom + 18);
            }
            index++;
        }
    }

    private void drawEmptyMessage(Graphics2D g, String message) {
        g.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        g.setColor(new Color(111, 126, 145));
        g.drawString(message, 20, Math.max(65, getHeight() / 2));
    }

    private String clip(String text, int availableWidth) {
        java.awt.FontMetrics metrics = getFontMetrics(new Font("Segoe UI", Font.PLAIN, 12));
        if (metrics.stringWidth(text) <= availableWidth) {
            return text;
        }
        String clipped = text;
        while (!clipped.isEmpty() && metrics.stringWidth(clipped + "…") > availableWidth) {
            clipped = clipped.substring(0, clipped.length() - 1);
        }
        return clipped + "…";
    }

    private static class NumberFormatHelper {
        private final java.text.NumberFormat formatter = java.text.NumberFormat.getCurrencyInstance();

        private String format(double amount) {
            return formatter.format(amount);
        }
    }
}
