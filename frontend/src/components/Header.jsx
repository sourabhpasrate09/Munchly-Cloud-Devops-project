import { useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { ArrowRight, MapPin, Search, ShoppingCart, UserRound, LogOut, Utensils, Home as HomeIcon, ClipboardList } from 'lucide-react';
import { useAuth } from '../context/AuthContext.jsx';
import { useCart } from '../context/CartContext.jsx';
import { initials } from '../utils.js';

export default function Header() {
  const { user, signOut } = useAuth();
  const { count } = useCart();
  const navigate = useNavigate();
  const [search, setSearch] = useState('');
  const [open, setOpen] = useState(false);
  const dashboard = Boolean(user);
  const submitSearch = (e) => {
    e.preventDefault();
    navigate(`/restaurants${search.trim() ? `?q=${encodeURIComponent(search.trim())}` : ''}`);
  };

  return (
    <header className={`header ${dashboard ? 'header-dashboard' : ''}`}>
      <div className="header-inner">
        <Link to={dashboard ? '/dashboard' : '/'} className="brand" aria-label="Munchly home">
          <span className="brand-mark"><Utensils size={21} strokeWidth={2.8} /></span>
          <span>Munchly</span>
        </Link>

        {!dashboard && <div className="header-location"><MapPin size={17} fill="currentColor" /><span>Pune</span><span className="location-chevron">⌄</span></div>}

        <form className="header-search" onSubmit={submitSearch} role="search">
          <Search size={18} />
          <input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Search for restaurants or dishes..." aria-label="Search restaurants or dishes" />
          <button type="submit" aria-label="Submit search"><ArrowRight size={17} /></button>
        </form>

        {dashboard ? (
          <nav className="nav-links dashboard-nav" aria-label="Customer navigation">
            <NavLink to="/dashboard" end><HomeIcon size={17}/><span className="nav-label">Home</span></NavLink>
            <NavLink to="/orders"><ClipboardList size={17}/><span className="nav-label">Orders</span></NavLink>
            <NavLink to="/profile"><UserRound size={17}/><span className="nav-label">Profile</span></NavLink>
            <Link to="/checkout" className="cart-btn" aria-label={`Cart, ${count} items`}><ShoppingCart size={21} /><span className="count-badge">{count}</span></Link>
            <button className="header-logout" onClick={() => { signOut(); navigate('/'); }}><span className="nav-label">Logout</span> <LogOut size={15} /></button>
          </nav>
        ) : (
          <nav className="nav-links" aria-label="Main navigation">
            <Link to="/orders" className="header-orders">Orders</Link>
            <Link to="/checkout" className="cart-btn"><ShoppingCart size={20} /> Cart{count > 0 && <span className="count-badge">{count}</span>}</Link>
            <Link className="btn btn-primary btn-sm header-signin" to="/login?next=%2Fdashboard"><UserRound size={17} /> Sign in</Link>
          </nav>
        )}
      </div>
    </header>
  );
}
