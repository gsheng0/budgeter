package com.budgeter.model;

import com.internal.sheets.annotation.SheetColumn;
import com.internal.sheets.annotation.SheetTab;

@SheetTab("Transactions")
public record TransactionRow(
    @SheetColumn("A") String date,
    @SheetColumn("B") String description,
    @SheetColumn("C") double amount,
    @SheetColumn("D") String category,
    @SheetColumn("E") String account,
    @SheetColumn("F") String plaidTransactionId
) {}
