# Budgeter Implementation Plan

> **For Claude:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Build a personal finance web app that syncs bank transactions via Plaid, stores data in Google Sheets, and displays a financial dashboard.

**Architecture:** Spring Boot 3.x backend (Java 21, Gradle) serves a REST API that reads/writes Google Sheets and connects to Plaid for bank sync. React 18 frontend (Vite, TypeScript) consumes the API and renders a dashboard with charts.

**Tech Stack:** Spring Boot 3.x, Java 21, Gradle, Google Sheets API v4, Plaid Java SDK, React 18, Vite, TypeScript, React Router, Recharts, react-plaid-link, Tailwind CSS

---

## Task 1: Backend Project Scaffold

**Files:**
- Create: `backend/build.gradle`
- Create: `backend/settings.gradle`
- Create: `backend/src/main/java/com/budgeter/BudgeterApplication.java`
- Create: `backend/src/main/resources/application.yml`
- Create: `backend/src/test/java/com/budgeter/BudgeterApplicationTest.java`

**Step 1: Create Gradle wrapper and build file**

```bash
cd backend && gradle init --type basic --dsl groovy
```

Then replace `build.gradle` with:

```groovy
plugins {
    id 'java'
    id 'org.springframework.boot' version '3.4.3'
    id 'io.spring.dependency-management' version '1.1.7'
}

group = 'com.budgeter'
version = '0.0.1-SNAPSHOT'

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation 'org.springframework.boot:spring-boot-starter-web'

    // Google Sheets API
    implementation 'com.google.apis:google-api-services-sheets:v4-rev20251110-2.0.0'
    implementation 'com.google.auth:google-auth-library-oauth2-http:1.43.0'
    implementation 'com.google.api-client:google-api-client:2.8.0'
    implementation 'com.google.http-client:google-http-client-jackson2:1.43.0'

    // Plaid SDK
    implementation 'com.plaid:plaid-java:38.2.0'

    // Jackson for JSON
    implementation 'com.fasterxml.jackson.core:jackson-databind'

    testImplementation 'org.springframework.boot:spring-boot-starter-test'
}

tasks.named('test') {
    useJUnitPlatform()
}
```

**Step 2: Create `settings.gradle`**

```groovy
rootProject.name = 'budgeter'
```

**Step 3: Create main application class**

```java
// backend/src/main/java/com/budgeter/BudgeterApplication.java
package com.budgeter;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BudgeterApplication {
    public static void main(String[] args) {
        SpringApplication.run(BudgeterApplication.class, args);
    }
}
```

**Step 4: Create `application.yml`**

```yaml
# backend/src/main/resources/application.yml
server:
  port: 8080

budgeter:
  google:
    spreadsheet-id: ${BUDGETER_SPREADSHEET_ID:your-spreadsheet-id-here}
    credentials-path: ${HOME}/.budgeter/google-credentials.json
  plaid:
    environment: sandbox
    credentials-path: ${HOME}/.budgeter/plaid-credentials.json
```

**Step 5: Write smoke test**

```java
// backend/src/test/java/com/budgeter/BudgeterApplicationTest.java
package com.budgeter;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class BudgeterApplicationTest {
    @Test
    void contextLoads() {
    }
}
```

**Step 6: Run test to verify project builds**

Run: `cd backend && ./gradlew test`
Expected: BUILD SUCCESSFUL

**Step 7: Commit**

```bash
git add backend/ .gitignore
git commit -m "feat: scaffold Spring Boot backend with Gradle"
```

---

## Task 2: Google Sheets Service

**Files:**
- Create: `backend/src/main/java/com/budgeter/config/GoogleSheetsConfig.java`
- Create: `backend/src/main/java/com/budgeter/service/GoogleSheetsService.java`
- Create: `backend/src/test/java/com/budgeter/service/GoogleSheetsServiceTest.java`

**Step 1: Write failing test for GoogleSheetsService**

```java
// backend/src/test/java/com/budgeter/service/GoogleSheetsServiceTest.java
package com.budgeter.service;

import com.google.api.services.sheets.v4.Sheets;
import com.google.api.services.sheets.v4.model.ValueRange;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GoogleSheetsServiceTest {

    @Mock
    private Sheets sheetsClient;
    @Mock
    private Sheets.Spreadsheets spreadsheets;
    @Mock
    private Sheets.Spreadsheets.Values values;
    @Mock
    private Sheets.Spreadsheets.Values.Get getRequest;
    @Mock
    private Sheets.Spreadsheets.Values.Append appendRequest;
    @Mock
    private Sheets.Spreadsheets.Values.Update updateRequest;

    private GoogleSheetsService service;
    private static final String SPREADSHEET_ID = "test-sheet-id";

    @BeforeEach
    void setUp() {
        service = new GoogleSheetsService(sheetsClient, SPREADSHEET_ID);
    }

    @Test
    void readRows_returnsDataFromSheet() throws IOException {
        ValueRange valueRange = new ValueRange()
                .setValues(Arrays.asList(
                        Arrays.asList("2026-03-01", "Coffee", "5.00", "Food", "Checking", "txn_1")
                ));

        when(sheetsClient.spreadsheets()).thenReturn(spreadsheets);
        when(spreadsheets.values()).thenReturn(values);
        when(values.get(eq(SPREADSHEET_ID), eq("Transactions!A2:F"))).thenReturn(getRequest);
        when(getRequest.execute()).thenReturn(valueRange);

        List<List<Object>> rows = service.readRows("Transactions!A2:F");

        assertEquals(1, rows.size());
        assertEquals("Coffee", rows.get(0).get(1));
    }

    @Test
    void appendRows_writesDataToSheet() throws IOException {
        when(sheetsClient.spreadsheets()).thenReturn(spreadsheets);
        when(spreadsheets.values()).thenReturn(values);
        when(values.append(eq(SPREADSHEET_ID), eq("Transactions!A:F"), any(ValueRange.class)))
                .thenReturn(appendRequest);
        when(appendRequest.setValueInputOption("RAW")).thenReturn(appendRequest);
        when(appendRequest.setInsertDataOption("INSERT_ROWS")).thenReturn(appendRequest);
        when(appendRequest.execute()).thenReturn(null);

        List<List<Object>> newRows = Arrays.asList(
                Arrays.asList("2026-03-01", "Coffee", "5.00", "Food", "Checking", "txn_1")
        );

        assertDoesNotThrow(() -> service.appendRows("Transactions!A:F", newRows));
    }

    @Test
    void updateRows_updatesSpecificRange() throws IOException {
        when(sheetsClient.spreadsheets()).thenReturn(spreadsheets);
        when(spreadsheets.values()).thenReturn(values);
        when(values.update(eq(SPREADSHEET_ID), eq("Transactions!D5"), any(ValueRange.class)))
                .thenReturn(updateRequest);
        when(updateRequest.setValueInputOption("RAW")).thenReturn(updateRequest);
        when(updateRequest.execute()).thenReturn(null);

        List<List<Object>> updated = Arrays.asList(Arrays.asList("NewCategory"));

        assertDoesNotThrow(() -> service.updateRows("Transactions!D5", updated));
    }
}
```

