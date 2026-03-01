package com.budgeter.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@Component
public class CredentialStore {

    private final String filePath;
    private final ObjectMapper objectMapper;
    private final PlaidCredentials credentials;

    public CredentialStore(@Value("${budgeter.plaid.credentials-path}") String filePath,
                           ObjectMapper objectMapper) throws IOException {
        this.filePath = filePath;
        this.objectMapper = objectMapper;
        this.credentials = objectMapper.readValue(new File(filePath), PlaidCredentials.class);
    }

    public String getClientId() { return credentials.clientId; }
    public String getSecret() { return credentials.secret; }
    public String getAccessToken(String itemId) { return credentials.accessTokens.get(itemId); }
    public Map<String, String> getAllAccessTokens() { return Map.copyOf(credentials.accessTokens); }

    public synchronized void saveAccessToken(String itemId, String accessToken) throws IOException {
        credentials.accessTokens.put(itemId, accessToken);
        objectMapper.writerWithDefaultPrettyPrinter()
                .writeValue(new File(filePath), credentials);
    }

    static class PlaidCredentials {
        @JsonProperty("clientId") String clientId;
        @JsonProperty("secret") String secret;
        @JsonProperty("accessTokens") Map<String, String> accessTokens = new HashMap<>();
    }
}
