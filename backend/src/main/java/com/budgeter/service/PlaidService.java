package com.budgeter.service;

import com.plaid.client.model.*;
import com.plaid.client.request.PlaidApi;
import org.springframework.stereotype.Service;
import retrofit2.Response;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@Service
public class PlaidService {

    private final PlaidApi plaidApi;
    private final CredentialStore credentialStore;

    public PlaidService(PlaidApi plaidApi, CredentialStore credentialStore) {
        this.plaidApi = plaidApi;
        this.credentialStore = credentialStore;
    }

    public String createLinkToken() throws IOException {
        LinkTokenCreateRequest request = new LinkTokenCreateRequest()
                .user(new LinkTokenCreateRequestUser().clientUserId("budgeter-user"))
                .clientName("Budgeter")
                .products(Arrays.asList(Products.TRANSACTIONS))
                .countryCodes(Arrays.asList(CountryCode.US))
                .language("en");

        Response<LinkTokenCreateResponse> response = plaidApi.linkTokenCreate(request).execute();
        if (!response.isSuccessful() || response.body() == null) {
            throw new IOException("Plaid linkTokenCreate failed: " + response.code());
        }
        return response.body().getLinkToken();
    }

    public void exchangePublicToken(String publicToken) throws IOException {
        ItemPublicTokenExchangeRequest request = new ItemPublicTokenExchangeRequest()
                .publicToken(publicToken);

        Response<ItemPublicTokenExchangeResponse> response =
                plaidApi.itemPublicTokenExchange(request).execute();
        if (!response.isSuccessful() || response.body() == null) {
            throw new IOException("Plaid publicTokenExchange failed: " + response.code());
        }

        ItemPublicTokenExchangeResponse body = response.body();
        credentialStore.saveAccessToken(body.getItemId(), body.getAccessToken());
    }

    public TransactionsSyncResponse syncTransactions(String accessToken, String cursor) throws IOException {
        TransactionsSyncRequest request = new TransactionsSyncRequest()
                .accessToken(accessToken)
                .count(100);
        if (cursor != null) {
            request.cursor(cursor);
        }

        Response<TransactionsSyncResponse> response = plaidApi.transactionsSync(request).execute();
        if (!response.isSuccessful() || response.body() == null) {
            throw new IOException("Plaid transactionsSync failed: " + response.code());
        }
        return response.body();
    }

    public List<AccountBase> getAccounts(String accessToken) throws IOException {
        AccountsBalanceGetRequest request = new AccountsBalanceGetRequest()
                .accessToken(accessToken);

        Response<AccountsGetResponse> response = plaidApi.accountsBalanceGet(request).execute();
        if (!response.isSuccessful() || response.body() == null) {
            throw new IOException("Plaid accountsBalanceGet failed: " + response.code());
        }
        return response.body().getAccounts();
    }
}