**Step 2: Run test to verify it fails**

Run: `cd backend && ./gradlew test --tests GoogleSheetsServiceTest`
Expected: FAIL — class not found

**Step 3: Create GoogleSheetsConfig**

```java
// backend/src/main/java/com/budgeter/config/GoogleSheetsConfig.java
package com.budgeter.config;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.sheets.v4.Sheets;
import com.google.api.services.sheets.v4.SheetsScopes;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.GoogleCredentials;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.FileInputStream;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.List;

@Configuration
public class GoogleSheetsConfig {

    @Value("${budgeter.google.credentials-path}")
    private String credentialsPath;

    @Bean
    public Sheets sheetsClient() throws IOException, GeneralSecurityException {
        GoogleCredentials credentials = GoogleCredentials
                .fromStream(new FileInputStream(credentialsPath))
                .createScoped(List.of(SheetsScopes.SPREADSHEETS));

        return new Sheets.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(),
                new HttpCredentialsAdapter(credentials))
                .setApplicationName("Budgeter")
                .build();
    }
}
```

**Step 4: Create GoogleSheetsService**

```java
// backend/src/main/java/com/budgeter/service/GoogleSheetsService.java
package com.budgeter.service;

import com.google.api.services.sheets.v4.Sheets;
import com.google.api.services.sheets.v4.model.ValueRange;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

@Service
public class GoogleSheetsService {

    private final Sheets sheetsClient;
    private final String spreadsheetId;

    public GoogleSheetsService(Sheets sheetsClient,
                               @Value("${budgeter.google.spreadsheet-id}") String spreadsheetId) {
        this.sheetsClient = sheetsClient;
        this.spreadsheetId = spreadsheetId;
    }

    public List<List<Object>> readRows(String range) throws IOException {
        ValueRange response = sheetsClient.spreadsheets().values()
                .get(spreadsheetId, range)
                .execute();
        List<List<Object>> values = response.getValues();
        return values != null ? values : Collections.emptyList();
    }

    public void appendRows(String range, List<List<Object>> rows) throws IOException {
        ValueRange body = new ValueRange().setValues(rows);
        sheetsClient.spreadsheets().values()
                .append(spreadsheetId, range, body)
                .setValueInputOption("RAW")
                .setInsertDataOption("INSERT_ROWS")
                .execute();
    }

    public void updateRows(String range, List<List<Object>> rows) throws IOException {
        ValueRange body = new ValueRange().setValues(rows);
        sheetsClient.spreadsheets().values()
                .update(spreadsheetId, range, body)
                .setValueInputOption("RAW")
                .execute();
    }
}
```

**Step 5: Run test to verify it passes**

Run: `cd backend && ./gradlew test --tests GoogleSheetsServiceTest`
Expected: PASS

**Step 6: Commit**

```bash
git add backend/src/
git commit -m "feat: add Google Sheets service with read, append, update"
```

---

## Task 3: Sheet Initialization (auto-create tabs on startup)

**Files:**
- Create: `backend/src/main/java/com/budgeter/service/SheetInitializer.java`
- Create: `backend/src/test/java/com/budgeter/service/SheetInitializerTest.java`

**Step 1: Write failing test**

```java
// backend/src/test/java/com/budgeter/service/SheetInitializerTest.java
package com.budgeter.service;

import com.google.api.services.sheets.v4.Sheets;
import com.google.api.services.sheets.v4.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SheetInitializerTest {

    @Mock
    private Sheets sheetsClient;
    @Mock
    private Sheets.Spreadsheets spreadsheets;
    @Mock
    private Sheets.Spreadsheets.Get getSpreadsheet;
    @Mock
    private Sheets.Spreadsheets.BatchUpdate batchUpdate;

    private SheetInitializer initializer;
    private static final String SPREADSHEET_ID = "test-sheet-id";

    @BeforeEach
    void setUp() {
        initializer = new SheetInitializer(sheetsClient, SPREADSHEET_ID);
    }

    @Test
    void createsTabsWhenMissing() throws IOException {
        Spreadsheet spreadsheet = new Spreadsheet()
                .setSheets(List.of()); // No existing tabs

        when(sheetsClient.spreadsheets()).thenReturn(spreadsheets);
        when(spreadsheets.get(SPREADSHEET_ID)).thenReturn(getSpreadsheet);
        when(getSpreadsheet.execute()).thenReturn(spreadsheet);
        when(spreadsheets.batchUpdate(eq(SPREADSHEET_ID), any())).thenReturn(batchUpdate);
        when(batchUpdate.execute()).thenReturn(null);

        initializer.initialize();

        ArgumentCaptor<BatchUpdateSpreadsheetRequest> captor =
                ArgumentCaptor.forClass(BatchUpdateSpreadsheetRequest.class);
        verify(spreadsheets).batchUpdate(eq(SPREADSHEET_ID), captor.capture());

        List<Request> requests = captor.getValue().getRequests();
        assertEquals(3, requests.size()); // Transactions, Accounts, Categories
    }

    @Test
    void skipsExistingTabs() throws IOException {
        Spreadsheet spreadsheet = new Spreadsheet()
                .setSheets(List.of(
                        new Sheet().setProperties(new SheetProperties().setTitle("Transactions")),
                        new Sheet().setProperties(new SheetProperties().setTitle("Accounts")),
                        new Sheet().setProperties(new SheetProperties().setTitle("Categories"))
                ));

        when(sheetsClient.spreadsheets()).thenReturn(spreadsheets);
        when(spreadsheets.get(SPREADSHEET_ID)).thenReturn(getSpreadsheet);
        when(getSpreadsheet.execute()).thenReturn(spreadsheet);

        initializer.initialize();

        verify(spreadsheets, never()).batchUpdate(any(), any());
    }
}
```

