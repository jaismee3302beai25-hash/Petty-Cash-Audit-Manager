import java.sql.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

public class CashService {
    private final Map<Integer, String> categories = new HashMap<>();

    public CashService() {
        categories.put(1, "Stationery");
        categories.put(2, "Travel");
        categories.put(3, "Refreshments");
        categories.put(4, "Courier");
        categories.put(5, "Repairs");
        categories.put(6, "Miscellaneous");
    }

    public Map<Integer, String> getCategories() {
        return categories;
    }

    public void createAccount(String name, BigDecimal openingBalance) throws SQLException {
        if (openingBalance.compareTo(BigDecimal.ZERO) < 0)
            throw new IllegalArgumentException("Opening balance cannot be negative.");

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                 "INSERT INTO petty_cash_account(account_name, balance) VALUES (?, ?)")) {
            ps.setString(1, name);
            ps.setBigDecimal(2, openingBalance);
            ps.executeUpdate();
        }
    }

    public void recordReceipt(int accountId, BigDecimal amount, String employee,
                              String reference, String description, LocalDate date) throws SQLException {
        if (amount.compareTo(BigDecimal.ZERO) <= 0)
            throw new IllegalArgumentException("Amount must be greater than zero.");

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                lockAccount(con, accountId);
                updateBalance(con, accountId, amount);
                insertEntry(con, accountId, "RECEIPT", date, amount, employee,
                            null, reference, description, null);
                con.commit();
            } catch (Exception ex) {
                con.rollback();
                if (ex instanceof SQLException) throw (SQLException) ex;
                throw new SQLException(ex);
            }
        }
    }

    public void recordExpense(int accountId, BigDecimal amount, String employee,
                              String category, String reference, String description,
                              LocalDate date) throws SQLException, InsufficientCashException {
        if (amount.compareTo(BigDecimal.ZERO) <= 0)
            throw new IllegalArgumentException("Amount must be greater than zero.");
        if (!categories.containsValue(category))
            throw new IllegalArgumentException("Please select a valid category.");

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                BigDecimal balance = lockAccount(con, accountId);
                if (amount.compareTo(balance) > 0)
                    throw new InsufficientCashException("Expense rejected. Available cash: " + balance);

                updateBalance(con, accountId, amount.negate());
                insertEntry(con, accountId, "EXPENSE", date, amount, employee,
                            category, reference, description, null);
                con.commit();
            } catch (InsufficientCashException ex) {
                con.rollback();
                throw ex;
            } catch (Exception ex) {
                con.rollback();
                if (ex instanceof SQLException) throw (SQLException) ex;
                throw new SQLException(ex);
            }
        }
    }

    // Correction entries are new ledger rows, not edits to old entries.
    // Positive amount adds cash; negative amount reduces cash.
    public void recordCorrection(int accountId, BigDecimal signedAmount, String employee,
                                String reference, String description, LocalDate date,
                                int originalEntryId) throws SQLException, InsufficientCashException {
        if (signedAmount.compareTo(BigDecimal.ZERO) == 0)
            throw new IllegalArgumentException("Correction amount cannot be zero.");

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                BigDecimal balance = lockAccount(con, accountId);
                if (signedAmount.compareTo(BigDecimal.ZERO) < 0 &&
                    signedAmount.abs().compareTo(balance) > 0)
                    throw new InsufficientCashException("Correction rejected: insufficient balance.");

                updateBalance(con, accountId, signedAmount);
                insertEntry(con, accountId, "CORRECTION", date, signedAmount.abs(),
                            employee, "Correction", reference, description, originalEntryId);
                con.commit();
            } catch (InsufficientCashException ex) {
                con.rollback();
                throw ex;
            } catch (Exception ex) {
                con.rollback();
                if (ex instanceof SQLException) throw (SQLException) ex;
                throw new SQLException(ex);
            }
        }
    }

    private BigDecimal lockAccount(Connection con, int accountId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
            "SELECT balance FROM petty_cash_account WHERE account_id=? FOR UPDATE")) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Account not found.");
                return rs.getBigDecimal("balance");
            }
        }
    }

    private void updateBalance(Connection con, int accountId, BigDecimal change) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
            "UPDATE petty_cash_account SET balance=balance+? WHERE account_id=?")) {
            ps.setBigDecimal(1, change);
            ps.setInt(2, accountId);
            ps.executeUpdate();
        }
    }

    private void insertEntry(Connection con, int accountId, String type, LocalDate date,
                            BigDecimal amount, String employee, String category,
                            String reference, String description, Integer correctionOf) throws SQLException {
        String sql = "INSERT INTO ledger_entry(account_id, entry_type, entry_date, amount, " +
                     "employee, category, reference, description, correction_of) " +
                     "VALUES(?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.setString(2, type);
            ps.setDate(3, Date.valueOf(date));
            ps.setBigDecimal(4, amount);
            ps.setString(5, employee);
            ps.setString(6, category);
            ps.setString(7, reference);
            ps.setString(8, description);
            if (correctionOf == null) ps.setNull(9, Types.INTEGER);
            else ps.setInt(9, correctionOf);
            ps.executeUpdate();
        }
    }

    public List<LedgerEntry> getLedger(int accountId) throws SQLException {
        List<LedgerEntry> list = new ArrayList<>();
        String sql = "SELECT * FROM ledger_entry WHERE account_id=? ORDER BY entry_date, entry_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new LedgerEntry(rs.getInt("entry_id"), rs.getInt("account_id"),
                        rs.getString("entry_type"), rs.getDate("entry_date").toLocalDate(),
                        rs.getBigDecimal("amount"), rs.getString("employee"),
                        rs.getString("category"), rs.getString("reference"),
                        rs.getString("description")));
                }
            }
        }
        return list;
    }

    public BigDecimal getBalance(int accountId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                "SELECT balance FROM petty_cash_account WHERE account_id=?")) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Account not found.");
                return rs.getBigDecimal("balance");
            }
        }
    }

    public void dailyReport(int accountId, LocalDate day) throws SQLException {
        List<LedgerEntry> entries = getLedger(accountId).stream()
            .filter(e -> e.getDate().equals(day)).collect(Collectors.toList());
        BigDecimal receipts = entries.stream().filter(e -> e.getType().equals("RECEIPT"))
            .map(LedgerEntry::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal expenses = entries.stream().filter(e -> e.getType().equals("EXPENSE"))
            .map(LedgerEntry::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal corrections = entries.stream().filter(e -> e.getType().equals("CORRECTION"))
            .map(e -> e.getDescription() != null && e.getDescription().startsWith("ADD:")
                ? e.getAmount() : e.getAmount().negate())
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        System.out.println("\\nDaily Report for " + day);
        System.out.println("Receipts: " + receipts);
        System.out.println("Expenses: " + expenses);
        System.out.println("Correction net (simplified display): " + corrections);
        System.out.println("Current account balance: " + getBalance(accountId));
    }

    public void categoryReport(int accountId) throws SQLException {
        Map<String, BigDecimal> totals = getLedger(accountId).stream()
            .filter(e -> e.getType().equals("EXPENSE"))
            .collect(Collectors.groupingBy(LedgerEntry::getCategory,
                Collectors.reducing(BigDecimal.ZERO, LedgerEntry::getAmount, BigDecimal::add)));
        System.out.println("\\nCategory-wise Expense Report");
        totals.forEach((category, total) -> System.out.println(category + " : " + total));
    }

    public void monthlyReport(int accountId, int year, int month) throws SQLException {
        List<LedgerEntry> entries = getLedger(accountId).stream()
            .filter(e -> e.getDate().getYear() == year && e.getDate().getMonthValue() == month)
            .collect(Collectors.toList());
        BigDecimal receipts = entries.stream().filter(e -> e.getType().equals("RECEIPT"))
            .map(LedgerEntry::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal expenses = entries.stream().filter(e -> e.getType().equals("EXPENSE"))
            .map(LedgerEntry::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        System.out.println("\\nMonthly Summary: " + month + "/" + year);
        System.out.println("Total receipts: " + receipts);
        System.out.println("Total expenses: " + expenses);
        System.out.println("Account's current balance: " + getBalance(accountId));
    }
}
