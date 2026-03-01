package com.budgeter.config;

import com.plaid.client.ApiClient;
import com.plaid.client.request.PlaidApi;
import com.budgeter.service.CredentialStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;

@Configuration
public class PlaidConfig {

    @Value("${budgeter.plaid.environment:sandbox}")
    private String environment;

    @Bean
    public PlaidApi plaidApi(CredentialStore credentialStore) {
        HashMap<String, String> apiKeys = new HashMap<>();
        apiKeys.put("clientId", credentialStore.getClientId());
        apiKeys.put("secret", credentialStore.getSecret());

        ApiClient apiClient = new ApiClient(apiKeys);
        apiClient.setPlaidAdapter(mapEnvironment(environment));
        return apiClient.createService(PlaidApi.class);
    }

    private String mapEnvironment(String env) {
        return switch (env) {
            case "development" -> "https://development.plaid.com";
            case "production" -> ApiClient.Production;
            default -> ApiClient.Sandbox;
        };
    }
}