**Step 2: Run test to verify it fails**

Run: `cd backend && ./gradlew test --tests SheetInitializerTest`
Expected: FAIL — class not found

**Step 3: Implement SheetInitializer**

```java
// backend/src/main/java/com/budgeter/service/SheetInitializer.java
package com.budgeter.service;

import com.google.api.services.sheets.v4.Sheets;
import com.google.api.services.sheets.v4.model.*;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class SheetInitializer {

    private static final List<String> REQUIRED_TABS = List.of("Transactions", "Accounts", "Categories");

    private final Sheets sheetsClient;
    private final String spreadsheetId;

    public SheetInitializer(Sheets sheetsClient,
                            @Value("${budgeter.google.spreadsheet-id}") String spreadsheetId) {
        this.sheetsClient = sheetsClient;
        this.spreadsheetId = spreadsheetId;
    }

    @PostConstruct
    public void initialize() throws IOException {
        Spreadsheet spreadsheet = sheetsClient.spreadsheets()
                .get(spreadsheetId).execute();

        Set<String> existingTabs = spreadsheet.getSheets().stream()
                .map(s -> s.getProperties().getTitle())
                .collect(Collectors.toSet());

        List<Request> requests = new ArrayList<>();
        for (String tab : REQUIRED_TABS) {
            if (!existingTabs.contains(tab)) {
                requests.add(new Request().setAddSheet(
                        new AddSheetRequest().setProperties(
                                new SheetProperties().setTitle(tab))));
            }
        }

        if (!requests.isEmpty()) {
            sheetsClient.spreadsheets().batchUpdate(spreadsheetId,
                    new BatchUpdateSpreadsheetRequest().setRequests(requests)).execute();
        }
    }
}
```

**Step 4: Run test to verify it passes**

Run: `cd backend && ./gradlew test --tests SheetInitializerTest`
Expected: PASS

**Step 5: Commit**

```bash
git add backend/src/
git commit -m "feat: auto-create sheet tabs on startup"
```

---

## Task 4: Plaid Configuration and Service

**Files:**
- Create: `backend/src/main/java/com/budgeter/config/PlaidConfig.java`
- Create: `backend/src/main/java/com/budgeter/service/PlaidService.java`
- Create: `backend/src/main/java/com/budgeter/service/CredentialStore.java`
- Create: `backend/src/test/java/com/budgeter/service/PlaidServiceTest.java`
- Create: `backend/src/test/java/com/budgeter/service/CredentialStoreTest.java`

**Step 1: Write failing test for CredentialStore**

The CredentialStore reads/writes `~/.budgeter/plaid-credentials.json` which holds `client_id`, `secret`, and a map of `item_id -> access_token`.

```java
// backend/src/test/java/com/budgeter/service/CredentialStoreTest.java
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

    @TempDir
    Path tempDir;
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

        // Verify persisted to disk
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
```

**Step 2: Run test to verify it fails**

Run: `cd backend && ./gradlew test --tests CredentialStoreTest`
Expected: FAIL — class not found

**Step 3: Implement CredentialStore**

```java
// backend/src/main/java/com/budgeter/service/CredentialStore.java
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

    public String getClientId() {
        return credentials.clientId;
    }

    public String getSecret() {
        return credentials.secret;
    }

    public String getAccessToken(String itemId) {
        return credentials.accessTokens.get(itemId);
    }

    public Map<String, String> getAllAccessTokens() {
        return Map.copyOf(credentials.accessTokens);
    }

    public void saveAccessToken(String itemId, String accessToken) throws IOException {
        credentials.accessTokens.put(itemId, accessToken);
        objectMapper.writerWithDefaultPrettyPrinter()
                .writeValue(new File(filePath), credentials);
    }

    static class PlaidCredentials {
        @JsonProperty("clientId")
        String clientId;
        @JsonProperty("secret")
        String secret;
        @JsonProperty("accessTokens")
        Map<String, String> accessTokens = new HashMap<>();
    }
}
```

**Step 4: Run test to verify it passes**

Run: `cd backend && ./gradlew test --tests CredentialStoreTest`
Expected: PASS

**Step 5: Write failing test for PlaidService**

```java
// backend/src/test/java/com/budgeter/service/PlaidServiceTest.java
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlaidServiceTest {

    @Mock
    private PlaidApi plaidApi;
    @Mock
    private CredentialStore credentialStore;

    private PlaidService plaidService;

    @BeforeEach
    void setUp() {
        plaidService = new PlaidService(plaidApi, credentialStore);
    }

    @Test
    void createLinkToken_returnsToken() throws IOException {
        LinkTokenCreateResponse mockResponse = new LinkTokenCreateResponse()
                .linkToken("link-sandbox-test-token");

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

        Call<ItemPublicTokenExchangeResponse> call = mock(Call.class);
        when(call.execute()).thenReturn(Response.success(mockResponse));
        when(plaidApi.itemPublicTokenExchange(any())).thenReturn(call);

        plaidService.exchangePublicToken("public-sandbox-token");

        verify(credentialStore).saveAccessToken("item-123", "access-sandbox-token");
    }
}
```

**Step 6: Run test to verify it fails**

Run: `cd backend && ./gradlew test --tests PlaidServiceTest`
Expected: FAIL — class not found

**Step 7: Create PlaidConfig**

```java
// backend/src/main/java/com/budgeter/config/PlaidConfig.java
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

    private ApiClient.Adapter mapEnvironment(String env) {
        return switch (env) {
            case "development" -> ApiClient.Adapter.DEVELOPMENT;
            case "production" -> ApiClient.Adapter.PRODUCTION;
            default -> ApiClient.Adapter.SANDBOX;
        };
    }
}
```

**Step 8: Implement PlaidService**

