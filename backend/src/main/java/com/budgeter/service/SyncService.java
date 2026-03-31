package com.budgeter.service;

import com.budgeter.model.AccountRow;
import com.budgeter.model.TransactionRow;
import com.budgeter.repository.AccountRepository;
import com.budgeter.repository.TransactionRepository;
import com.internal.sheets.exception.SheetsWrapperException;
import com.plaid.client.model.*;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.Instant;
import java.util.*;

@Service
public class SyncService {

    private final PlaidService plaidService;
    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final CredentialStore credentialStore;

    public SyncService(PlaidService plaidService,
                       TransactionRepository transactionRepository,
                       AccountRepository accountRepository,
                       CredentialStore credentialStore) {
        this.plaidService = plaidService;
        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
        this.credentialStore = credentialStore;
    }

    public void syncAll() throws IOException, SheetsWrapperException {
        Set<String> existingTxnIds = transactionRepository.findAllTransactionIds();
        List<AccountRow> allAccountRows = new ArrayList<>();

        for (var entry : credentialStore.getAllAccessTokens().entrySet()) {
            String accessToken = entry.getValue();
            syncTransactions(accessToken, existingTxnIds);
            allAccountRows.addAll(buildAccountRows(accessToken));
        }

        // TODO: accounts are appended each sync, creating duplicates — consider clearing the tab first
        if (!allAccountRows.isEmpty()) {
            accountRepository.saveAll(allAccountRows);
        }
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
                transactionRepository.saveAll(newRows);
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
