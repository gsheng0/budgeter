package com.budgeter.service;

import com.budgeter.model.TransactionRow;
import com.budgeter.repository.TransactionRepository;
import com.internal.sheets.exception.SheetsWrapperException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock private TransactionRepository transactionRepository;

    private TransactionService transactionService;

    @BeforeEach
    void setUp() {
        transactionService = new TransactionService(transactionRepository);
    }

    @Test
    void getTransactions_noFilters_returnsAll() throws SheetsWrapperException {
        List<TransactionRow> rows = List.of(
                new TransactionRow("2026-03-01", "Coffee", -4.5, "FOOD", "acct-1", "txn-1"),
                new TransactionRow("2026-04-01", "Gas", -30.0, "TRANSPORT", "acct-2", "txn-2")
        );
        when(transactionRepository.findAll()).thenReturn(rows);

        List<TransactionRow> result = transactionService.getTransactions(null, null, null);

        assertEquals(2, result.size());
    }

    @Test
    void getTransactions_filterByMonth() throws SheetsWrapperException {
        List<TransactionRow> rows = List.of(
                new TransactionRow("2026-03-01", "Coffee", -4.5, "FOOD", "acct-1", "txn-1"),
                new TransactionRow("2026-04-01", "Gas", -30.0, "TRANSPORT", "acct-2", "txn-2")
        );
        when(transactionRepository.findAll()).thenReturn(rows);

        List<TransactionRow> result = transactionService.getTransactions("2026-03", null, null);

        assertEquals(1, result.size());
        assertEquals("txn-1", result.get(0).plaidTransactionId());
    }

    @Test
    void getTransactions_filterByCategory() throws SheetsWrapperException {
        List<TransactionRow> rows = List.of(
                new TransactionRow("2026-03-01", "Coffee", -4.5, "FOOD", "acct-1", "txn-1"),
                new TransactionRow("2026-03-02", "Gas", -30.0, "TRANSPORT", "acct-1", "txn-2")
        );
        when(transactionRepository.findAll()).thenReturn(rows);

        List<TransactionRow> result = transactionService.getTransactions(null, "FOOD", null);

        assertEquals(1, result.size());
        assertEquals("txn-1", result.get(0).plaidTransactionId());
    }

    @Test
    void getTransactions_filterByAccount() throws SheetsWrapperException {
        List<TransactionRow> rows = List.of(
                new TransactionRow("2026-03-01", "Coffee", -4.5, "FOOD", "acct-1", "txn-1"),
                new TransactionRow("2026-03-02", "Gas", -30.0, "TRANSPORT", "acct-2", "txn-2")
        );
        when(transactionRepository.findAll()).thenReturn(rows);

        List<TransactionRow> result = transactionService.getTransactions(null, null, "acct-2");

        assertEquals(1, result.size());
        assertEquals("txn-2", result.get(0).plaidTransactionId());
    }

    @Test
    void updateCategory_existingTransaction_returnsTrue() throws SheetsWrapperException {
        List<TransactionRow> rows = List.of(
                new TransactionRow("2026-03-01", "Coffee", -4.5, "FOOD", "acct-1", "txn-1")
        );
        when(transactionRepository.findAll()).thenReturn(rows);

        boolean result = transactionService.updateCategory("txn-1", "DINING");

        assertTrue(result);
        verify(transactionRepository).updateCategory(eq(2), argThat(row ->
                "DINING".equals(row.category()) && "txn-1".equals(row.plaidTransactionId())));
    }

    @Test
    void updateCategory_nonExistentTransaction_returnsFalse() throws SheetsWrapperException {
        when(transactionRepository.findAll()).thenReturn(List.of());

        boolean result = transactionService.updateCategory("txn-999", "DINING");

        assertFalse(result);
        verify(transactionRepository, never()).updateCategory(anyInt(), any());
    }
}
