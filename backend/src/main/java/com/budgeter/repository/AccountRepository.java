package com.budgeter.repository;

import com.budgeter.model.AccountRow;
import com.internal.sheets.exception.SheetsWrapperException;
import com.internal.sheets.service.SheetsService;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class AccountRepository {

    private final SheetsService sheetsService;

    public AccountRepository(SheetsService sheetsService) {
        this.sheetsService = sheetsService;
    }

    public List<AccountRow> findAll() throws SheetsWrapperException {
        return sheetsService.readAll(AccountRow.class);
    }

    public void saveAll(List<AccountRow> rows) throws SheetsWrapperException {
        sheetsService.appendAll(rows);
    }
}
