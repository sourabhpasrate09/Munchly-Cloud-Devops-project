import { Link } from 'react-router-dom';
import { Clock, Star } from 'lucide-react';
import FoodArt from './FoodArt.jsx';
import { money } from '../utils.js';

export default function RestaurantCard({ r, compact = false }) {
  const target = r.id ? `/restaurant/${r.id}` : `/restaurants?q=${encodeURIComponent(r.name)}`;
  return (
    <Link to={target} className={`rcard ${compact ? 'rcard-compact' : ''}`}>
      <div className="rcard-media">
        <FoodArt emoji={r.emoji} accent={r.accent} imageUrl={r.imageUrl} alt={r.name} />
        {r.offer && <span className="offer-ribbon">{r.offer}</span>}
        {r.pureVeg && <span className="pill-veg">Pure veg</span>}
        <span className="rating"><Star size={12} fill="currentColor" /> {Number(r.rating || 0).toFixed(1)}</span>
      </div>
      <div className="rcard-body">
        <div className="rcard-top"><h3>{r.name}</h3></div>
        <p className="muted clamp">{(r.cuisines || []).join(' • ')}</p>
        <p className="rcard-meta"><span><Clock size={14} /> {r.deliveryMins}–{r.deliveryMins + 8} min</span><span>{money(r.costForTwo)} for two</span></p>
      </div>
    </Link>
  );
}
