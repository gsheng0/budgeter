package com.budgeter.controller;

import com.budgeter.model.TransactionRow;
import com.budgeter.service.TransactionService;
import com.internal.sheets.exception.SheetsWrapperException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/transactions")
@CrossOrigin(origins = "http://localhost:3000")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @GetMapping
    public List<TransactionRow> getTransactions(
            @RequestParam(required = false) String month,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String account) throws SheetsWrapperException {

        return transactionService.getTransactions(month, category, account);
    }

    @PutMapping("/{transactionId}/category")
    public ResponseEntity<Void> updateCategory(@PathVariable String transactionId,
                               @RequestBody Map<String, String> body) throws SheetsWrapperException {
        String category = body.get("category");
        if (category == null) {
            return ResponseEntity.badRequest().build();
        }

        boolean found = transactionService.updateCategory(transactionId, category);
        return found ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }
}
