package com.budgeter.model;

import com.internal.sheets.annotation.SheetColumn;
import com.internal.sheets.annotation.SheetTab;

@SheetTab("Categories")
public record CategoryRow(
    @SheetColumn("A") String name,
    @SheetColumn("B") String parentCategory
) {}
