package com.budgeter.service;

import com.plaid.client.model.*;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SyncService {

    private final PlaidService plaidService;
    private final GoogleSheetsService sheetsService;
    private final CredentialStore credentialStore;

    public SyncService(PlaidService plaidService,
                       GoogleSheetsService sheetsService,
                       CredentialStore credentialStore) {
        this.plaidService = plaidService;
        this.sheetsService = sheetsService;
        this.credentialStore = credentialStore;
    }

    public void syncAll() throws IOException {
        Set<String> existingTxnIds = getExistingTransactionIds();
        List<List<Object>> allAccountRows = new ArrayList<>();

        for (var entry : credentialStore.getAllAccessTokens().entrySet()) {
            String accessToken = entry.getValue();
            syncTransactions(accessToken, existingTxnIds);
            allAccountRows.addAll(buildAccountRows(accessToken));
        }

        writeAccounts(allAccountRows);
    }

    private Set<String> getExistingTransactionIds() throws IOException {
        List<List<Object>> rows = sheetsService.readRows("Transactions!F2:F");
        return rows.stream()
                .filter(r -> !r.isEmpty())
                .map(r -> r.get(0).toString())
                .collect(Collectors.toSet());
    }

    private void syncTransactions(String accessToken, Set<String> existingIds) throws IOException {
        String cursor = null;
        boolean hasMore = true;

        while (hasMore) {
            TransactionsSyncResponse response = plaidService.syncTransactions(accessToken, cursor);

            List<List<Object>> newRows = response.getAdded().stream()
                    .filter(t -> !existingIds.contains(t.getTransactionId()))
                    .map(this::transactionToRow)
                    .toList();

            if (!newRows.isEmpty()) {
                sheetsService.appendRows("Transactions!A:F", newRows);
                newRows.forEach(row -> existingIds.add(row.get(5).toString()));
            }

            hasMore = response.getHasMore();
            cursor = response.getNextCursor();
        }
    }

    private List<Object> transactionToRow(com.plaid.client.model.Transaction t) {
        String category = "";
        if (t.getPersonalFinanceCategory() != null) {
            category = t.getPersonalFinanceCategory().getPrimary();
        }
        // TODO: handle modified and removed transactions from Plaid sync response
        return List.of(
                t.getDate().toString(),
                t.getName() != null ? t.getName() : "",
                t.getAmount(),
                category,
                t.getAccountId() != null ? t.getAccountId() : "",
                t.getTransactionId()
        );
    }

    private List<List<Object>> buildAccountRows(String accessToken) throws IOException {
        List<AccountBase> accounts = plaidService.getAccounts(accessToken);
        String now = Instant.now().toString();

        return accounts.stream()
                .map(a -> List.<Object>of(
                        a.getAccountId(),
                        a.getName(),
                        a.getType().toString(),
                        "",
                        a.getBalances().getCurrent() != null ? a.getBalances().getCurrent() : 0.0,
                        now
                ))
                .toList();
    }

    private void writeAccounts(List<List<Object>> accountRows) throws IOException {
        if (!accountRows.isEmpty()) {
            List<List<Object>> allRows = new ArrayList<>();
            allRows.add(List.of("account_id", "name", "type", "institution", "balance", "last_synced"));
            allRows.addAll(accountRows);
            sheetsService.updateRows("Accounts!A1", allRows);
        }
    }
}
