package com.budgeter.controller;

import com.budgeter.service.PlaidService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PlaidController.class)
class PlaidControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PlaidService plaidService;

    @Test
    void createLinkToken_returnsToken() throws Exception {
        when(plaidService.createLinkToken()).thenReturn("link-sandbox-token");

        mockMvc.perform(post("/api/plaid/link-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.linkToken").value("link-sandbox-token"));
    }

    @Test
    void exchangeToken_callsService() throws Exception {
        mockMvc.perform(post("/api/plaid/exchange")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"publicToken\": \"public-sandbox-token\"}"))
                .andExpect(status().isOk());

        verify(plaidService).exchangePublicToken("public-sandbox-token");
    }

    @Test
    void exchangeToken_returnsBadRequestWhenMissingToken() throws Exception {
        mockMvc.perform(post("/api/plaid/exchange")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }
}
