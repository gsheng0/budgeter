import { useEffect, useState } from 'react';
import { PieChart, Pie, Cell, LineChart, Line, XAxis, YAxis, Tooltip,
         BarChart, Bar, ResponsiveContainer } from 'recharts';
import { fetchTransactions, fetchAccounts } from '../api';
import type { Transaction, Account } from '../api';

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

  const now = new Date();
  const currentMonth = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
  const monthTxns = transactions.filter(t => t.date.startsWith(currentMonth));

  const categoryTotals = new Map<string, number>();
  for (const t of monthTxns) {
    if (t.amount < 0) {
      const cat = t.category || 'Uncategorized';
      categoryTotals.set(cat, (categoryTotals.get(cat) || 0) + Math.abs(t.amount));
    }
  }
  const categoryData = [...categoryTotals.entries()]
    .map(([name, value]) => ({ name, value: Math.round(value * 100) / 100 }))
    .sort((a, b) => b.value - a.value);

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
