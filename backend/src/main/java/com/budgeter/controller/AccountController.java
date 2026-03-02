package com.budgeter.controller;

import com.budgeter.model.AccountRow;
import com.internal.sheets.exception.SheetsWrapperException;
import com.internal.sheets.service.SheetsService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
@CrossOrigin(origins = "http://localhost:3000")
public class AccountController {

    private final SheetsService sheetsService;

    public AccountController(SheetsService sheetsService) {
        this.sheetsService = sheetsService;
    }

    @GetMapping
    public List<AccountRow> getAccounts() throws SheetsWrapperException {
        return sheetsService.readAll(AccountRow.class);
    }
}
