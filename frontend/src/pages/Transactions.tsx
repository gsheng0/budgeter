import { useEffect, useState } from 'react';
import { fetchTransactions, updateTransactionCategory } from '../api';
import type { Transaction } from '../api';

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
              <th key={col} onClick={() => col !== 'description' ? handleSort(col as SortKey) : undefined}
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
