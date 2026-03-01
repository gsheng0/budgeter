# Budgeter Design

Personal finance web app for tracking spending and viewing a financial overview, with Google Sheets as the data store and Plaid for bank sync.

## Architecture

```
React SPA (localhost:3000)  →  Spring Boot API (localhost:8080)  →  Google Sheets API + Plaid API
```

- **Monorepo**: `backend/` (Spring Boot 3.x, Java 21, Gradle) and `frontend/` (React 18, Vite, TypeScript)
- **No auth layer** — local-only, single user
- **Google Sheets Java SDK** for all data operations
- **Plaid Java SDK** for bank connectivity

### Spreadsheet Structure

One Google Sheet workbook with three tabs:

| Tab | Columns |
|-----|---------|
| Transactions | date, description, amount, category, account, plaid_transaction_id |
| Accounts | account_id, name, type, institution, balance, last_synced |
| Categories | name, parent_category |

## Data Flow

### Plaid Setup (one-time per bank)

1. React opens Plaid Link (drop-in UI)
2. User authenticates with their bank
3. Plaid returns `public_token` to frontend
4. Frontend sends it to `POST /api/plaid/exchange`
5. Spring Boot exchanges for permanent `access_token` via Plaid API
6. `access_token` stored in `~/.budgeter/plaid-credentials.json`

### Transaction Sync

1. User clicks "Sync" in the UI (manual only, no background scheduler)
2. Spring Boot calls Plaid `/transactions/sync` for each connected account
3. New transactions appended to `Transactions` tab (deduplicated by `plaid_transaction_id`)
4. Account balances updated in `Accounts` tab
5. Auto-categorized using Plaid's built-in category data

### Reading Data

1. React calls Spring Boot API with filters (e.g., `/api/transactions?month=2026-03`)
2. Spring Boot reads from Sheets, filters, returns JSON
3. Frontend renders charts and tables

## API Endpoints

- `GET /api/transactions` — list transactions (filterable by date range, category, account)
- `GET /api/accounts` — list connected accounts with balances
- `GET /api/categories` — list categories
- `PUT /api/transactions/{id}/category` — update a transaction's category
- `POST /api/plaid/link-token` — create Plaid Link token for frontend
- `POST /api/plaid/exchange` — exchange public token for access token
- `POST /api/sync` — trigger transaction sync for all accounts

## Frontend

Three pages:

### Dashboard (`/`)
- Account balance cards (name, institution, balance)
- Spending by category (pie chart + bar chart, current month)
- Trends over time (line chart, monthly spending/income, last 6-12 months)

### Transactions (`/transactions`)
- Sortable table (date, amount, category, account)
- Filter by date range, category, account
- Inline category editing (writes back to Sheets)

### Accounts (`/accounts`)
- Connected account list with last synced timestamp
- "Sync" button (per-account and sync all)
- "Connect new account" button (launches Plaid Link)

### Tech Choices
- React Router for navigation
- Recharts for charts
- CSS modules or Tailwind for styling

## Configuration

### `application.yml` (non-secret)
- Google Sheet ID
- Plaid environment (`sandbox` / `development`)
- Server port

### `~/.budgeter/` (secrets)
- `google-credentials.json` — Google service account key
- `plaid-credentials.json` — Plaid client_id, secret, per-account access tokens

## First-Run Experience

1. User creates a Google Sheet and shares it with the service account email
2. User signs up for Plaid developer account and gets API keys
3. User places credential files in `~/.budgeter/`
4. User sets Google Sheet ID in `application.yml`
5. Start the app — Spring Boot auto-creates sheet tabs if they don't exist

## Error Handling

- **Plaid errors**: Meaningful messages surfaced to UI; Plaid Link handles re-auth
- **Sheets rate limits**: Retry with backoff (max 3 retries)
- **Network errors**: Inline error states with retry option; no silent failures
