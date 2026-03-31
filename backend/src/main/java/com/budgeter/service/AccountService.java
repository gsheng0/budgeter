package com.budgeter.service;

import com.budgeter.model.AccountRow;
import com.budgeter.repository.AccountRepository;
import com.internal.sheets.exception.SheetsWrapperException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AccountService {

    private final AccountRepository accountRepository;

    public AccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    public List<AccountRow> getAccounts() throws SheetsWrapperException {
        return accountRepository.findAll();
    }
}
