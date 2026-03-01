package com.budgeter.model;

public record Account(
    String accountId, String name, String type,
    String institution, double balance, String lastSynced
) {
    public java.util.List<Object> toSheetRow() {
        return java.util.List.of(accountId, name, type, institution, balance, lastSynced);
    }
}
