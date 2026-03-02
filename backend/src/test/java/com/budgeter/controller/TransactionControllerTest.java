package com.budgeter.controller;

import com.budgeter.model.TransactionRow;
import com.internal.sheets.service.SheetsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TransactionController.class)
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SheetsService sheetsService;

    @Test
    void getTransactions_returnsJsonArray() throws Exception {
        when(sheetsService.readAll(TransactionRow.class))
                .thenReturn(List.of(
                        new TransactionRow("2026-03-01", "Coffee", -4.5, "FOOD_AND_DRINK", "acct-1", "txn-1")
                ));

        mockMvc.perform(get("/api/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].date").value("2026-03-01"))
                .andExpect(jsonPath("$[0].description").value("Coffee"))
                .andExpect(jsonPath("$[0].amount").value(-4.5));
    }
}
