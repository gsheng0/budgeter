package com.budgeter.repository;

import com.budgeter.model.TransactionRow;
import com.internal.sheets.exception.SheetsWrapperException;
import com.internal.sheets.service.SheetsService;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
public class TransactionRepository {

    private final SheetsService sheetsService;

    public TransactionRepository(SheetsService sheetsService) {
        this.sheetsService = sheetsService;
    }

    public List<TransactionRow> findAll() throws SheetsWrapperException {
        return sheetsService.readAll(TransactionRow.class);
    }

    public void saveAll(List<TransactionRow> rows) throws SheetsWrapperException {
        sheetsService.appendAll(rows);
    }

    public void updateCategory(int rowNumber, TransactionRow updated) throws SheetsWrapperException {
        sheetsService.update(updated, rowNumber);
    }

    public Set<String> findAllTransactionIds() throws SheetsWrapperException {
        return findAll().stream()
                .map(TransactionRow::plaidTransactionId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }
}
