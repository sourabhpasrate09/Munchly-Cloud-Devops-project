import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { MapPin, Mail, Phone, ShoppingBag, UserRound } from 'lucide-react';
import { useAuth } from '../context/AuthContext.jsx';
import { api } from '../api.js';
import { initials } from '../utils.js';

export default function Profile() {
  const { user } = useAuth();
  const [addresses, setAddresses] = useState(null);
  const [error, setError] = useState('');
  useEffect(() => { api.addresses().then(setAddresses).catch((e) => setError(e.message)); }, []);
  return (
    <main className="profile-page">
      <div className="profile-heading"><span className="section-eyebrow">YOUR MUNCHLY ACCOUNT</span><h1>My Profile</h1><p>Manage your personal details and saved delivery addresses.</p></div>
      <section className="profile-card"><div className="profile-avatar">{initials(user?.name)}</div><div className="profile-main"><h2>{user?.name || 'Munchly customer'}</h2><p className="muted">Customer account</p></div><Link to="/orders" className="profile-order-link"><ShoppingBag size={17}/> My orders</Link></section>
      <div className="profile-columns"><section className="profile-panel"><h2><UserRound size={19}/> Personal information</h2><div className="profile-field"><Mail size={17}/><div><small>Email address</small><strong>{user?.email || 'Not available'}</strong></div></div><div className="profile-field"><Phone size={17}/><div><small>Phone number</small><strong>{user?.phone || 'Not provided'}</strong></div></div></section>
      <section className="profile-panel"><h2><MapPin size={19}/> Saved addresses</h2>{error && <p className="profile-muted">{error}</p>}{addresses === null && !error && <div className="skeleton" style={{height:64}}/>}{addresses?.length === 0 && <p className="profile-muted">No saved addresses yet. Your first address can be added during checkout.</p>}{addresses?.map((a) => <div className="saved-address" key={a.id}><strong>{a.label}</strong><p>{a.line1}, {a.area}, {a.city} {a.pincode}</p></div>)}</section></div>
    </main>
  );
}