```java
// backend/src/main/java/com/budgeter/service/PlaidService.java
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
        return response.body().getLinkToken();
    }

    public void exchangePublicToken(String publicToken) throws IOException {
        ItemPublicTokenExchangeRequest request = new ItemPublicTokenExchangeRequest()
                .publicToken(publicToken);

        Response<ItemPublicTokenExchangeResponse> response =
                plaidApi.itemPublicTokenExchange(request).execute();

        ItemPublicTokenExchangeResponse body = response.body();
        credentialStore.saveAccessToken(body.getItemId(), body.getAccessToken());
    }

    public TransactionsSyncResponse syncTransactions(String accessToken, String cursor)
            throws IOException {
        TransactionsSyncRequest request = new TransactionsSyncRequest()
                .accessToken(accessToken)
                .count(100);
        if (cursor != null) {
            request.cursor(cursor);
        }

        Response<TransactionsSyncResponse> response = plaidApi.transactionsSync(request).execute();
        return response.body();
    }

    public List<AccountBase> getAccounts(String accessToken) throws IOException {
        AccountsBalanceGetRequest request = new AccountsBalanceGetRequest()
                .accessToken(accessToken);

        Response<AccountsGetResponse> response = plaidApi.accountsBalanceGet(request).execute();
        return response.body().getAccounts();
    }
}
```

**Step 9: Run tests to verify they pass**

Run: `cd backend && ./gradlew test --tests PlaidServiceTest --tests CredentialStoreTest`
Expected: PASS

**Step 10: Commit**

```bash
git add backend/src/
git commit -m "feat: add Plaid service and credential store"
```

---

## Task 5: Transaction Sync Service

**Files:**
- Create: `backend/src/main/java/com/budgeter/service/SyncService.java`
- Create: `backend/src/main/java/com/budgeter/model/Transaction.java`
- Create: `backend/src/main/java/com/budgeter/model/Account.java`
- Create: `backend/src/test/java/com/budgeter/service/SyncServiceTest.java`

**Step 1: Create model classes**

```java
// backend/src/main/java/com/budgeter/model/Transaction.java
package com.budgeter.model;

public record Transaction(
    String date,
    String description,
    double amount,
    String category,
    String account,
    String plaidTransactionId
) {
    public java.util.List<Object> toSheetRow() {
        return java.util.List.of(date, description, amount, category, account, plaidTransactionId);
    }
}
```

```java
// backend/src/main/java/com/budgeter/model/Account.java
package com.budgeter.model;

public record Account(
    String accountId,
    String name,
    String type,
    String institution,
    double balance,
    String lastSynced
) {
    public java.util.List<Object> toSheetRow() {
        return java.util.List.of(accountId, name, type, institution, balance, lastSynced);
    }
}
```

**Step 2: Write failing test for SyncService**

```java
// backend/src/test/java/com/budgeter/service/SyncServiceTest.java
package com.budgeter.service;

import com.plaid.client.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.time.LocalDate;
import java.util.*;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SyncServiceTest {

    @Mock private PlaidService plaidService;
    @Mock private GoogleSheetsService sheetsService;
    @Mock private CredentialStore credentialStore;

    private SyncService syncService;

    @BeforeEach
    void setUp() {
        syncService = new SyncService(plaidService, sheetsService, credentialStore);
    }

    @Test
    void sync_appendsNewTransactionsToSheet() throws IOException {
        when(credentialStore.getAllAccessTokens())
                .thenReturn(Map.of("item-1", "access-token-1"));

        // Return existing transaction IDs (none)
        when(sheetsService.readRows("Transactions!F2:F"))
                .thenReturn(Collections.emptyList());

        Transaction plaidTxn = new Transaction()
                .transactionId("txn-1")
                .name("Coffee Shop")
                .amount(-4.50)
                .date(LocalDate.of(2026, 3, 1))
                .personalFinanceCategory(new PersonalFinanceCategoryDetailed()
                        .primary("FOOD_AND_DRINK"));

        TransactionsSyncResponse syncResponse = new TransactionsSyncResponse()
                .added(List.of(plaidTxn))
                .modified(List.of())
                .removed(List.of())
                .hasMore(false)
                .nextCursor("cursor-1");

        when(plaidService.syncTransactions("access-token-1", null))
                .thenReturn(syncResponse);

        AccountBase account = new AccountBase()
                .accountId("acct-1")
                .name("Checking")
                .type(AccountType.DEPOSITORY)
                .balances(new AccountBalance().current(1500.0));

        when(plaidService.getAccounts("access-token-1"))
                .thenReturn(List.of(account));

        syncService.syncAll();

        verify(sheetsService).appendRows(eq("Transactions!A:F"), anyList());
    }

    @Test
    void sync_skipsAlreadySyncedTransactions() throws IOException {
        when(credentialStore.getAllAccessTokens())
                .thenReturn(Map.of("item-1", "access-token-1"));

        // txn-1 already exists
        when(sheetsService.readRows("Transactions!F2:F"))
                .thenReturn(List.of(List.of("txn-1")));

        Transaction plaidTxn = new Transaction()
                .transactionId("txn-1")
                .name("Coffee Shop")
                .amount(-4.50)
                .date(LocalDate.of(2026, 3, 1));

        TransactionsSyncResponse syncResponse = new TransactionsSyncResponse()
                .added(List.of(plaidTxn))
                .modified(List.of())
                .removed(List.of())
                .hasMore(false)
                .nextCursor("cursor-1");

        when(plaidService.syncTransactions("access-token-1", null))
                .thenReturn(syncResponse);

        when(plaidService.getAccounts("access-token-1"))
                .thenReturn(List.of());

        syncService.syncAll();

        verify(sheetsService, never()).appendRows(eq("Transactions!A:F"), anyList());
    }
}
```

**Step 3: Run test to verify it fails**

Run: `cd backend && ./gradlew test --tests SyncServiceTest`
Expected: FAIL — class not found

**Step 4: Implement SyncService**

