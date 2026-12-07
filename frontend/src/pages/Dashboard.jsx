import { useEffect, useState } from 'react';
import { ArrowRight, Search } from 'lucide-react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../context/AuthContext.jsx';
import { categories, previewRestaurants } from '../data.js';
import RestaurantCard from '../components/RestaurantCard.jsx';

export default function Dashboard() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [restaurants, setRestaurants] = useState(null);
  const [search, setSearch] = useState('');
  const [offline, setOffline] = useState(false);
  useEffect(() => {
    let alive = true;
    api.restaurants({ q: '', cuisine: '', veg: false, minRating: 0, sort: 'rating' })
      .then((data) => { if (alive) { setRestaurants(data); setOffline(false); } })
      .catch(() => { if (alive) { setRestaurants([]); setOffline(true); } });
    return () => { alive = false; };
  }, []);
  const submit = (e) => { e.preventDefault(); navigate(`/restaurants${search.trim() ? `?q=${encodeURIComponent(search.trim())}` : ''}`); };
  const displayed = restaurants?.length ? restaurants.slice(0, 6) : previewRestaurants;

  return (
    <main className="customer-dashboard">
      <section className="dashboard-hero">
        <div className="dashboard-hero-copy">
          <span className="dashboard-greeting">GOOD TO SEE YOU, {user?.name?.split(' ')[0]?.toUpperCase() || 'FOODIE'}</span>
          <h1>Delicious food,<br/>delivered to your doorstep.</h1>
          <p>Order from your favorite restaurants near you.</p>
          <form className="dashboard-search" onSubmit={submit}><Search size={19}/><input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Search for restaurants or food..."/><button aria-label="Search"><ArrowRight size={18}/></button></form>
        </div>
        <div className="dashboard-hero-image" role="img" aria-label="Burger meal with fries and cola"/>
      </section>

      <section className="dashboard-restaurants">
        <div className="section-heading"><div><span className="section-eyebrow">PICKED FOR YOU</span><h2>Restaurants Near You</h2></div><Link to="/restaurants" className="see-all">View All <ArrowRight size={18}/></Link></div>
        <div className="dashboard-grid">{displayed.map((r) => <RestaurantCard key={r.id || r.name} r={r} compact/>)}</div>
        {offline && <p className="preview-note">Sample catalogue preview. Live menus and ordering will load when the backend is connected.</p>}
      </section>

      <section className="dashboard-cuisines">
        <div className="section-heading"><div><span className="section-eyebrow">FIND YOUR CRAVING</span><h2>Explore by Cuisine</h2></div></div>
        <div className="dashboard-cuisine-grid">{categories.slice(1, 7).map((c) => <Link to={`/restaurants?cuisine=${encodeURIComponent(c.query)}`} key={c.label} className="dashboard-cuisine"><img src={c.image} alt=""/><strong>{c.label}</strong></Link>)}</div>
      </section>
    </main>
  );
}
