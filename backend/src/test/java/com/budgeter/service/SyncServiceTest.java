package com.budgeter.service;

import com.budgeter.model.TransactionRow;
import com.internal.sheets.exception.SheetsWrapperException;
import com.internal.sheets.service.SheetsService;
import com.plaid.client.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.time.LocalDate;
import java.util.*;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SyncServiceTest {

    @Mock private PlaidService plaidService;
    @Mock private SheetsService sheetsService;
    @Mock private CredentialStore credentialStore;

    private SyncService syncService;

    @BeforeEach
    void setUp() {
        syncService = new SyncService(plaidService, sheetsService, credentialStore);
    }

    @Test
    void sync_appendsNewTransactionsToSheet() throws IOException, SheetsWrapperException {
        when(credentialStore.getAllAccessTokens())
                .thenReturn(Map.of("item-1", "access-token-1"));
        when(sheetsService.readAll(TransactionRow.class))
                .thenReturn(Collections.emptyList());

        com.plaid.client.model.Transaction plaidTxn = new com.plaid.client.model.Transaction()
                .transactionId("txn-1")
                .name("Coffee Shop")
                .amount(-4.50)
                .date(LocalDate.of(2026, 3, 1))
                .personalFinanceCategory(new PersonalFinanceCategory()
                        .primary("FOOD_AND_DRINK"));

        TransactionsSyncResponse syncResponse = new TransactionsSyncResponse()
                .added(List.of(plaidTxn))
                .modified(List.of())
                .removed(List.of())
                .hasMore(false)
                .nextCursor("cursor-1");

        when(plaidService.syncTransactions("access-token-1", null))
                .thenReturn(syncResponse);

        AccountBase account = new AccountBase()
                .accountId("acct-1")
                .name("Checking")
                .type(AccountType.DEPOSITORY)
                .balances(new AccountBalance().current(1500.0));

        when(plaidService.getAccounts("access-token-1"))
                .thenReturn(List.of(account));

        syncService.syncAll();

        verify(sheetsService, atLeastOnce()).appendAll(anyList());
    }

    @Test
    void sync_skipsAlreadySyncedTransactions() throws IOException, SheetsWrapperException {
        when(credentialStore.getAllAccessTokens())
                .thenReturn(Map.of("item-1", "access-token-1"));
        when(sheetsService.readAll(TransactionRow.class))
                .thenReturn(List.of(new TransactionRow("2026-03-01", "Coffee", -4.5, "FOOD", "acct-1", "txn-1")));

        com.plaid.client.model.Transaction plaidTxn = new com.plaid.client.model.Transaction()
                .transactionId("txn-1")
                .name("Coffee Shop")
                .amount(-4.50)
                .date(LocalDate.of(2026, 3, 1));

        TransactionsSyncResponse syncResponse = new TransactionsSyncResponse()
                .added(List.of(plaidTxn))
                .modified(List.of())
                .removed(List.of())
                .hasMore(false)
                .nextCursor("cursor-1");

        when(plaidService.syncTransactions("access-token-1", null))
                .thenReturn(syncResponse);
        when(plaidService.getAccounts("access-token-1"))
                .thenReturn(List.of());

        syncService.syncAll();

        // appendAll should only be called for accounts (empty list), not for transactions
        verify(sheetsService, never()).appendAll(argThat(list ->
                !list.isEmpty() && list.get(0) instanceof TransactionRow));
    }
}
