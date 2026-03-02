package com.budgeter.service;

import com.budgeter.model.AccountRow;
import com.budgeter.model.TransactionRow;
import com.internal.sheets.exception.SheetsWrapperException;
import com.internal.sheets.service.SheetsService;
import com.plaid.client.model.*;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SyncService {

    private final PlaidService plaidService;
    private final SheetsService sheetsService;
    private final CredentialStore credentialStore;

    public SyncService(PlaidService plaidService,
                       SheetsService sheetsService,
                       CredentialStore credentialStore) {
        this.plaidService = plaidService;
        this.sheetsService = sheetsService;
        this.credentialStore = credentialStore;
    }

    public void syncAll() throws IOException, SheetsWrapperException {
        Set<String> existingTxnIds = getExistingTransactionIds();
        List<AccountRow> allAccountRows = new ArrayList<>();

        for (var entry : credentialStore.getAllAccessTokens().entrySet()) {
            String accessToken = entry.getValue();
            syncTransactions(accessToken, existingTxnIds);
            allAccountRows.addAll(buildAccountRows(accessToken));
        }

        // TODO: accounts are appended each sync, creating duplicates — consider clearing the tab first
        if (!allAccountRows.isEmpty()) {
            sheetsService.appendAll(allAccountRows);
        }
    }

    private Set<String> getExistingTransactionIds() throws SheetsWrapperException {
        List<TransactionRow> rows = sheetsService.readAll(TransactionRow.class);
        return rows.stream()
                .map(TransactionRow::plaidTransactionId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    private void syncTransactions(String accessToken, Set<String> existingIds)
            throws IOException, SheetsWrapperException {
        String cursor = null;
        boolean hasMore = true;

        while (hasMore) {
            TransactionsSyncResponse response = plaidService.syncTransactions(accessToken, cursor);

            List<TransactionRow> newRows = response.getAdded().stream()
                    .filter(t -> !existingIds.contains(t.getTransactionId()))
                    .map(this::toTransactionRow)
                    .toList();

            if (!newRows.isEmpty()) {
                sheetsService.appendAll(newRows);
                newRows.forEach(r -> existingIds.add(r.plaidTransactionId()));
            }

            hasMore = response.getHasMore();
            cursor = response.getNextCursor();
        }
    }

    private TransactionRow toTransactionRow(com.plaid.client.model.Transaction t) {
        String category = "";
        if (t.getPersonalFinanceCategory() != null) {
            category = t.getPersonalFinanceCategory().getPrimary();
        }
        // TODO: handle modified and removed transactions from Plaid sync response
        return new TransactionRow(
                t.getDate().toString(),
                t.getName() != null ? t.getName() : "",
                t.getAmount(),
                category,
                t.getAccountId() != null ? t.getAccountId() : "",
                t.getTransactionId()
        );
    }

    private List<AccountRow> buildAccountRows(String accessToken) throws IOException {
        List<AccountBase> accounts = plaidService.getAccounts(accessToken);
        String now = Instant.now().toString();

        return accounts.stream()
                .map(a -> new AccountRow(
                        a.getAccountId(),
                        a.getName(),
                        a.getType().toString(),
                        "",
                        a.getBalances().getCurrent() != null ? a.getBalances().getCurrent() : 0.0,
                        now
                ))
                .toList();
    }
}