```java
// backend/src/main/java/com/budgeter/service/SyncService.java
package com.budgeter.service;

import com.plaid.client.model.*;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SyncService {

    private final PlaidService plaidService;
    private final GoogleSheetsService sheetsService;
    private final CredentialStore credentialStore;

    public SyncService(PlaidService plaidService,
                       GoogleSheetsService sheetsService,
                       CredentialStore credentialStore) {
        this.plaidService = plaidService;
        this.sheetsService = sheetsService;
        this.credentialStore = credentialStore;
    }

    public void syncAll() throws IOException {
        Set<String> existingTxnIds = getExistingTransactionIds();

        for (var entry : credentialStore.getAllAccessTokens().entrySet()) {
            String accessToken = entry.getValue();
            syncTransactions(accessToken, existingTxnIds);
            syncAccounts(accessToken);
        }
    }

    private Set<String> getExistingTransactionIds() throws IOException {
        List<List<Object>> rows = sheetsService.readRows("Transactions!F2:F");
        return rows.stream()
                .filter(r -> !r.isEmpty())
                .map(r -> r.get(0).toString())
                .collect(Collectors.toSet());
    }

    private void syncTransactions(String accessToken, Set<String> existingIds) throws IOException {
        String cursor = null;
        boolean hasMore = true;

        while (hasMore) {
            TransactionsSyncResponse response = plaidService.syncTransactions(accessToken, cursor);

            List<List<Object>> newRows = response.getAdded().stream()
                    .filter(t -> !existingIds.contains(t.getTransactionId()))
                    .map(this::transactionToRow)
                    .toList();

            if (!newRows.isEmpty()) {
                sheetsService.appendRows("Transactions!A:F", newRows);
            }

            hasMore = response.getHasMore();
            cursor = response.getNextCursor();
        }
    }

    private List<Object> transactionToRow(com.plaid.client.model.Transaction t) {
        String category = "";
        if (t.getPersonalFinanceCategory() != null) {
            category = t.getPersonalFinanceCategory().getPrimary();
        }
        return List.of(
                t.getDate().toString(),
                t.getName(),
                t.getAmount(),
                category,
                t.getAccountId() != null ? t.getAccountId() : "",
                t.getTransactionId()
        );
    }

    private void syncAccounts(String accessToken) throws IOException {
        List<AccountBase> accounts = plaidService.getAccounts(accessToken);
        String now = Instant.now().toString();

        List<List<Object>> accountRows = accounts.stream()
                .map(a -> List.<Object>of(
                        a.getAccountId(),
                        a.getName(),
                        a.getType().toString(),
                        "",
                        a.getBalances().getCurrent() != null ? a.getBalances().getCurrent() : 0.0,
                        now
                ))
                .toList();

        if (!accountRows.isEmpty()) {
            // Overwrite accounts tab (header + data)
            List<List<Object>> allRows = new ArrayList<>();
            allRows.add(List.of("account_id", "name", "type", "institution", "balance", "last_synced"));
            allRows.addAll(accountRows);
            sheetsService.updateRows("Accounts!A1", allRows);
        }
    }
}
```

**Step 5: Run tests to verify they pass**

Run: `cd backend && ./gradlew test --tests SyncServiceTest`
Expected: PASS

**Step 6: Commit**

```bash
git add backend/src/
git commit -m "feat: add transaction sync service with deduplication"
```

---

## Task 6: REST Controllers

**Files:**
- Create: `backend/src/main/java/com/budgeter/controller/TransactionController.java`
- Create: `backend/src/main/java/com/budgeter/controller/AccountController.java`
- Create: `backend/src/main/java/com/budgeter/controller/PlaidController.java`
- Create: `backend/src/main/java/com/budgeter/controller/SyncController.java`
- Create: `backend/src/test/java/com/budgeter/controller/TransactionControllerTest.java`
- Create: `backend/src/test/java/com/budgeter/controller/PlaidControllerTest.java`

**Step 1: Write failing test for TransactionController**

```java
// backend/src/test/java/com/budgeter/controller/TransactionControllerTest.java
package com.budgeter.controller;

import com.budgeter.service.GoogleSheetsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.bean.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TransactionController.class)
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private GoogleSheetsService sheetsService;

    @Test
    void getTransactions_returnsJsonArray() throws Exception {
        when(sheetsService.readRows("Transactions!A2:F"))
                .thenReturn(List.of(
                        Arrays.asList("2026-03-01", "Coffee", -4.5, "FOOD_AND_DRINK", "acct-1", "txn-1")
                ));

        mockMvc.perform(get("/api/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].date").value("2026-03-01"))
                .andExpect(jsonPath("$[0].description").value("Coffee"))
                .andExpect(jsonPath("$[0].amount").value(-4.5));
    }
}
```

**Step 2: Run test to verify it fails**

Run: `cd backend && ./gradlew test --tests TransactionControllerTest`
Expected: FAIL — class not found

**Step 3: Implement controllers**

```java
// backend/src/main/java/com/budgeter/controller/TransactionController.java
package com.budgeter.controller;

import com.budgeter.service.GoogleSheetsService;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/transactions")
@CrossOrigin(origins = "http://localhost:3000")
public class TransactionController {

    private final GoogleSheetsService sheetsService;

    public TransactionController(GoogleSheetsService sheetsService) {
        this.sheetsService = sheetsService;
    }

    @GetMapping
    public List<Map<String, Object>> getTransactions(
            @RequestParam(required = false) String month,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String account) throws IOException {

        List<List<Object>> rows = sheetsService.readRows("Transactions!A2:F");

        return rows.stream()
                .map(row -> Map.<String, Object>of(
                        "date", row.size() > 0 ? row.get(0) : "",
                        "description", row.size() > 1 ? row.get(1) : "",
                        "amount", row.size() > 2 ? row.get(2) : 0,
                        "category", row.size() > 3 ? row.get(3) : "",
                        "account", row.size() > 4 ? row.get(4) : "",
                        "plaidTransactionId", row.size() > 5 ? row.get(5) : ""
                ))
                .filter(t -> month == null || t.get("date").toString().startsWith(month))
                .filter(t -> category == null || t.get("category").toString().equals(category))
                .filter(t -> account == null || t.get("account").toString().equals(account))
                .toList();
    }

    @PutMapping("/{transactionId}/category")
    public void updateCategory(@PathVariable String transactionId,
                               @RequestBody Map<String, String> body) throws IOException {
        List<List<Object>> rows = sheetsService.readRows("Transactions!A2:F");

        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).size() > 5 && rows.get(i).get(5).toString().equals(transactionId)) {
                int rowNum = i + 2; // +1 for 1-indexed, +1 for header
                sheetsService.updateRows("Transactions!D" + rowNum,
                        List.of(List.of(body.get("category"))));
                return;
            }
        }
    }
}
```

```java
// backend/src/main/java/com/budgeter/controller/AccountController.java
package com.budgeter.controller;

import com.budgeter.service.GoogleSheetsService;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/accounts")
@CrossOrigin(origins = "http://localhost:3000")
public class AccountController {

    private final GoogleSheetsService sheetsService;

    public AccountController(GoogleSheetsService sheetsService) {
        this.sheetsService = sheetsService;
    }

    @GetMapping
    public List<Map<String, Object>> getAccounts() throws IOException {
        List<List<Object>> rows = sheetsService.readRows("Accounts!A2:F");

        return rows.stream()
                .map(row -> Map.<String, Object>of(
                        "accountId", row.size() > 0 ? row.get(0) : "",
                        "name", row.size() > 1 ? row.get(1) : "",
                        "type", row.size() > 2 ? row.get(2) : "",
                        "institution", row.size() > 3 ? row.get(3) : "",
                        "balance", row.size() > 4 ? row.get(4) : 0,
                        "lastSynced", row.size() > 5 ? row.get(5) : ""
                ))
                .toList();
    }
}
```

