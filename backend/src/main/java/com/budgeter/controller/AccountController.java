package com.budgeter.controller;

import com.budgeter.service.GoogleSheetsService;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/accounts")
@CrossOrigin(origins = "http://localhost:3000")
public class AccountController {

    private final GoogleSheetsService sheetsService;

    public AccountController(GoogleSheetsService sheetsService) {
        this.sheetsService = sheetsService;
    }

    @GetMapping
    public List<Map<String, Object>> getAccounts() throws IOException {
        List<List<Object>> rows = sheetsService.readRows("Accounts!A2:F");

        return rows.stream()
                .map(row -> Map.<String, Object>of(
                        "accountId", row.size() > 0 ? row.get(0) : "",
                        "name", row.size() > 1 ? row.get(1) : "",
                        "type", row.size() > 2 ? row.get(2) : "",
                        "institution", row.size() > 3 ? row.get(3) : "",
                        "balance", row.size() > 4 ? row.get(4) : 0,
                        "lastSynced", row.size() > 5 ? row.get(5) : ""
                ))
                .toList();
    }
}
