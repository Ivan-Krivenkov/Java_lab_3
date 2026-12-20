package bank.model;

import java.math.BigDecimal;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class Account {
    private final long id;
    private BigDecimal balance;
    private final Lock lock = new ReentrantLock();

    public Account(long id, BigDecimal initialBalance) {
        if (initialBalance == null || initialBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Начальный баланс не может быть отрицательным");
        }
        this.id = id;
        this.balance = initialBalance;
    }

    public long getId() {
        return id;
    }

    public Lock getLock() {
        return lock;
    }

    public BigDecimal getBalance() {
        lock.lock();
        try {
            return balance;
        } finally {
            lock.unlock();
        }
    }

    public void depositInternal(BigDecimal amount) {
        balance = balance.add(amount);
    }

    public boolean withdrawInternal(BigDecimal amount) {
        if (balance.compareTo(amount) < 0) {
            return false;
        }
        balance = balance.subtract(amount);
        return true;
    }

    @Override
    public String toString() {
        return "Account{id=" + id + ", balance=" + getBalance() + "}";
    }
}