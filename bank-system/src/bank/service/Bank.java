package bank.service;

import bank.model.Account;
import bank.model.Transaction;
import bank.model.TransactionStatus;
import bank.model.TransactionType;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicLong;

public class Bank {
    private final ConcurrentHashMap<Long, Account> accounts = new ConcurrentHashMap<>();
    private final Queue<Transaction> transactionLog = new ConcurrentLinkedQueue<>();
    private final AtomicLong accountIdGenerator = new AtomicLong(1);
    private final AtomicLong transactionIdGenerator = new AtomicLong(1);

    public Account createAccount(BigDecimal initialBalance) {
        if (initialBalance == null || initialBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Начальный баланс должен быть >= 0");
        }
        long id = accountIdGenerator.getAndIncrement();
        Account account = new Account(id, initialBalance);
        accounts.put(id, account);
        log(TransactionType.CREATE_ACCOUNT, null, id, initialBalance, TransactionStatus.SUCCESS);
        return account;
    }

    public boolean deposit(long accountId, BigDecimal amount) {
        if (!isValidAmount(amount)) {
            log(TransactionType.DEPOSIT, null, accountId, amount, TransactionStatus.FAILED_INVALID_AMOUNT);
            return false;
        }

        Account account = accounts.get(accountId);
        if (account == null) {
            log(TransactionType.DEPOSIT, null, accountId, amount, TransactionStatus.FAILED_ACCOUNT_NOT_FOUND);
            return false;
        }

        account.getLock().lock();
        try {
            account.depositInternal(amount);
            log(TransactionType.DEPOSIT, null, accountId, amount, TransactionStatus.SUCCESS);
            return true;
        } finally {
            account.getLock().unlock();
        }
    }

    public boolean withdraw(long accountId, BigDecimal amount) {
        if (!isValidAmount(amount)) {
            log(TransactionType.WITHDRAW, accountId, null, amount, TransactionStatus.FAILED_INVALID_AMOUNT);
            return false;
        }

        Account account = accounts.get(accountId);
        if (account == null) {
            log(TransactionType.WITHDRAW, accountId, null, amount, TransactionStatus.FAILED_ACCOUNT_NOT_FOUND);
            return false;
        }

        account.getLock().lock();
        try {
            if (account.withdrawInternal(amount)) {
                log(TransactionType.WITHDRAW, accountId, null, amount, TransactionStatus.SUCCESS);
                return true;
            } else {
                log(TransactionType.WITHDRAW, accountId, null, amount, TransactionStatus.FAILED_INSUFFICIENT_FUNDS);
                return false;
            }
        } finally {
            account.getLock().unlock();
        }
    }

    public boolean transfer(long fromAccountId, long toAccountId, BigDecimal amount) {
        if (!isValidAmount(amount)) {
            log(TransactionType.TRANSFER, fromAccountId, toAccountId, amount, TransactionStatus.FAILED_INVALID_AMOUNT);
            return false;
        }

        if (fromAccountId == toAccountId) {
            log(TransactionType.TRANSFER, fromAccountId, toAccountId, amount, TransactionStatus.FAILED_SAME_ACCOUNT);
            return false;
        }

        Account from = accounts.get(fromAccountId);
        Account to = accounts.get(toAccountId);

        if (from == null || to == null) {
            log(TransactionType.TRANSFER, fromAccountId, toAccountId, amount, TransactionStatus.FAILED_ACCOUNT_NOT_FOUND);
            return false;
        }

        Account firstLock = from.getId() < to.getId() ? from : to;
        Account secondLock = from.getId() < to.getId() ? to : from;

        firstLock.getLock().lock();
        try {
            secondLock.getLock().lock();
            try {
                if (from.withdrawInternal(amount)) {
                    to.depositInternal(amount);
                    log(TransactionType.TRANSFER, fromAccountId, toAccountId, amount, TransactionStatus.SUCCESS);
                    return true;
                } else {
                    log(TransactionType.TRANSFER, fromAccountId, toAccountId, amount, TransactionStatus.FAILED_INSUFFICIENT_FUNDS);
                    return false;
                }
            } finally {
                secondLock.getLock().unlock();
            }
        } finally {
            firstLock.getLock().unlock();
        }
    }


    public BigDecimal getTotalBalance() {
        return accounts.values().stream()
                .map(Account::getBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Collection<Account> getAllAccounts() {
        return accounts.values();
    }

    public List<Transaction> getTransactionLog() {
        return new ArrayList<>(transactionLog);
    }

    private boolean isValidAmount(BigDecimal amount) {
        return amount != null && amount.compareTo(BigDecimal.ZERO) > 0;
    }

    private void log(TransactionType type,
                     Long fromId,
                     Long toId,
                     BigDecimal amount,
                     TransactionStatus status) {
        long txId = transactionIdGenerator.getAndIncrement();
        transactionLog.add(new Transaction(txId, type, fromId, toId, amount, status));
    }
}