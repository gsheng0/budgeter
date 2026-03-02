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
