package com.budgeter.service;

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
    @Mock private GoogleSheetsService sheetsService;
    @Mock private CredentialStore credentialStore;

    private SyncService syncService;

    @BeforeEach
    void setUp() {
        syncService = new SyncService(plaidService, sheetsService, credentialStore);
    }

    @Test
    void sync_appendsNewTransactionsToSheet() throws IOException {
        when(credentialStore.getAllAccessTokens())
                .thenReturn(Map.of("item-1", "access-token-1"));
        when(sheetsService.readRows("Transactions!F2:F"))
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

        verify(sheetsService).appendRows(eq("Transactions!A:F"), anyList());
    }

    @Test
    void sync_skipsAlreadySyncedTransactions() throws IOException {
        when(credentialStore.getAllAccessTokens())
                .thenReturn(Map.of("item-1", "access-token-1"));
        when(sheetsService.readRows("Transactions!F2:F"))
                .thenReturn(List.of(List.of("txn-1")));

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

        verify(sheetsService, never()).appendRows(eq("Transactions!A:F"), anyList());
    }
}