```java
// backend/src/main/java/com/budgeter/controller/PlaidController.java
package com.budgeter.controller;

import com.budgeter.service.PlaidService;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/plaid")
@CrossOrigin(origins = "http://localhost:3000")
public class PlaidController {

    private final PlaidService plaidService;

    public PlaidController(PlaidService plaidService) {
        this.plaidService = plaidService;
    }

    @PostMapping("/link-token")
    public Map<String, String> createLinkToken() throws IOException {
        String token = plaidService.createLinkToken();
        return Map.of("linkToken", token);
    }

    @PostMapping("/exchange")
    public void exchangeToken(@RequestBody Map<String, String> body) throws IOException {
        plaidService.exchangePublicToken(body.get("publicToken"));
    }
}
```

```java
// backend/src/main/java/com/budgeter/controller/SyncController.java
package com.budgeter.controller;

import com.budgeter.service.SyncService;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/sync")
@CrossOrigin(origins = "http://localhost:3000")
public class SyncController {

    private final SyncService syncService;

    public SyncController(SyncService syncService) {
        this.syncService = syncService;
    }

    @PostMapping
    public Map<String, String> sync() throws IOException {
        syncService.syncAll();
        return Map.of("status", "ok");
    }
}
```

**Step 4: Run tests to verify they pass**

Run: `cd backend && ./gradlew test`
Expected: PASS

**Step 5: Commit**

```bash
git add backend/src/
git commit -m "feat: add REST controllers for transactions, accounts, plaid, sync"
```

---

## Task 7: Frontend Project Scaffold

**Files:**
- Create: `frontend/` (via Vite scaffold)
- Create: `frontend/src/api.ts`

**Step 1: Scaffold React + TypeScript + Vite project**

```bash
cd /path/to/budgeter
npm create vite@latest frontend -- --template react-ts
cd frontend
npm install
npm install react-router-dom recharts react-plaid-link
npm install -D tailwindcss @tailwindcss/vite
```

**Step 2: Configure Tailwind**

Add to `frontend/vite.config.ts`:

```typescript
import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    port: 3000,
    proxy: {
      '/api': 'http://localhost:8080'
    }
  }
})
```

Add to `frontend/src/index.css`:

```css
@import "tailwindcss";
```

**Step 3: Create API client**

```typescript
// frontend/src/api.ts
const BASE = '/api';

export interface Transaction {
  date: string;
  description: string;
  amount: number;
  category: string;
  account: string;
  plaidTransactionId: string;
}

export interface Account {
  accountId: string;
  name: string;
  type: string;
  institution: string;
  balance: number;
  lastSynced: string;
}

export async function fetchTransactions(params?: {
  month?: string;
  category?: string;
  account?: string;
}): Promise<Transaction[]> {
  const query = new URLSearchParams();
  if (params?.month) query.set('month', params.month);
  if (params?.category) query.set('category', params.category);
  if (params?.account) query.set('account', params.account);
  const res = await fetch(`${BASE}/transactions?${query}`);
  return res.json();
}

export async function fetchAccounts(): Promise<Account[]> {
  const res = await fetch(`${BASE}/accounts`);
  return res.json();
}

export async function updateTransactionCategory(
  transactionId: string,
  category: string
): Promise<void> {
  await fetch(`${BASE}/transactions/${transactionId}/category`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ category }),
  });
}

export async function createLinkToken(): Promise<string> {
  const res = await fetch(`${BASE}/plaid/link-token`, { method: 'POST' });
  const data = await res.json();
  return data.linkToken;
}

export async function exchangePublicToken(publicToken: string): Promise<void> {
  await fetch(`${BASE}/plaid/exchange`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ publicToken }),
  });
}

export async function triggerSync(): Promise<void> {
  await fetch(`${BASE}/sync`, { method: 'POST' });
}
```

**Step 4: Verify frontend builds**

```bash
cd frontend && npm run build
```
Expected: Build succeeds

**Step 5: Commit**

```bash
git add frontend/
git commit -m "feat: scaffold React frontend with Vite, Tailwind, API client"
```

---

## Task 8: Dashboard Page

**Files:**
- Create: `frontend/src/pages/Dashboard.tsx`
- Modify: `frontend/src/App.tsx`

**Step 1: Set up routing in App.tsx**

```typescript
// frontend/src/App.tsx
import { BrowserRouter, Routes, Route, NavLink } from 'react-router-dom';
import Dashboard from './pages/Dashboard';
import Transactions from './pages/Transactions';
import Accounts from './pages/Accounts';

export default function App() {
  return (
    <BrowserRouter>
      <nav className="flex gap-4 p-4 border-b border-gray-200">
        <NavLink to="/" className={({ isActive }) =>
          isActive ? 'font-bold text-blue-600' : 'text-gray-600 hover:text-blue-600'
        }>Dashboard</NavLink>
        <NavLink to="/transactions" className={({ isActive }) =>
          isActive ? 'font-bold text-blue-600' : 'text-gray-600 hover:text-blue-600'
        }>Transactions</NavLink>
        <NavLink to="/accounts" className={({ isActive }) =>
          isActive ? 'font-bold text-blue-600' : 'text-gray-600 hover:text-blue-600'
        }>Accounts</NavLink>
      </nav>
      <main className="p-4">
        <Routes>
          <Route path="/" element={<Dashboard />} />
          <Route path="/transactions" element={<Transactions />} />
          <Route path="/accounts" element={<Accounts />} />
        </Routes>
      </main>
    </BrowserRouter>
  );
}
```

**Step 2: Create Dashboard page**

