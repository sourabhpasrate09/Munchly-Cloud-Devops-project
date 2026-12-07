import { useEffect, useState } from 'react';
import { ArrowRight, Download, Play, Search } from 'lucide-react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api.js';
import { categories, previewRestaurants } from '../data.js';
import RestaurantCard from '../components/RestaurantCard.jsx';

function AppDownloadBanner() {
  return (
    <section className="app-download-banner">
      <div className="app-download-copy">
        <span className="app-download-kicker"><Download size={14} /> MUNCHLY ON THE GO</span>
        <h2>Download Our App</h2>
        <p>Get faster ordering, exclusive offers and real-time order tracking.</p>
        <div className="app-store-links">
          <span className="store-badge"><Play size={19} fill="currentColor" /><span><small>GET IT ON</small><strong>Google Play</strong></span></span>
          <span className="store-badge apple-store"><span className="apple-symbol">●</span><span><small>Download on the</small><strong>App Store</strong></span></span>
        </div>
      </div>
      <div className="app-phone-art" aria-hidden="true"><div className="phone-screen"><span className="phone-brand">✦ Munchly</span><img src="/images/hero-burger-fries-cola.jpg" alt=""/><span className="phone-order">Order delicious food</span><span className="phone-cta">Order now</span></div></div>
      <div className="app-banner-orbit orbit-one" /><div className="app-banner-orbit orbit-two" />
    </section>
  );
}

export default function Home() {
  const navigate = useNavigate();
  const [list, setList] = useState(null);
  const [apiUnavailable, setApiUnavailable] = useState(false);
  const [mobileSearch, setMobileSearch] = useState('');

  useEffect(() => {
    let alive = true;
    api.restaurants({ q: '', cuisine: '', veg: false, minRating: 0, sort: 'rating' })
      .then((data) => { if (alive) { setList(data); setApiUnavailable(false); } })
      .catch(() => { if (alive) { setList([]); setApiUnavailable(true); } });
    return () => { alive = false; };
  }, []);

  const displayed = list?.length ? list.slice(0, 4) : previewRestaurants;
  return (
    <main className="public-home">
      <section className="marketing-hero">
        <div className="marketing-hero-copy">
          <h1>Order food from your<br/><span>favorite restaurants</span></h1>
          <p>Fresh food <b>•</b> Fast delivery <b>•</b> Great offers</p>
          <button className="primary-cta" onClick={() => navigate('/restaurants')}>Explore Restaurants <ArrowRight size={20}/></button>
        </div>
        <div className="marketing-hero-image" role="img" aria-label="Burger, fries and cola" />
      </section>
      <form className="mobile-home-search" onSubmit={(e) => { e.preventDefault(); navigate(`/restaurants${mobileSearch.trim() ? `?q=${encodeURIComponent(mobileSearch.trim())}` : ''}`); }}>
        <Search size={19}/><input value={mobileSearch} onChange={(e) => setMobileSearch(e.target.value)} placeholder="Search for restaurants or dishes..." aria-label="Search restaurants or dishes"/><button aria-label="Search"><ArrowRight size={17}/></button>
      </form>

      <section className="category-strip" aria-label="Food categories">
        {categories.map((c) => <Link key={c.label} to={`/restaurants?cuisine=${encodeURIComponent(c.query)}`} className="category-tile"><span className="category-image"><img src={c.image} alt="" /></span><strong>{c.label}</strong></Link>)}
      </section>

      <section className="home-popular" id="popular-restaurants">
        <div className="section-heading"><div><span className="section-eyebrow">GOOD FOOD, CLOSE BY</span><h2>Popular Restaurants</h2></div><Link to="/restaurants" className="see-all">See All <ArrowRight size={18}/></Link></div>
        <div className="popular-grid">{displayed.map((r) => <RestaurantCard key={r.id || r.name} r={r}/>)}</div>
        {apiUnavailable && <p className="preview-note">Showing the Munchly sample catalogue preview. Start the backend services to load live restaurant data and place orders.</p>}
      </section>
      <AppDownloadBanner />
    </main>
  );
}
