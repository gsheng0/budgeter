package com.budgeter.repository;

import com.budgeter.model.TransactionRow;
import com.internal.sheets.exception.SheetsWrapperException;
import com.internal.sheets.service.SheetsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionRepositoryTest {

    @Mock private SheetsService sheetsService;

    private TransactionRepository repository;

    @BeforeEach
    void setUp() {
        repository = new TransactionRepository(sheetsService);
    }

    @Test
    void findAll_delegatesToSheetsService() throws SheetsWrapperException {
        List<TransactionRow> expected = List.of(
                new TransactionRow("2026-03-01", "Coffee", -4.5, "FOOD", "acct-1", "txn-1")
        );
        when(sheetsService.readAll(TransactionRow.class)).thenReturn(expected);

        List<TransactionRow> result = repository.findAll();

        assertEquals(expected, result);
        verify(sheetsService).readAll(TransactionRow.class);
    }

    @Test
    void saveAll_delegatesToSheetsService() throws SheetsWrapperException {
        List<TransactionRow> rows = List.of(
                new TransactionRow("2026-03-01", "Coffee", -4.5, "FOOD", "acct-1", "txn-1")
        );

        repository.saveAll(rows);

        verify(sheetsService).appendAll(rows);
    }

    @Test
    void updateCategory_delegatesToSheetsService() throws SheetsWrapperException {
        TransactionRow updated = new TransactionRow("2026-03-01", "Coffee", -4.5, "DINING", "acct-1", "txn-1");

        repository.updateCategory(5, updated);

        verify(sheetsService).update(updated, 5);
    }

    @Test
    void findAllTransactionIds_extractsIdsFromRows() throws SheetsWrapperException {
        when(sheetsService.readAll(TransactionRow.class)).thenReturn(List.of(
                new TransactionRow("2026-03-01", "Coffee", -4.5, "FOOD", "acct-1", "txn-1"),
                new TransactionRow("2026-03-02", "Gas", -30.0, "TRANSPORT", "acct-1", "txn-2"),
                new TransactionRow("2026-03-03", "Manual", -10.0, "OTHER", "acct-1", null)
        ));

        Set<String> ids = repository.findAllTransactionIds();

        assertEquals(Set.of("txn-1", "txn-2"), ids);
    }
}
