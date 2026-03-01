package com.budgeter;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class BudgeterApplicationTest {
    @Test
    void mainClassExists() {
        assertDoesNotThrow(() -> Class.forName("com.budgeter.BudgeterApplication"));
    }
}
