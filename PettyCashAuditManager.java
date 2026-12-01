import java.sql.SQLException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Scanner;

public class PettyCashAuditManager {
    private static final Scanner sc = new Scanner(System.in);
    private static final CashService service = new CashService();

    public static void main(String[] args) {
        System.out.println("=== PETTY CASH AUDIT MANAGER ===");
        try {
            while (true) {
                System.out.println("\\n1. Create account");
                System.out.println("2. Record receipt");
                System.out.println("3. Record expense");
                System.out.println("4. View ledger");
                System.out.println("5. Daily report");
                System.out.println("6. Category report");
                System.out.println("7. Monthly report");
                System.out.println("8. Correction entry");
                System.out.println("9. Check balance");
                System.out.println("0. Exit");
                System.out.print("Choice: ");
                int choice = Integer.parseInt(sc.nextLine());

                switch (choice) {
                    case 1 -> createAccount();
                    case 2 -> receipt();
                    case 3 -> expense();
                    case 4 -> ledger();
                    case 5 -> dailyReport();
                    case 6 -> service.categoryReport(accountId());
                    case 7 -> monthlyReport();
                    case 8 -> correction();
                    case 9 -> System.out.println("Balance: " + service.getBalance(accountId()));
                    case 0 -> { System.out.println("Goodbye!"); return; }
                    default -> System.out.println("Invalid choice.");
                }
            }
        } catch (Exception e) {
            System.out.println("Application error: " + e.getMessage());
        }
    }

    private static int accountId() {
        System.out.print("Account ID: ");
        return Integer.parseInt(sc.nextLine());
    }

    private static void createAccount() throws SQLException {
        System.out.print("Account name: ");
        String name = sc.nextLine();
        System.out.print("Opening balance: ");
        BigDecimal balance = new BigDecimal(sc.nextLine());
        service.createAccount(name, balance);
        System.out.println("Account created.");
    }

    private static void receipt() throws SQLException {
        int id = accountId();
        System.out.print("Receipt amount: ");
        BigDecimal amount = new BigDecimal(sc.nextLine());
        System.out.print("Employee: ");
        String employee = sc.nextLine();
        System.out.print("Reference: ");
        String ref = sc.nextLine();
        System.out.print("Description/source: ");
        String desc = sc.nextLine();
        service.recordReceipt(id, amount, employee, ref, desc, LocalDate.now());
        System.out.println("Receipt recorded.");
    }

    private static void expense() throws SQLException, InsufficientCashException {
        int id = accountId();
        System.out.print("Expense amount: ");
        BigDecimal amount = new BigDecimal(sc.nextLine());
        System.out.println("Categories: " + service.getCategories().values());
        System.out.print("Category name: ");
        String category = sc.nextLine();
        System.out.print("Employee: ");
        String employee = sc.nextLine();
        System.out.print("Voucher reference: ");
        String ref = sc.nextLine();
        System.out.print("Description: ");
        String desc = sc.nextLine();
        service.recordExpense(id, amount, employee, category, ref, desc, LocalDate.now());
        System.out.println("Expense voucher recorded.");
    }

    private static void ledger() throws SQLException {
        int id = accountId();
        for (LedgerEntry e : service.getLedger(id)) {
            System.out.printf("%d | %s | %s | %s | %s | %s | %s%n",
                e.getId(), e.getDate(), e.getType(), e.getAmount(),
                e.getCategory(), e.getEmployee(), e.getReference());
        }
    }

    private static void dailyReport() throws SQLException {
        int id = accountId();
        System.out.print("Date (YYYY-MM-DD): ");
        LocalDate day = LocalDate.parse(sc.nextLine());
        service.dailyReport(id, day);
    }

    private static void monthlyReport() throws SQLException {
        int id = accountId();
        System.out.print("Year: ");
        int year = Integer.parseInt(sc.nextLine());
        System.out.print("Month (1-12): ");
        int month = Integer.parseInt(sc.nextLine());
        service.monthlyReport(id, year, month);
    }

    private static void correction() throws SQLException, InsufficientCashException {
        int id = accountId();
        System.out.print("Correction signed amount (+ adds cash, - reduces cash): ");
        BigDecimal signed = new BigDecimal(sc.nextLine());
        System.out.print("Original entry ID (0 if not linked): ");
        int original = Integer.parseInt(sc.nextLine());
        System.out.print("Employee: ");
        String employee = sc.nextLine();
        System.out.print("Reference: ");
        String ref = sc.nextLine();
        System.out.print("Description (begin with ADD: if adding cash): ");
        String desc = sc.nextLine();
        service.recordCorrection(id, signed, employee, ref, desc, LocalDate.now(),
                               original == 0 ? null : original);
        System.out.println("Correction entry recorded.");
    }
}
