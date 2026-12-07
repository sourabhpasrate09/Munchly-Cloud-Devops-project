import { useEffect, useState } from 'react';
import { Search, ArrowRight } from 'lucide-react';
import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../api.js';
import RestaurantCard from '../components/RestaurantCard.jsx';
import { previewRestaurants, categories } from '../data.js';

export default function Restaurants() {
  const [params, setParams] = useSearchParams();
  const [q, setQ] = useState(params.get('q') || '');
  const [cuisine, setCuisine] = useState(params.get('cuisine') || '');
  const [veg, setVeg] = useState(false);
  const [minRating, setMinRating] = useState(false);
  const [sort, setSort] = useState('rating');
  const [restaurants, setRestaurants] = useState(null);
  const [offline, setOffline] = useState(false);
  useEffect(() => { setQ(params.get('q') || ''); setCuisine(params.get('cuisine') || ''); }, [params]);
  useEffect(() => {
    let alive = true;
    const timer = setTimeout(() => {
      api.restaurants({ q, cuisine, veg, minRating: minRating ? 4 : 0, sort })
        .then((data) => { if (alive) { setRestaurants(data); setOffline(false); } })
        .catch(() => { if (alive) { setRestaurants([]); setOffline(true); } });
    }, 200);
    return () => { alive = false; clearTimeout(timer); };
  }, [q, cuisine, veg, minRating, sort]);
  const previewMatches = previewRestaurants.filter((r) => {
    const haystack = `${r.name} ${(r.cuisines || []).join(' ')}`.toLowerCase();
    return (!q || haystack.includes(q.toLowerCase()))
      && (!cuisine || (r.cuisines || []).some((c) => c.toLowerCase() === cuisine.toLowerCase()))
      && (!veg || r.pureVeg)
      && (!minRating || r.rating >= 4);
  });
  const shown = restaurants?.length ? restaurants : (offline ? previewMatches : []);
  const chooseCuisine = (value) => { const next = cuisine === value ? '' : value; setCuisine(next); setQ(''); setParams(next ? { cuisine: next } : {}, { replace: true }); };

  return (
    <main className="listing-page">
      <div className="listing-intro"><div><span className="section-eyebrow">YOUR NEXT GREAT MEAL</span><h1>Restaurants near you</h1><p>Explore great food, discover local favorites and find your next order.</p></div><div className="listing-intro-art">🍽️</div></div>
      <div className="listing-toolbar">
        <label className="listing-search"><Search size={19}/><input value={q} onChange={(e) => { setQ(e.target.value); setParams(e.target.value ? { q: e.target.value } : {}, { replace: true }); }} placeholder="Search restaurants or dishes..."/></label>
        <div className="listing-controls"><button className={veg ? 'filter-pill active' : 'filter-pill'} onClick={() => setVeg(!veg)}>Pure veg</button><button className={minRating ? 'filter-pill active' : 'filter-pill'} onClick={() => setMinRating(!minRating)}>Rated 4.0+</button><select value={sort} onChange={(e) => setSort(e.target.value)} aria-label="Sort restaurants"><option value="rating">Top rated</option><option value="time">Fastest delivery</option><option value="cost">Cost: low to high</option></select></div>
      </div>
      <div className="listing-cuisines"><button className={!cuisine ? 'cuisine-chip active' : 'cuisine-chip'} onClick={() => setCuisine('')}>All cuisines</button>{categories.map((c) => <button key={c.label} className={cuisine === c.query ? 'cuisine-chip active' : 'cuisine-chip'} onClick={() => chooseCuisine(c.query)}>{c.label}</button>)}</div>
      <div className="listing-results-heading"><h2>{q ? `Results for “${q}”` : cuisine || 'Popular around you'}</h2><span>{shown.length} places</span></div>
      {shown.length > 0 ? <div className="listing-grid">{shown.map((r) => <RestaurantCard key={r.id || r.name} r={r}/>)}</div> : restaurants === null ? <div className="home-loading">Finding restaurants near you…</div> : <div className="listing-empty"><span>🍴</span><h3>No restaurants found</h3><p>{offline ? 'Connect the Munchly backend to load live restaurant listings.' : 'Try another search or remove a filter.'}</p><Link to="/" className="text-link">Back to home <ArrowRight size={16}/></Link></div>}
      {offline && shown.length > 0 && <p className="preview-note">Showing sample catalogue cards from the project seed data. Live results replace these when the API is available.</p>}
    </main>
  );
}
