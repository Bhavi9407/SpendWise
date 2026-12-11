import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class PdfReportExporter {
    private static final double PAGE_WIDTH = 595;
    private static final double PAGE_HEIGHT = 842;
    private static final double LEFT = 42;
    private static final double RIGHT = 553;
    private static final double BOTTOM = 770;
    private static final Charset WIN_ANSI = Charset.forName("windows-1252");
    private final List<Page> pages = new ArrayList<>();
    private final String reportTitle;
    private final String periodLabel;
    private final NumberFormat currency = NumberFormat.getCurrencyInstance();

    private PdfReportExporter(String reportTitle, String periodLabel) {
        this.reportTitle = reportTitle;
        this.periodLabel = periodLabel;
    }

    public static void export(Path target, String reportTitle, LocalDate start, LocalDate end,
                              List<Transaction> transactions) throws IOException {
        if (start == null || end == null || end.isBefore(start)) {
            throw new IllegalArgumentException("The report date range is invalid.");
        }
        PdfReportExporter exporter = new PdfReportExporter(reportTitle,
                start.equals(end) ? start.toString() : start + " to " + end);
        exporter.create(start, end, transactions);
        Files.write(target, exporter.buildPdf());
    }

    private void create(LocalDate start, LocalDate end, List<Transaction> allTransactions) {
        List<Transaction> transactions = allTransactions.stream()
                .filter(t -> !t.getDate().isBefore(start) && !t.getDate().isAfter(end))
                .sorted(Comparator.comparing(Transaction::getDate).thenComparingLong(Transaction::getId))
                .toList();
        double income = 0;
        double expenses = 0;
        Map<String, Double> categories = new TreeMap<>();
        Map<YearMonth, double[]> months = new TreeMap<>();
        for (Transaction transaction : transactions) {
            YearMonth month = YearMonth.from(transaction.getDate());
            double[] totals = months.computeIfAbsent(month, ignored -> new double[2]);
            if (transaction.getType() == Transaction.Type.INCOME) {
                income += transaction.getAmount();
                totals[0] += transaction.getAmount();
            } else {
                expenses += transaction.getAmount();
                totals[1] += transaction.getAmount();
                categories.merge(transaction.getCategory(), transaction.getAmount(), Double::sum);
            }
        }

        newPage();
        section("Financial summary");
        addText("Total income: " + format(income), LEFT, 11, true);
        addText("Total expenses: " + format(expenses), LEFT + 265, 11, true);
        addText("Net balance: " + format(income - expenses), LEFT, 29, true);
        addText("Transactions: " + transactions.size(), LEFT + 265, 29, false);
        current().y += 42;

        section("Category-wise expense breakdown");
        List<String[]> categoryRows = new ArrayList<>();
        for (Map.Entry<String, Double> entry : categories.entrySet()) {
            double share = expenses == 0 ? 0 : entry.getValue() / expenses * 100;
            categoryRows.add(new String[]{entry.getKey(), format(entry.getValue()),
                    String.format(java.util.Locale.ROOT, "%.1f%%", share)});
        }
        if (categoryRows.isEmpty()) categoryRows.add(new String[]{"No expenses recorded", format(0), "0.0%"});
        table(new String[]{"Category", "Expenses", "Share"}, new double[]{280, 130, 101},
                categoryRows, new boolean[]{false, true, true});

        section("Income vs expense summary");
        List<String[]> monthlyRows = new ArrayList<>();
        DateTimeFormatter monthFormatter = DateTimeFormatter.ofPattern("MMM yyyy");
        for (Map.Entry<YearMonth, double[]> entry : months.entrySet()) {
            double[] totals = entry.getValue();
            monthlyRows.add(new String[]{entry.getKey().atDay(1).format(monthFormatter),
                    format(totals[0]), format(totals[1]), format(totals[0] - totals[1])});
        }
        if (monthlyRows.isEmpty()) monthlyRows.add(new String[]{"No transactions", format(0), format(0), format(0)});
        table(new String[]{"Month", "Income", "Expenses", "Net"}, new double[]{110, 135, 135, 131},
                monthlyRows, new boolean[]{false, true, true, true});

        section("Transaction history");
        List<String[]> transactionRows = new ArrayList<>();
        for (Transaction transaction : transactions) {
            transactionRows.add(new String[]{
                    transaction.getDate().toString(),
                    transaction.getType().name(),
                    transaction.getCategory(),
                    transaction.getDescription().isBlank() ? "-" : transaction.getDescription(),
                    format(transaction.getAmount())
            });
        }
        if (transactionRows.isEmpty()) {
            transactionRows.add(new String[]{"-", "-", "-", "No transactions in this period", format(0)});
        }
        table(new String[]{"Date", "Type", "Category", "Description", "Amount"},
                new double[]{67, 55, 84, 220, 85}, transactionRows,
                new boolean[]{false, false, false, false, true});
    }

    private void newPage() {
        Page page = new Page();
        pages.add(page);
        page.text(LEFT, 29, "SpendWise", 18, true);
        page.text(LEFT, 51, reportTitle + "  |  " + periodLabel, 11, true);
        page.text(LEFT, 68, "Generated " + LocalDate.now(), 9, false);
        page.line(LEFT, 79, RIGHT, 79, new java.awt.Color(207, 216, 228));
        page.y = 98;
    }

    private void section(String title) {
        ensureSpace(28);
        Page page = current();
        page.text(LEFT, page.y, title, 13, true);
        page.line(LEFT, page.y + 5, RIGHT, page.y + 5, new java.awt.Color(222, 230, 239));
        page.y += 22;
    }

    private void table(String[] headers, double[] widths, List<String[]> rows, boolean[] rightAligned) {
        drawTableHeader(headers, widths);
        for (String[] row : rows) {
            List<List<String>> wrapped = new ArrayList<>();
            int height = 1;
            for (int col = 0; col < row.length; col++) {
                List<String> lines = wrap(row[col], widths[col] - 10, 9);
                wrapped.add(lines);
                height = Math.max(height, lines.size());
            }
            double rowHeight = Math.max(19, height * 12 + 6);
            if (current().y + rowHeight > BOTTOM) {
                newPage();
                drawTableHeader(headers, widths);
            }
            Page page = current();
            double x = LEFT;
            for (int col = 0; col < row.length; col++) {
                double width = widths[col];
                for (int line = 0; line < wrapped.get(col).size(); line++) {
                    String value = wrapped.get(col).get(line);
                    double textWidth = approximateWidth(value, 9);
                    double textX = rightAligned[col] ? x + width - textWidth - 5 : x + 5;
                    page.text(textX, page.y + 13 + line * 12, value, 9, false);
                }
                x += width;
            }
            page.line(LEFT, page.y + rowHeight, RIGHT, page.y + rowHeight,
                    new java.awt.Color(234, 238, 243));
            page.y += rowHeight;
        }
        current().y += 12;
    }

    private void drawTableHeader(String[] headers, double[] widths) {
        if (current().y + 22 > BOTTOM) newPage();
        Page page = current();
        page.rectangle(LEFT, page.y, RIGHT - LEFT, 20, new java.awt.Color(239, 244, 250));
        double x = LEFT;
        for (int i = 0; i < headers.length; i++) {
            page.text(x + 5, page.y + 14, headers[i], 9, true);
            x += widths[i];
        }
        page.y += 20;
    }

    private void ensureSpace(double needed) {
        if (current().y + needed > BOTTOM) newPage();
    }

    private Page current() {
        return pages.get(pages.size() - 1);
    }

    private String format(double amount) {
        String formatted = currency.format(amount);
        StringBuilder supported = new StringBuilder();
        for (int offset = 0; offset < formatted.length();) {
            int codePoint = formatted.codePointAt(offset);
            offset += Character.charCount(codePoint);
            if (codePoint <= 255) {
                supported.appendCodePoint(codePoint);
            } else if (Character.getType(codePoint) == Character.CURRENCY_SYMBOL) {
                supported.append(currency.getCurrency().getCurrencyCode()).append(' ');
            } else {
                supported.append('?');
            }
        }
        return supported.toString();
    }

    private void addText(String text,double x,int verticalOffset,boolean bold) {
        current().text(x,current().y+verticalOffset,text,bold?11:10,bold);
    }

    private static List<String> wrap(String text, double width, int fontSize) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        int maxChars = Math.max(1, (int) (width / (fontSize * 0.52)));
        for (String sourceWord : text.split("\\s+")) {
            String word = sourceWord;
            while (approximateWidth(word, fontSize) > width) {
                if (line.length() > 0) {
                    lines.add(line.toString());
                    line.setLength(0);
                }
                lines.add(word.substring(0, maxChars));
                word = word.substring(maxChars);
            }
            String next = line.length() == 0 ? word : line + " " + word;
            if (approximateWidth(next, fontSize) > width && line.length() > 0) {
                lines.add(line.toString());
                line.setLength(0);
                line.append(word);
            } else {
                line.setLength(0);
                line.append(next);
            }
        }
        if (line.length() > 0 || lines.isEmpty()) lines.add(line.toString());
        return lines;
    }

    private static double approximateWidth(String text, int fontSize) {
        return text.length() * fontSize * 0.52;
    }

    private byte[] buildPdf() throws IOException {
        int pageCount = pages.size();
        int objectCount = 4 + pageCount * 2;
        List<byte[]> objects = new ArrayList<>(objectCount + 1);
        objects.add(null);
        objects.add(ascii("<< /Type /Catalog /Pages 2 0 R >>"));
        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < pageCount; i++) kids.append(5 + i * 2).append(" 0 R ");
        objects.add(ascii("<< /Type /Pages /Kids [" + kids + "] /Count " + pageCount + " >>"));
        objects.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>"));
        objects.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>"));

        for (int i = 0; i < pageCount; i++) {
            Page page = pages.get(i);
            page.text(LEFT, 811, "SpendWise  |  " + reportTitle, 8, false);
            page.text(RIGHT - 60, 811, "Page " + (i + 1) + " of " + pageCount, 8, false);
            page.line(LEFT, 817, RIGHT, 817, new java.awt.Color(207, 216, 228));
            byte[] content = page.content.toString().getBytes(StandardCharsets.ISO_8859_1);
            int pageObject = 5 + i * 2;
            int contentObject = pageObject + 1;
            objects.add(ascii("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
                    + "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents "
                    + contentObject + " 0 R >>"));
            ByteArrayOutputStream streamObject = new ByteArrayOutputStream();
            streamObject.write(ascii("<< /Length " + content.length + " >>\nstream\n"));
            streamObject.write(content);
            streamObject.write(ascii("\nendstream"));
            objects.add(streamObject.toByteArray());
        }

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        pdf.write(ascii("%PDF-1.4\n"));
        long[] offsets = new long[objects.size()];
        for (int i = 1; i < objects.size(); i++) {
            offsets[i] = pdf.size();
            pdf.write(ascii(i + " 0 obj\n"));
            pdf.write(objects.get(i));
            pdf.write(ascii("\nendobj\n"));
        }
        long xrefOffset = pdf.size();
        pdf.write(ascii("xref\n0 " + objects.size() + "\n"));
        pdf.write(ascii("0000000000 65535 f \n"));
        for (int i = 1; i < objects.size(); i++) {
            pdf.write(ascii(String.format(java.util.Locale.ROOT, "%010d 00000 n \n", offsets[i])));
        }
        pdf.write(ascii("trailer\n<< /Size " + objects.size() + " /Root 1 0 R >>\n"));
        pdf.write(ascii("startxref\n" + xrefOffset + "\n%%EOF\n"));
        return pdf.toByteArray();
    }

    private static byte[] ascii(String value) {
        return value.getBytes(StandardCharsets.ISO_8859_1);
    }

    private static final class Page {
        private final StringBuilder content = new StringBuilder();
        private double y;

        private void text(double x, double top, String text, int size, boolean bold) {
            String font = bold ? "F2" : "F1";
            content.append("BT /").append(font).append(' ').append(size).append(" Tf ")
                    .append(number(x)).append(' ').append(number(PAGE_HEIGHT - top))
                    .append(" Td (").append(escapePdf(text)).append(") Tj ET\n");
        }

        private void line(double x1, double top1, double x2, double top2, java.awt.Color color) {
            content.append(color(color)).append(" RG ")
                    .append(number(x1)).append(' ').append(number(PAGE_HEIGHT - top1)).append(" m ")
                    .append(number(x2)).append(' ').append(number(PAGE_HEIGHT - top2)).append(" l S\n");
        }

        private void rectangle(double x, double top, double width, double height, java.awt.Color color) {
            content.append(color(color)).append(" rg ")
                    .append(number(x)).append(' ').append(number(PAGE_HEIGHT - top - height)).append(' ')
                    .append(number(width)).append(' ').append(number(height)).append(" re f\n");
        }

        private static String color(java.awt.Color color) {
            return number(color.getRed() / 255.0) + " " + number(color.getGreen() / 255.0)
                    + " " + number(color.getBlue() / 255.0);
        }

        private static String escapePdf(String value) {
            byte[] bytes = value.getBytes(WIN_ANSI);
            StringBuilder escaped = new StringBuilder();
            for (byte item : bytes) {
                int b = item & 0xff;
                if (b == '(' || b == ')' || b == '\\') escaped.append('\\').append((char) b);
                else if (b < 32 || b > 126) {
                    escaped.append('\\');
                    escaped.append((char) ('0' + ((b >> 6) & 7)));
                    escaped.append((char) ('0' + ((b >> 3) & 7)));
                    escaped.append((char) ('0' + (b & 7)));
                } else escaped.append((char) b);
            }
            return escaped.toString();
        }

        private static String number(double value) {
            return String.format(java.util.Locale.ROOT, "%.2f", value);
        }
    }
}
