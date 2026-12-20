package bank;

import bank.model.Account;
import bank.model.Transaction;
import bank.model.TransactionStatus;
import bank.model.TransactionType;
import bank.service.Bank;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

public class Main {
    private static final int ACCOUNTS_COUNT = 20;
    private static final BigDecimal INITIAL_BALANCE = new BigDecimal("1000.00");
    private static final int THREAD_COUNT = 16;
    private static final int TRANSFERS_COUNT = 10_000;

    public static void main(String[] args) throws InterruptedException {
        Bank bank = new Bank();

        List<Account> accounts = new ArrayList<>();
        for (int i = 0; i < ACCOUNTS_COUNT; i++) {
            accounts.add(bank.createAccount(INITIAL_BALANCE));
        }

        bank.deposit(1, new BigDecimal("500.00"));
        bank.withdraw(2, new BigDecimal("200.00"));
        bank.withdraw(3, new BigDecimal("5000.00")); 

        BigDecimal totalBeforeTransfers = bank.getTotalBalance();
        System.out.println("Общий баланс банка ДО массовых переводов: " + totalBeforeTransfers);

        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
        long startTime = System.currentTimeMillis();

        for (int i = 0; i < TRANSFERS_COUNT; i++) {
            executor.submit(() -> {
                ThreadLocalRandom random = ThreadLocalRandom.current();
                long fromId = random.nextLong(1, ACCOUNTS_COUNT + 1);
                long toId = random.nextLong(1, ACCOUNTS_COUNT + 1);
                BigDecimal amount = BigDecimal.valueOf(random.nextInt(100, 30_001), 2);
                bank.transfer(fromId, toId, amount);
            });
        }

        executor.shutdown();
        boolean finished = executor.awaitTermination(1, TimeUnit.MINUTES);
        long durationMs = System.currentTimeMillis() - startTime;

        if (!finished) {
            System.err.println("Ошибка: не все потоки завершились вовремя!");
            return;
        }

        BigDecimal totalAfterTransfers = bank.getTotalBalance();
        boolean hasNegativeBalance = bank.getAllAccounts().stream()
                .anyMatch(acc -> acc.getBalance().compareTo(BigDecimal.ZERO) < 0);

        System.out.println("Выполнено переводов: " + TRANSFERS_COUNT + " за " + durationMs + " мс");
        System.out.println("Общий баланс банка ПОСЛЕ массовых переводов: " + totalAfterTransfers);
        System.out.println("Сохранение общей суммы: " +
                (totalBeforeTransfers.compareTo(totalAfterTransfers) == 0 ? "OK" : "ОШИБКА!"));
        System.out.println("Наличие отрицательных балансов: " + (hasNegativeBalance ? "ОШИБКА!" : "НЕТ (OK)"));

        List<Transaction> log = bank.getTransactionLog();
        long successTransfers = log.stream()
                .filter(tx -> tx.getType() == TransactionType.TRANSFER && tx.getStatus() == TransactionStatus.SUCCESS)
                .count();
        long insufficientFunds = log.stream()
                .filter(tx -> tx.getStatus() == TransactionStatus.FAILED_INSUFFICIENT_FUNDS)
                .count();
        long sameAccount = log.stream()
                .filter(tx -> tx.getStatus() == TransactionStatus.FAILED_SAME_ACCOUNT)
                .count();

        System.out.println("\n Статистика журнала транзакций ");
        System.out.println("Всего записей в журнале: " + log.size());
        System.out.println("Успешных переводов: " + successTransfers);
        System.out.println("Отклонено (недостаточно средств): " + insufficientFunds);
        System.out.println("Отклонено (перевод самому себе): " + sameAccount);

        System.out.println("\n Итоговые балансы счетов ");
        bank.getAllAccounts().forEach(System.out::println);

        System.out.println("\n Последние 10 записей журнала транзакций ");
        int fromIndex = Math.max(0, log.size() - 10);
        for (int i = fromIndex; i < log.size(); i++) {
            System.out.println(log.get(i));
        }
    }
}