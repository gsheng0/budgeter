package com.budgeter.config;

import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.sheets.v4.SheetsScopes;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.UserCredentials;
import com.internal.sheets.service.SheetsService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.security.GeneralSecurityException;
import java.util.List;

@Configuration
public class GoogleSheetsConfig {

    @Value("${budgeter.google.credentials-path}")
    private String credentialsPath;

    @Value("${budgeter.google.spreadsheet-id}")
    private String spreadsheetId;

    @Value("${budgeter.google.tokens-dir}")
    private String tokensDir;

    @Value("${budgeter.google.oauth-port}")
    private int oauthPort;

    @Bean
    public SheetsService sheetsService() throws IOException, GeneralSecurityException {
        var transport = GoogleNetHttpTransport.newTrustedTransport();
        var jsonFactory = GsonFactory.getDefaultInstance();

        GoogleClientSecrets clientSecrets;
        try (var in = new FileInputStream(credentialsPath)) {
            clientSecrets = GoogleClientSecrets.load(jsonFactory, new InputStreamReader(in));
        }

        var flow = new GoogleAuthorizationCodeFlow.Builder(
                transport, jsonFactory, clientSecrets, List.of(SheetsScopes.SPREADSHEETS))
                .setDataStoreFactory(new FileDataStoreFactory(new java.io.File(tokensDir)))
                .setAccessType("offline")
                .build();

        var receiver = new LocalServerReceiver.Builder().setPort(oauthPort).build();
        Credential credential = new AuthorizationCodeInstalledApp(flow, receiver).authorize("user");

        // Bridge from OAuth Credential to google-auth UserCredentials
        var details = clientSecrets.getInstalled();
        var userCredentials = UserCredentials.newBuilder()
                .setClientId(details.getClientId())
                .setClientSecret(details.getClientSecret())
                .setRefreshToken(credential.getRefreshToken())
                .setAccessToken(new AccessToken(credential.getAccessToken(), null))
                .build();

        return SheetsService.builder()
                .credentials(userCredentials)
                .spreadsheetId(spreadsheetId)
                .headerRow(true)
                .build();
    }
}
