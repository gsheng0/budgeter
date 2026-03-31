package com.budgeter.service;

import com.budgeter.model.TransactionRow;
import com.budgeter.repository.TransactionRepository;
import com.internal.sheets.exception.SheetsWrapperException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;

    public TransactionService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    public List<TransactionRow> getTransactions(String month, String category, String account)
            throws SheetsWrapperException {
        List<TransactionRow> rows = transactionRepository.findAll();

        return rows.stream()
                .filter(t -> month == null || t.date().startsWith(month))
                .filter(t -> category == null || t.category().equals(category))
                .filter(t -> account == null || t.account().equals(account))
                .toList();
    }

    public boolean updateCategory(String transactionId, String category) throws SheetsWrapperException {
        List<TransactionRow> rows = transactionRepository.findAll();

        for (int i = 0; i < rows.size(); i++) {
            TransactionRow t = rows.get(i);
            if (transactionId.equals(t.plaidTransactionId())) {
                int rowNum = i + 2; // +1 for 1-indexed, +1 for header row
                TransactionRow updated = new TransactionRow(
                        t.date(), t.description(), t.amount(),
                        category, t.account(), t.plaidTransactionId()
                );
                transactionRepository.updateCategory(rowNum, updated);
                return true;
            }
        }
        return false;
    }
}
