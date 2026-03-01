package com.budgeter.service;

import com.plaid.client.model.*;
import com.plaid.client.request.PlaidApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import retrofit2.Call;
import retrofit2.Response;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlaidServiceTest {

    @Mock private PlaidApi plaidApi;
    @Mock private CredentialStore credentialStore;

    private PlaidService plaidService;

    @BeforeEach
    void setUp() {
        plaidService = new PlaidService(plaidApi, credentialStore);
    }

    @Test
    void createLinkToken_returnsToken() throws IOException {
        LinkTokenCreateResponse mockResponse = new LinkTokenCreateResponse()
                .linkToken("link-sandbox-test-token");
        @SuppressWarnings("unchecked")
        Call<LinkTokenCreateResponse> call = mock(Call.class);
        when(call.execute()).thenReturn(Response.success(mockResponse));
        when(plaidApi.linkTokenCreate(any())).thenReturn(call);

        String token = plaidService.createLinkToken();
        assertEquals("link-sandbox-test-token", token);
    }

    @Test
    void exchangePublicToken_savesAccessToken() throws IOException {
        ItemPublicTokenExchangeResponse mockResponse = new ItemPublicTokenExchangeResponse()
                .accessToken("access-sandbox-token")
                .itemId("item-123");
        @SuppressWarnings("unchecked")
        Call<ItemPublicTokenExchangeResponse> call = mock(Call.class);
        when(call.execute()).thenReturn(Response.success(mockResponse));
        when(plaidApi.itemPublicTokenExchange(any())).thenReturn(call);

        plaidService.exchangePublicToken("public-sandbox-token");
        verify(credentialStore).saveAccessToken("item-123", "access-sandbox-token");
    }
}
