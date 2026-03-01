package com.budgeter.model;

public record Transaction(
    String date, String description, double amount,
    String category, String account, String plaidTransactionId
) {
    public java.util.List<Object> toSheetRow() {
        return java.util.List.of(date, description, amount, category, account, plaidTransactionId);
    }
}
