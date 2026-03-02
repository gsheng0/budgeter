package com.budgeter.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.api.services.sheets.v4.SheetsScopes;
import com.internal.sheets.service.SheetsService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.List;

@Configuration
public class GoogleSheetsConfig {

    @Value("${budgeter.google.credentials-path}")
    private String credentialsPath;

    @Value("${budgeter.google.spreadsheet-id}")
    private String spreadsheetId;

    @Bean
    public SheetsService sheetsService() throws IOException {
        GoogleCredentials credentials = GoogleCredentials
                .fromStream(new FileInputStream(credentialsPath))
                .createScoped(List.of(SheetsScopes.SPREADSHEETS));

        return SheetsService.builder()
                .credentials(credentials)
                .spreadsheetId(spreadsheetId)
                .headerRow(true)
                .build();
    }
}
