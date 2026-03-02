package com.budgeter.controller;

import com.budgeter.service.GoogleSheetsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/transactions")
@CrossOrigin(origins = "http://localhost:3000")
public class TransactionController {

    private final GoogleSheetsService sheetsService;

    public TransactionController(GoogleSheetsService sheetsService) {
        this.sheetsService = sheetsService;
    }

    @GetMapping
    public List<Map<String, Object>> getTransactions(
            @RequestParam(required = false) String month,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String account) throws IOException {

        List<List<Object>> rows = sheetsService.readRows("Transactions!A2:F");

        return rows.stream()
                .map(row -> Map.<String, Object>of(
                        "date", row.size() > 0 ? row.get(0) : "",
                        "description", row.size() > 1 ? row.get(1) : "",
                        "amount", row.size() > 2 ? row.get(2) : 0,
                        "category", row.size() > 3 ? row.get(3) : "",
                        "account", row.size() > 4 ? row.get(4) : "",
                        "plaidTransactionId", row.size() > 5 ? row.get(5) : ""
                ))
                .filter(t -> month == null || t.get("date").toString().startsWith(month))
                .filter(t -> category == null || t.get("category").toString().equals(category))
                .filter(t -> account == null || t.get("account").toString().equals(account))
                .toList();
    }

    @PutMapping("/{transactionId}/category")
    public ResponseEntity<Void> updateCategory(@PathVariable String transactionId,
                               @RequestBody Map<String, String> body) throws IOException {
        String category = body.get("category");
        if (category == null) {
            return ResponseEntity.badRequest().build();
        }

        List<List<Object>> rows = sheetsService.readRows("Transactions!A2:F");

        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).size() > 5 && rows.get(i).get(5).toString().equals(transactionId)) {
                int rowNum = i + 2;
                sheetsService.updateRows("Transactions!D" + rowNum,
                        List.of(List.of(category)));
                return ResponseEntity.ok().build();
            }
        }
        return ResponseEntity.notFound().build();
    }
}