```typescript
// frontend/src/pages/Dashboard.tsx
import { useEffect, useState } from 'react';
import { PieChart, Pie, Cell, LineChart, Line, XAxis, YAxis, Tooltip,
         BarChart, Bar, ResponsiveContainer } from 'recharts';
import { fetchTransactions, fetchAccounts, Transaction, Account } from '../api';

const COLORS = ['#3b82f6', '#ef4444', '#10b981', '#f59e0b', '#6366f1',
                '#ec4899', '#14b8a6', '#f97316'];

export default function Dashboard() {
  const [transactions, setTransactions] = useState<Transaction[]>([]);
  const [accounts, setAccounts] = useState<Account[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    Promise.all([fetchTransactions(), fetchAccounts()])
      .then(([txns, accts]) => {
        setTransactions(txns);
        setAccounts(accts);
      })
      .catch(e => setError(e.message));
  }, []);

  if (error) return <p className="text-red-600">Error: {error}</p>;

  // Spending by category (current month)
  const now = new Date();
  const currentMonth = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
  const monthTxns = transactions.filter(t => t.date.startsWith(currentMonth));

  const categoryTotals = new Map<string, number>();
  for (const t of monthTxns) {
    if (t.amount < 0) { // spending is negative in Plaid
      const cat = t.category || 'Uncategorized';
      categoryTotals.set(cat, (categoryTotals.get(cat) || 0) + Math.abs(t.amount));
    }
  }
  const categoryData = [...categoryTotals.entries()]
    .map(([name, value]) => ({ name, value: Math.round(value * 100) / 100 }))
    .sort((a, b) => b.value - a.value);

  // Monthly trends (last 6 months)
  const monthlyTotals = new Map<string, { spending: number; income: number }>();
  for (const t of transactions) {
    const month = t.date.substring(0, 7);
    const entry = monthlyTotals.get(month) || { spending: 0, income: 0 };
    if (t.amount < 0) entry.spending += Math.abs(t.amount);
    else entry.income += t.amount;
    monthlyTotals.set(month, entry);
  }
  const trendData = [...monthlyTotals.entries()]
    .sort(([a], [b]) => a.localeCompare(b))
    .slice(-6)
    .map(([month, data]) => ({
      month,
      spending: Math.round(data.spending * 100) / 100,
      income: Math.round(data.income * 100) / 100,
    }));

  return (
    <div className="space-y-8">
      <h1 className="text-2xl font-bold">Dashboard</h1>

      {/* Account Balances */}
      <section>
        <h2 className="text-lg font-semibold mb-2">Accounts</h2>
        <div className="flex gap-4 flex-wrap">
          {accounts.map(a => (
            <div key={a.accountId} className="border rounded p-4 min-w-48">
              <p className="text-sm text-gray-500">{a.institution || a.type}</p>
              <p className="font-medium">{a.name}</p>
              <p className="text-xl font-bold">${Number(a.balance).toLocaleString()}</p>
            </div>
          ))}
        </div>
      </section>

      {/* Spending by Category */}
      <section>
        <h2 className="text-lg font-semibold mb-2">Spending by Category ({currentMonth})</h2>
        <div className="flex gap-8 flex-wrap">
          <ResponsiveContainer width={300} height={300}>
            <PieChart>
              <Pie data={categoryData} dataKey="value" nameKey="name" cx="50%" cy="50%"
                   outerRadius={100} label={({ name }) => name}>
                {categoryData.map((_, i) => (
                  <Cell key={i} fill={COLORS[i % COLORS.length]} />
                ))}
              </Pie>
              <Tooltip />
            </PieChart>
          </ResponsiveContainer>
          <ResponsiveContainer width={400} height={300}>
            <BarChart data={categoryData}>
              <XAxis dataKey="name" angle={-45} textAnchor="end" height={80} />
              <YAxis />
              <Tooltip />
              <Bar dataKey="value" fill="#3b82f6" />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </section>

      {/* Trends */}
      <section>
        <h2 className="text-lg font-semibold mb-2">Monthly Trends</h2>
        <ResponsiveContainer width="100%" height={300}>
          <LineChart data={trendData}>
            <XAxis dataKey="month" />
            <YAxis />
            <Tooltip />
            <Line type="monotone" dataKey="spending" stroke="#ef4444" name="Spending" />
            <Line type="monotone" dataKey="income" stroke="#10b981" name="Income" />
          </LineChart>
        </ResponsiveContainer>
      </section>
    </div>
  );
}
```

**Step 3: Verify it compiles**

```bash
cd frontend && npm run build
```
Expected: Build succeeds

**Step 4: Commit**

```bash
git add frontend/src/
git commit -m "feat: add dashboard page with account balances, category charts, trends"
```

---

## Task 9: Transactions Page

**Files:**
- Create: `frontend/src/pages/Transactions.tsx`

**Step 1: Create Transactions page**

