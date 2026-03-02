package com.budgeter.model;

import com.internal.sheets.annotation.SheetColumn;
import com.internal.sheets.annotation.SheetTab;

@SheetTab("Accounts")
public record AccountRow(
    @SheetColumn("A") String accountId,
    @SheetColumn("B") String name,
    @SheetColumn("C") String type,
    @SheetColumn("D") String institution,
    @SheetColumn("E") double balance,
    @SheetColumn("F") String lastSynced
) {}
