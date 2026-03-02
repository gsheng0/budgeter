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
