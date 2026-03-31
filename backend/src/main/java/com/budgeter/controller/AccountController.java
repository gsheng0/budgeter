package com.budgeter.controller;

import com.budgeter.model.AccountRow;
import com.budgeter.service.AccountService;
import com.internal.sheets.exception.SheetsWrapperException;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
@CrossOrigin(origins = "http://localhost:3000")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    public List<AccountRow> getAccounts() throws SheetsWrapperException {
        return accountService.getAccounts();
    }
}
