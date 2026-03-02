package com.budgeter.service;

import com.internal.sheets.exception.SheetsWrapperException;
import com.internal.sheets.service.SheetsService;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
public class SheetInitializer {

    private static final List<String> REQUIRED_TABS = List.of("Transactions", "Accounts", "Categories");
    private final SheetsService sheetsService;

    public SheetInitializer(SheetsService sheetsService) {
        this.sheetsService = sheetsService;
    }

    @PostConstruct
    public void initialize() throws SheetsWrapperException {
        Set<String> existingTabs = Set.copyOf(sheetsService.listTabs());
        for (String tab : REQUIRED_TABS) {
            if (!existingTabs.contains(tab)) {
                sheetsService.createTab(tab);
            }
        }
    }
}
