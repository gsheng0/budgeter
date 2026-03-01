package com.budgeter.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CredentialStoreTest {

    @TempDir Path tempDir;
    private Path credFile;
    private CredentialStore store;

    @BeforeEach
    void setUp() throws IOException {
        credFile = tempDir.resolve("plaid-credentials.json");
        String json = """
                {
                  "clientId": "test-client-id",
                  "secret": "test-secret",
                  "accessTokens": {}
                }
                """;
        Files.writeString(credFile, json);
        store = new CredentialStore(credFile.toString(), new ObjectMapper());
    }

    @Test
    void readsClientCredentials() {
        assertEquals("test-client-id", store.getClientId());
        assertEquals("test-secret", store.getSecret());
    }

    @Test
    void storesAndRetrievesAccessToken() throws IOException {
        store.saveAccessToken("item-1", "access-token-1");
        assertEquals("access-token-1", store.getAccessToken("item-1"));
        CredentialStore reloaded = new CredentialStore(credFile.toString(), new ObjectMapper());
        assertEquals("access-token-1", reloaded.getAccessToken("item-1"));
    }

    @Test
    void returnsAllAccessTokens() throws IOException {
        store.saveAccessToken("item-1", "token-1");
        store.saveAccessToken("item-2", "token-2");
        assertEquals(2, store.getAllAccessTokens().size());
    }
}
