import java.math.BigDecimal;
import java.time.LocalDate;

public class LedgerEntry {
    private final int id;
    private final int accountId;
    private final String type;
    private final LocalDate date;
    private final BigDecimal amount;
    private final String employee;
    private final String category;
    private final String reference;
    private final String description;

    public LedgerEntry(int id, int accountId, String type, LocalDate date,
                       BigDecimal amount, String employee, String category,
                       String reference, String description) {
        this.id = id;
        this.accountId = accountId;
        this.type = type;
        this.date = date;
        this.amount = amount;
        this.employee = employee;
        this.category = category;
        this.reference = reference;
        this.description = description;
    }

    public int getId() { return id; }
    public int getAccountId() { return accountId; }
    public String getType() { return type; }
    public LocalDate getDate() { return date; }
    public BigDecimal getAmount() { return amount; }
    public String getEmployee() { return employee; }
    public String getCategory() { return category; }
    public String getReference() { return reference; }
    public String getDescription() { return description; }
}
