# Budgeter API Documentation

Personal finance tracking app that syncs bank transactions via Plaid and stores data in Google Sheets. Single-user, local-only (no authentication). Spring Boot 3.x backend (port 8080) with a React SPA frontend (port 3000, proxied to backend).

## Architecture

```
React SPA → Spring Boot API → Google Sheets (data store)
                            → Plaid API (bank data)
```

All data is persisted in a Google Spreadsheet with three tabs: **Transactions**, **Accounts**, **Categories**. The backend uses a local `google-sheets-wrapper` library (composite Gradle build) that maps Java records to sheet rows via `@SheetTab` and `@SheetColumn` annotations.

Plaid credentials and access tokens are stored locally at `~/.budgeter/plaid-credentials.json`. Google service account credentials at `~/.budgeter/google-credentials.json`. The spreadsheet ID is set via `BUDGETER_SPREADSHEET_ID` env var.

---

## Endpoints

Base URL: `http://localhost:8080/api`
CORS: allowed from `http://localhost:3000`

### Accounts

#### `GET /api/accounts`

Returns all connected bank accounts.

**Response:** `200 OK`
```json
[
  {
    "accountId": "plaid-account-id-123",
    "name": "Checking Account",
    "type": "DEPOSITORY",
    "institution": "",
    "balance": 1500.42,
    "lastSynced": "2026-03-01T12:00:00Z"
  }
]
```

| Field | Type | Description |
|-------|------|-------------|
| accountId | string | Plaid account ID |
| name | string | Account display name from Plaid |
| type | string | Account type (e.g. `DEPOSITORY`, `CREDIT`, `INVESTMENT`) |
| institution | string | Always `""` (not yet populated) |
| balance | number | Current balance in dollars |
| lastSynced | string | ISO 8601 timestamp of last sync |

---

### Transactions

#### `GET /api/transactions`

Returns transactions, optionally filtered. Filtering is done in-memory after fetching all rows from the sheet.

**Query Parameters (all optional):**

| Param | Type | Example | Description |
|-------|------|---------|-------------|
| month | string | `2026-03` | Filters by date prefix match (YYYY-MM) |
| category | string | `FOOD_AND_DRINK` | Exact match on category |
| account | string | `plaid-acct-id` | Exact match on account ID |

**Response:** `200 OK`
```json
[
  {
    "date": "2026-03-01",
    "description": "Grocery Store",
    "amount": -52.30,
    "category": "FOOD_AND_DRINK",
    "account": "plaid-account-id-123",
    "plaidTransactionId": "txn-abc-123"
  }
]
```

| Field | Type | Description |
|-------|------|-------------|
| date | string | Transaction date (`YYYY-MM-DD`) |
| description | string | Merchant or transaction description |
| amount | number | Dollar amount. **Negative = expense, positive = income** |
| category | string | Plaid personal finance category |
| account | string | Plaid account ID this transaction belongs to |
| plaidTransactionId | string | Unique Plaid transaction identifier |

#### `PUT /api/transactions/{transactionId}/category`

Updates the category of a single transaction. Looks up the transaction by `plaidTransactionId`, computes its row in the spreadsheet, and overwrites the category column.

**Path Parameters:**

| Param | Type | Description |
|-------|------|-------------|
| transactionId | string | The `plaidTransactionId` of the transaction |

**Request Body:**
```json
{
  "category": "TRANSPORTATION"
}
```

**Responses:**
- `200 OK` — Category updated successfully
- `404 Not Found` — No transaction with that ID
- `400 Bad Request` — Missing or empty `category` field

---

### Plaid Integration

#### `POST /api/plaid/link-token`

Creates a Plaid Link token for the frontend to initiate the bank connection flow. Hardcoded to user ID `"budgeter-user"`, product `TRANSACTIONS`, country `US`.

**Request Body:** none

**Response:** `200 OK`
```json
{
  "linkToken": "link-sandbox-xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx"
}
```

#### `POST /api/plaid/exchange`

Exchanges a Plaid public token (received after user completes Link flow) for a permanent access token. The access token is saved to the local credentials file.

**Request Body:**
```json
{
  "publicToken": "public-sandbox-xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx"
}
```

**Responses:**
- `200 OK` — Token exchanged and saved
- `400 Bad Request` — Exchange failed

---

### Sync

#### `POST /api/sync`

Triggers a full sync of all connected Plaid accounts. For each stored access token:
1. Fetches new transactions from Plaid (paginated, 100 per page)
2. Deduplicates against existing transaction IDs in the sheet
3. Appends new transactions to the Transactions sheet tab
4. Fetches current account balances and appends to the Accounts sheet tab

**Request Body:** none

**Response:** `200 OK`
```json
{
  "status": "ok"
}
```

**Known behaviors:**
- Sync cursor resets to `null` each call (re-fetches all transactions, deduped by ID)
- Account rows are appended each sync (creates duplicates in the Accounts tab)
- Modified/removed transactions from Plaid are not yet handled

---

## Data Models (Google Sheets Storage)

### Transactions Tab

| Column | Field | Type | Description |
|--------|-------|------|-------------|
| A | date | string | `YYYY-MM-DD` |
| B | description | string | Merchant/description |
| C | amount | double | Negative = expense |
| D | category | string | Plaid category |
| E | account | string | Plaid account ID |
| F | plaidTransactionId | string | Unique ID |

### Accounts Tab

| Column | Field | Type | Description |
|--------|-------|------|-------------|
| A | accountId | string | Plaid account ID |
| B | name | string | Display name |
| C | type | string | Account type |
| D | institution | string | (Not populated) |
| E | balance | double | Current balance |
| F | lastSynced | string | ISO 8601 timestamp |

### Categories Tab

| Column | Field | Type | Description |
|--------|-------|------|-------------|
| A | name | string | Category name |
| B | parentCategory | string | Parent category |

Tab is created on startup but has no API endpoint yet.

---

## Frontend Pages

| Route | Page | Description |
|-------|------|-------------|
| `/` | Dashboard | Account summary cards, spending-by-category pie/bar charts (current month), 6-month income/spending trend line chart |
| `/transactions` | Transactions | Filterable (month, category) sortable table with inline category editing |
| `/accounts` | Accounts | List of connected accounts, "Connect New Account" (Plaid Link flow), "Sync All" button |

---

## Configuration

### Environment Variables

| Variable | Required | Description |
|----------|----------|-------------|
| `BUDGETER_SPREADSHEET_ID` | Yes | Google Sheets spreadsheet ID |

### Local Files (`~/.budgeter/`)

| File | Description |
|------|-------------|
| `google-credentials.json` | Google service account key (JSON) |
| `plaid-credentials.json` | `{"clientId":"...","secret":"...","accessTokens":{}}` |

### `application.yml` Defaults

```yaml
server.port: 8080
budgeter.google.spreadsheet-id: ${BUDGETER_SPREADSHEET_ID}
budgeter.google.credentials-path: ${HOME}/.budgeter/google-credentials.json
budgeter.plaid.environment: sandbox    # sandbox | development | production
budgeter.plaid.credentials-path: ${HOME}/.budgeter/plaid-credentials.json
```

---

## Not Yet Implemented

- `GET /api/categories` — Model and sheet tab exist, no endpoint
- Account deduplication on sync (rows are appended each time)
- Handling Plaid modified/removed transactions
- Institution name population on accounts
- Plaid sync cursor persistence between syncs
