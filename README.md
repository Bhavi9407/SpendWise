# SpendWise – Personal Finance Management

SpendWise is a professional Java 21 Swing desktop application for recording income and expenses, reviewing financial history, managing monthly budgets, and tracking savings goals. It uses local CSV storage and custom Swing chart painting.

## Features

- Modern Zoho Expense-inspired light sidebar with blue accents.
- Monthly and yearly dashboard/report period selectors.
- Period totals for income, expenses, balance, and savings.
- Separate Add Income and Add Expense forms.
- Optional transaction descriptions.
- Transaction history with description search and type, category, and month filters.
- Edit and delete selected transactions.
- Category pie chart and monthly/yearly income-versus-expense charts.
- Separate monthly budgets, budget reset confirmation, 80% warnings, and exceeded-budget alerts.
- Savings goals with target and saved amounts, progress bars, remaining totals, and update/delete actions.
- Bill reminders with upcoming, due-soon, overdue, and paid statuses, CSV persistence, and optional expense recording.
- Monthly, yearly, and custom-date-range PDF exports from Reports, with financial summaries and transaction details.
- Automatic CSV persistence.
- Validates amounts and dates while allowing descriptions to remain empty.
- Recovers from malformed saved transaction, budget, or goal data with a startup warning where applicable.

## Technologies

- Java 21
- Java Swing
- CSV file storage
- Standard Java libraries only

## Run in VS Code

1. Install a JDK 21 distribution and the Java extensions for VS Code.
2. Open this project folder in VS Code.
3. Open `Main.java` and select **Run Java** (or use the Run button).

Alternatively, open a terminal in the project folder and run:

```powershell
javac *.java
java Main
```
## Project structure

- `Main.java` – application entry point.
- `ExpenseTracker.java` – main window, navigation, and panel coordination.
- `DashboardPanel.java` – monthly/yearly dashboard summaries and recent transactions.
- `TransactionPanel.java` – transaction forms, filtering, editing, and deletion.
- `ReportPanel.java` – reports and Swing analytics panels.
- `ExpenseChartPanel.java` – custom pie and bar chart painting.
- `BudgetManager.java` and `BudgetPanel.java` – per-month budget persistence and UI.
- `GoalsManager.java` and `SavingsGoalsPanel.java` – savings goal persistence and UI.
- `Bill.java`, `BillsManager.java`, and `BillRemindersPanel.java` – reminder model, CSV storage, and bill management UI.
- `PdfReportExporter.java` – dependency-free paginated PDF report generation.
- `FileManager.java`, `CsvSupport.java`, and `Transaction.java` – transaction storage and model.

## CSV storage

The application creates a `data` folder beside the Java files as needed:

- `data/transactions.csv` – existing format: `id,date,type,category,description,amount`.
- `data/budget.csv` – format: `month,budget`, with separate entries such as `2026-12,15000`.
- `data/savings-goals.csv` – `id,name,target_amount,saved_amount`.
- `data/bills.csv` – `id,name,amount,category,due_date,description,status,transaction_id`.

Existing transaction, budget, and savings records are loaded on startup. The budget loader migrates the original single monthly-budget format to the selected month without deleting transaction history. CSV fields containing commas or quotation marks are escaped and parsed safely.

Bill reminders are stored separately and do not alter transaction data. When marking a bill paid, choose **Record expense** to open a pre-filled expense form; the bill remains pending if the form is cancelled. A persisted transaction link prevents recording the same bill more than once.

PDF reports are generated directly with Java standard-library file APIs and a small built-in PDF writer; no third-party PDF library or print driver is required. Use one of the export buttons on Reports, choose the report period (for custom ranges), and select a save location.

## Screenshots

Add application screenshots here:

- `screenshots/dashboard.png`
- `screenshots/transactions.png`
- `screenshots/reports.png`
- `screenshots/budgets.png`
- `screenshots/savings-goals.png`

## Future enhancements

- Export reports to PDF or CSV.
- Recurring transactions and subscriptions.
- Optional cloud backup.
