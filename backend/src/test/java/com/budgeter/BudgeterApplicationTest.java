package com.budgeter;

import com.budgeter.service.GoogleSheetsService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
class BudgeterApplicationTest {

    @MockitoBean
    private GoogleSheetsService googleSheetsService;

    @Test
    void contextLoads() {
    }
}
