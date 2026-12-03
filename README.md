# UniBudget — Smart Student Expense & Allowance Forecaster

**BITP 3113 – Object-Oriented Programming Group Project**

UniBudget is a Java Swing desktop application built with the **Model-View-Controller (MVC)** architecture and backed by **MariaDB / MySQL**. It helps university students track monthly allowances and expenses while predicting whether their spending pace will last through the end of the month.

---

## Key Features

- **Smart Allowance Forecaster (Innovative & Calculation Module)**
  - Calculates **Daily Safe-to-Spend** allowance based on remaining balance and remaining days in the month.
  - Predicts an estimated **"Broke Date"** when current burn rate exceeds available funds, or projects **Month-End Savings** when on track.
  - Computes a **Budget Health Score (0–100)** with status tiers (`Excellent`, `Healthy`, `Caution`, `At Risk`), category overspending alerts (`WARNING` at 80%+, `EXCEEDED` at 100%+), and actionable spending recommendations.
- **Core CRUD & Search**
  - View active transactions and category budgets in sortable tables.
  - Search transactions by keyword (title, notes, category, payment method) and filter by category, type (`EXPENSE` / `INCOME`), and month.
  - Add and update transactions, category limits, and monthly allowance.
- **Soft Delete & Recycle Bin**
  - Deleting a transaction or budget archives it (`DeletionTime = NOW()`) instead of hard-deleting it from MariaDB; active records have `DeletionTime IS NULL`.
  - Dedicated **Recycle Bin (Soft Delete)** tab lets users inspect and restore archived records with one click.
- **Third-Party Library Integrations**
  - **JFreeChart 1.5.5** — Interactive Category Expense Pie Chart and Budget Limit vs. Actual Spent Bar Chart.
  - **OpenPDF 1.3.43** — One-click export of a formatted A4 Monthly Financial & Forecast PDF report.
  - **FlatLaf 3.5.4** — Modern desktop Look & Feel for Java Swing.
  - **MariaDB Connector/J 3.5.3** — JDBC driver for MariaDB/MySQL persistence.

---

## Database Design (4 Normalized Tables)

Defined in [`sql/schema.sql`](sql/schema.sql):

1. `USER` — Student profiles, SHA-256 hashed passwords, monthly allowance, `CreationTime`, and `DeletionTime`.
2. `CATEGORY` — Expense and income categories with descriptions, `CreationTime`, and `DeletionTime`.
3. `TRANSACTION` — Student expense/income entries linked to `USER` and `CATEGORY`, with `CreationTime` and `DeletionTime`.
4. `BUDGET` — Monthly spending limits per user and expense category (`UNIQUE(UserID, CategoryID, MonthYear)`), with `CreationTime` and `DeletionTime`.

---

## MVC Package Structure

```text
src/com/unibudget/
├── Main.java                 # Application entry point & FlatLaf initialization
├── model/                    # Domain entities (User, Category, Transaction, Budget, ForecastSummary)
├── dao/                      # JDBC data access layer (UserDAO, CategoryDAO, TransactionDAO, BudgetDAO)
├── controller/               # Business logic & forecaster (AuthController, TransactionController, BudgetController, ForecastController)
├── view/                     # Swing UI (LoginFrame, MainDashboardFrame, OverviewPanel, TransactionPanel, BudgetPanel, AnalyticsPanel, TrashPanel)
└── util/                     # DatabaseConfig, DatabaseConnection, DatabaseInitializer, PasswordHasher, CurrencyFormatter, PdfReportGenerator
```

---

## Getting Started

### Prerequisites
- **JDK 17+** (tested on OpenJDK 27)
- **MariaDB** or **MySQL** running on `localhost:3306`

### 1. First Launch & Automatic Database Setup
Simply run the application—on first boot, **UniBudget opens a Database Connection Setup dialog** where you enter your MariaDB/MySQL host, port, database name, username, and password:
- Click **Test Connection** to verify your credentials.
- Click **Save & Connect** to save settings locally to `config/database.properties` (gitignored) and automatically create `unibudget_db`, all 4 tables, and the 9 default categories.
- Subsequent launches remember your saved credentials automatically, and you can update them anytime via **Database Settings...** on the Sign In screen.

### 2. Optional Demo Seed Data
If you also want sample demo transactions and budgets preloaded (`student1` / `password123`), optionally import `sql/seed.sql`:
```bash
mariadb -u root -p < sql/schema.sql
mariadb -u root -p < sql/seed.sql
```

### 3. Build & Run
- **Linux / macOS:**
  ```bash
  ./run.sh
  ```
- **Windows:**
  ```cmd
  run.bat
  ```
- **Eclipse IDE:** Choose **File → Import → Existing Projects into Workspace** and select the `UniBudget` folder, then run `com.unibudget.Main`.

### Demo Account
- **Username:** `student1`
- **Password:** `password123`
