import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useApp } from './AppContext.jsx';

export default function Header() {
  const { user, cart, logout } = useApp();
  const navigate = useNavigate();
  return (
    <header className="topbar">
      <Link to={user ? '/' : '/login'} className="brand"><span className="brand-mark">{'\u25A4'}</span> Book Worm</Link>
      {user && (
        <>
          <span className="sep" />
          <nav>
            <NavLink to="/orders">My Orders</NavLink>
            <NavLink to="/wishlist">My Wishlist</NavLink>
            <NavLink to="/writers">My Writers</NavLink>
          </nav>
        </>
      )}
      <div className="spacer" />
      {user && (
        <>
          <button className="cart-btn" onClick={() => navigate('/cart')} title="Basket">
            {'\uD83D\uDED2'}
            {cart?.itemCount > 0 && <span className="badge">{cart.itemCount}</span>}
          </button>
          <div className="user-menu">
            <span className="small muted">{user.firstName}</span>
            <button className="link-btn" onClick={() => { logout(); navigate('/login', { replace: true }); }}>Sign out</button>
          </div>
        </>
      )}
    </header>
  );
}
