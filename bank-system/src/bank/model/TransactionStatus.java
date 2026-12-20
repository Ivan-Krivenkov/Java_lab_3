package bank.model;

public enum TransactionStatus {
    SUCCESS,
    FAILED_INSUFFICIENT_FUNDS,
    FAILED_INVALID_AMOUNT,
    FAILED_SAME_ACCOUNT,
    FAILED_ACCOUNT_NOT_FOUND
}