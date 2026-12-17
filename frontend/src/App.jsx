import { Navigate, Route, Routes, useLocation } from 'react-router-dom';
import Header from './Header.jsx';
import { useApp } from './AppContext.jsx';
import Home from './pages/Home.jsx';
import BookDetail from './pages/BookDetail.jsx';
import Login from './pages/Login.jsx';
import Cart from './pages/Cart.jsx';
import Checkout from './pages/Checkout.jsx';
import Orders from './pages/Orders.jsx';
import OrderDetail from './pages/OrderDetail.jsx';
import Wishlist from './pages/Wishlist.jsx';
import Writers from './pages/Writers.jsx';

function RequireAuth({ children }) {
  const { user, ready } = useApp();
  const loc = useLocation();
  if (!ready) return <div className="center muted">Loading...</div>;
  if (!user) return <Navigate to="/login" state={{ from: loc.pathname }} replace />;
  return children;
}

export default function App() {
  const { toast } = useApp();
  return (
    <>
      <Header />
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/" element={<RequireAuth><Home /></RequireAuth>} />
        <Route path="/books/:id" element={<RequireAuth><BookDetail /></RequireAuth>} />
        <Route path="/authors/:id" element={<RequireAuth><Writers /></RequireAuth>} />
        <Route path="/writers" element={<RequireAuth><Writers /></RequireAuth>} />
        <Route path="/cart" element={<RequireAuth><Cart /></RequireAuth>} />
        <Route path="/checkout" element={<RequireAuth><Checkout /></RequireAuth>} />
        <Route path="/orders" element={<RequireAuth><Orders /></RequireAuth>} />
        <Route path="/orders/:id" element={<RequireAuth><OrderDetail /></RequireAuth>} />
        <Route path="/wishlist" element={<RequireAuth><Wishlist /></RequireAuth>} />
        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
      {toast && <div className={`toast ${toast.kind}`}>{toast.message}</div>}
    </>
  );
}
