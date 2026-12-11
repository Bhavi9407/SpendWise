import java.awt.EventQueue;
import javax.swing.JOptionPane;
import javax.swing.UIManager;

public class Main {
    public static void main(String[] args) {
        EventQueue.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                ExpenseTracker tracker = new ExpenseTracker();
                tracker.setVisible(true);
                tracker.showDataWarnings();
            } catch (Exception exception) {
                JOptionPane.showMessageDialog(null,
                        "SpendWise could not start:\n" + exception.getMessage(),
                        "Startup error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
