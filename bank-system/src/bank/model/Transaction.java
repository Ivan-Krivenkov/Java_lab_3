package bank.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Transaction {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    private final long id;
    private final LocalDateTime timestamp;
    private final TransactionType type;
    private final Long fromAccountId;
    private final Long toAccountId;
    private final BigDecimal amount;
    private final TransactionStatus status;
    private final String threadName;

    public Transaction(long id,
                       TransactionType type,
                       Long fromAccountId,
                       Long toAccountId,
                       BigDecimal amount,
                       TransactionStatus status) {
        this.id = id;
        this.timestamp = LocalDateTime.now();
        this.type = type;
        this.fromAccountId = fromAccountId;
        this.toAccountId = toAccountId;
        this.amount = amount;
        this.status = status;
        this.threadName = Thread.currentThread().getName();
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public TransactionType getType() {
        return type;
    }

    @Override
    public String toString() {
        return String.format("[%s] #%d | %-14s | from=%-4s -> to=%-4s | сумма=%-10s | %-25s | %s",
                timestamp.format(FORMATTER),
                id,
                type,
                fromAccountId != null ? fromAccountId : "-",
                toAccountId != null ? toAccountId : "-",
                amount,
                status,
                threadName);
    }
}