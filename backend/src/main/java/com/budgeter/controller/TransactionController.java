package com.budgeter.controller;

import com.budgeter.model.TransactionRow;
import com.internal.sheets.exception.SheetsWrapperException;
import com.internal.sheets.service.SheetsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/transactions")
@CrossOrigin(origins = "http://localhost:3000")
public class TransactionController {

    private final SheetsService sheetsService;

    public TransactionController(SheetsService sheetsService) {
        this.sheetsService = sheetsService;
    }

    @GetMapping
    public List<TransactionRow> getTransactions(
            @RequestParam(required = false) String month,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String account) throws SheetsWrapperException {

        List<TransactionRow> rows = sheetsService.readAll(TransactionRow.class);

        return rows.stream()
                .filter(t -> month == null || t.date().startsWith(month))
                .filter(t -> category == null || t.category().equals(category))
                .filter(t -> account == null || t.account().equals(account))
                .toList();
    }

    @PutMapping("/{transactionId}/category")
    public ResponseEntity<Void> updateCategory(@PathVariable String transactionId,
                               @RequestBody Map<String, String> body) throws SheetsWrapperException {
        String category = body.get("category");
        if (category == null) {
            return ResponseEntity.badRequest().build();
        }

        List<TransactionRow> rows = sheetsService.readAll(TransactionRow.class);

        for (int i = 0; i < rows.size(); i++) {
            TransactionRow t = rows.get(i);
            if (transactionId.equals(t.plaidTransactionId())) {
                int rowNum = i + 2; // +1 for 1-indexed, +1 for header row
                TransactionRow updated = new TransactionRow(
                        t.date(), t.description(), t.amount(),
                        category, t.account(), t.plaidTransactionId()
                );
                sheetsService.update(updated, rowNum);
                return ResponseEntity.ok().build();
            }
        }
        return ResponseEntity.notFound().build();
    }
}
