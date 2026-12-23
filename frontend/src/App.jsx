import AuthPage from './components/AuthPage';
import Navbar from './components/Navbar';
import ProductList from './components/ProductList';
import { AuthProvider, useAuth } from './context/AuthContext';

function AppShell() {
  const { isAuthenticated } = useAuth();

  return (
    <div className="min-vh-100 d-flex flex-column bg-light">
      <Navbar />
      <main className="flex-grow-1">
        {isAuthenticated ? <ProductList /> : <AuthPage />}
      </main>
    </div>
  );
}

export default function App() {
  return (
    <AuthProvider>
      <AppShell />
    </AuthProvider>
  );
}