```typescript
// frontend/src/pages/Transactions.tsx
import { useEffect, useState } from 'react';
import { fetchTransactions, updateTransactionCategory, Transaction } from '../api';

type SortKey = 'date' | 'amount' | 'category' | 'account';
type SortDir = 'asc' | 'desc';

export default function Transactions() {
  const [transactions, setTransactions] = useState<Transaction[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [sortKey, setSortKey] = useState<SortKey>('date');
  const [sortDir, setSortDir] = useState<SortDir>('desc');
  const [filterMonth, setFilterMonth] = useState('');
  const [filterCategory, setFilterCategory] = useState('');
  const [editingId, setEditingId] = useState<string | null>(null);
  const [editValue, setEditValue] = useState('');

  useEffect(() => {
    fetchTransactions()
      .then(setTransactions)
      .catch(e => setError(e.message));
  }, []);

  const handleSort = (key: SortKey) => {
    if (sortKey === key) setSortDir(d => d === 'asc' ? 'desc' : 'asc');
    else { setSortKey(key); setSortDir('asc'); }
  };

  const handleCategorySave = async (txnId: string) => {
    await updateTransactionCategory(txnId, editValue);
    setTransactions(prev =>
      prev.map(t => t.plaidTransactionId === txnId ? { ...t, category: editValue } : t)
    );
    setEditingId(null);
  };

  let filtered = transactions
    .filter(t => !filterMonth || t.date.startsWith(filterMonth))
    .filter(t => !filterCategory || t.category === filterCategory);

  filtered.sort((a, b) => {
    const mul = sortDir === 'asc' ? 1 : -1;
    if (sortKey === 'amount') return (a.amount - b.amount) * mul;
    return String(a[sortKey]).localeCompare(String(b[sortKey])) * mul;
  });

  const categories = [...new Set(transactions.map(t => t.category).filter(Boolean))];

  if (error) return <p className="text-red-600">Error: {error}</p>;

  return (
    <div>
      <h1 className="text-2xl font-bold mb-4">Transactions</h1>

      <div className="flex gap-4 mb-4">
        <input type="month" value={filterMonth} onChange={e => setFilterMonth(e.target.value)}
               className="border rounded px-2 py-1" />
        <select value={filterCategory} onChange={e => setFilterCategory(e.target.value)}
                className="border rounded px-2 py-1">
          <option value="">All categories</option>
          {categories.map(c => <option key={c} value={c}>{c}</option>)}
        </select>
      </div>

      <table className="w-full border-collapse">
        <thead>
          <tr className="border-b">
            {(['date', 'description', 'amount', 'category', 'account'] as const).map(col => (
              <th key={col} onClick={() => col !== 'description' ? handleSort(col as SortKey) : null}
                  className="text-left p-2 cursor-pointer hover:bg-gray-50">
                {col.charAt(0).toUpperCase() + col.slice(1)}
                {sortKey === col ? (sortDir === 'asc' ? ' ^' : ' v') : ''}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {filtered.map(t => (
            <tr key={t.plaidTransactionId} className="border-b hover:bg-gray-50">
              <td className="p-2">{t.date}</td>
              <td className="p-2">{t.description}</td>
              <td className="p-2">${Math.abs(t.amount).toFixed(2)}</td>
              <td className="p-2">
                {editingId === t.plaidTransactionId ? (
                  <span className="flex gap-1">
                    <input value={editValue} onChange={e => setEditValue(e.target.value)}
                           className="border rounded px-1 w-32" />
                    <button onClick={() => handleCategorySave(t.plaidTransactionId)}
                            className="text-blue-600">Save</button>
                    <button onClick={() => setEditingId(null)}
                            className="text-gray-400">Cancel</button>
                  </span>
                ) : (
                  <span onClick={() => { setEditingId(t.plaidTransactionId); setEditValue(t.category); }}
                        className="cursor-pointer hover:underline">
                    {t.category || '(none)'}
                  </span>
                )}
              </td>
              <td className="p-2">{t.account}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
```

**Step 2: Verify it compiles**

```bash
cd frontend && npm run build
```
Expected: Build succeeds

**Step 3: Commit**

```bash
git add frontend/src/
git commit -m "feat: add transactions page with sorting, filtering, inline editing"
```

---

## Task 10: Accounts Page with Plaid Link

**Files:**
- Create: `frontend/src/pages/Accounts.tsx`

**Step 1: Create Accounts page**

```typescript
// frontend/src/pages/Accounts.tsx
import { useEffect, useState, useCallback } from 'react';
import { usePlaidLink } from 'react-plaid-link';
import { fetchAccounts, createLinkToken, exchangePublicToken, triggerSync, Account } from '../api';

export default function Accounts() {
  const [accounts, setAccounts] = useState<Account[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [syncing, setSyncing] = useState(false);
  const [linkToken, setLinkToken] = useState<string | null>(null);

  const loadAccounts = useCallback(() => {
    fetchAccounts().then(setAccounts).catch(e => setError(e.message));
  }, []);

  useEffect(() => { loadAccounts(); }, [loadAccounts]);

  useEffect(() => {
    createLinkToken().then(setLinkToken).catch(e => setError(e.message));
  }, []);

  const onPlaidSuccess = useCallback(async (publicToken: string) => {
    await exchangePublicToken(publicToken);
    await handleSync();
  }, []);

  const { open, ready } = usePlaidLink({
    token: linkToken,
    onSuccess: onPlaidSuccess,
  });

  const handleSync = async () => {
    setSyncing(true);
    try {
      await triggerSync();
      loadAccounts();
    } catch (e: any) {
      setError(e.message);
    } finally {
      setSyncing(false);
    }
  };

  if (error) return <p className="text-red-600">Error: {error}</p>;

  return (
    <div>
      <div className="flex items-center gap-4 mb-4">
        <h1 className="text-2xl font-bold">Accounts</h1>
        <button onClick={() => open()} disabled={!ready}
                className="bg-blue-600 text-white px-4 py-2 rounded hover:bg-blue-700 disabled:opacity-50">
          Connect New Account
        </button>
        <button onClick={handleSync} disabled={syncing}
                className="border border-blue-600 text-blue-600 px-4 py-2 rounded hover:bg-blue-50 disabled:opacity-50">
          {syncing ? 'Syncing...' : 'Sync All'}
        </button>
      </div>

      <div className="space-y-4">
        {accounts.map(a => (
          <div key={a.accountId} className="border rounded p-4 flex justify-between items-center">
            <div>
              <p className="font-medium">{a.name}</p>
              <p className="text-sm text-gray-500">{a.type} {a.institution ? `- ${a.institution}` : ''}</p>
              <p className="text-xs text-gray-400">Last synced: {a.lastSynced || 'Never'}</p>
            </div>
            <p className="text-2xl font-bold">${Number(a.balance).toLocaleString()}</p>
          </div>
        ))}
        {accounts.length === 0 && (
          <p className="text-gray-500">No accounts connected. Click "Connect New Account" to get started.</p>
        )}
      </div>
    </div>
  );
}
```

**Step 2: Verify it compiles**

```bash
cd frontend && npm run build
```
Expected: Build succeeds

**Step 3: Commit**

```bash
git add frontend/src/
git commit -m "feat: add accounts page with Plaid Link and sync"
```

---

## Task 11: End-to-End Smoke Test

**Files:** None new — this is a manual verification task.

**Step 1: Start backend**

```bash
cd backend && ./gradlew bootRun
```

Note: This will fail without real credentials. For initial smoke testing, temporarily mock the external services or use Plaid sandbox credentials.

**Step 2: Start frontend**

```bash
cd frontend && npm run dev
```

**Step 3: Verify all pages load**

- Navigate to `http://localhost:3000/` — Dashboard renders
- Navigate to `http://localhost:3000/transactions` — Transactions table renders
- Navigate to `http://localhost:3000/accounts` — Accounts page renders with "Connect New Account" button

**Step 4: Test with Plaid Sandbox**

- Set Plaid environment to `sandbox` in `application.yml`
- Use Plaid sandbox credentials in `~/.budgeter/plaid-credentials.json`
- Connect a sandbox bank account
- Click "Sync" and verify transactions appear

**Step 5: Final commit**

```bash
git add -A
git commit -m "chore: final cleanup and verification"
```
