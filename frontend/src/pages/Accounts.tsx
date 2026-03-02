import { useEffect, useState, useCallback } from 'react';
import { usePlaidLink } from 'react-plaid-link';
import { fetchAccounts, createLinkToken, exchangePublicToken, triggerSync } from '../api';
import type { Account } from '../api';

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
