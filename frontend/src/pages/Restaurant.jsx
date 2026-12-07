import { useEffect, useMemo, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Clock, MapPin, Star, Truck } from 'lucide-react';
import { api } from '../api.js';
import { useCart } from '../context/CartContext.jsx';
import CartPanel from '../components/CartPanel.jsx';
import FoodArt from '../components/FoodArt.jsx';
import Qty from '../components/Qty.jsx';
import VegMark from '../components/VegMark.jsx';
import { bill, money } from '../utils.js';

const cuisineFallback = (r) => {
  const c = (r?.cuisines || []).join(' ').toLowerCase();
  if (c.includes('biryani')) return '/images/category-biryani.jpg';
  if (c.includes('pizza')) return '/images/category-pizza.jpg';
  if (c.includes('burger')) return '/images/category-burger.jpg';
  if (c.includes('south indian')) return '/images/category-south-indian.jpg';
  if (c.includes('chinese') || c.includes('asian')) return '/images/category-chinese.jpg';
  if (c.includes('dessert')) return '/images/category-desserts.jpg';
  return '/images/category-north-indian.jpg';
};

export default function Restaurant() {
  const { id } = useParams();
  const cart = useCart();
  const [r, setR] = useState(null);
  const [error, setError] = useState('');
  const [vegOnly, setVegOnly] = useState(false);
  const [pending, setPending] = useState(null);

  useEffect(() => {
    setR(null);
    setError('');
    api.restaurant(id).then(setR).catch((e) => setError(e.message));
  }, [id]);

  const sections = useMemo(() => {
    if (!r) return [];
    const map = new Map();
    r.menu.filter((m) => !vegOnly || m.veg).forEach((m) => {
      if (!map.has(m.category)) map.set(m.category, []);
      map.get(m.category).push(m);
    });
    return [...map.entries()];
  }, [r, vegOnly]);

  if (error) return <main className="container"><div className="alert alert-bad">{error}</div><Link to="/restaurants" className="back"><ArrowLeft size={16}/> Back to restaurants</Link></main>;
  if (!r) return <main className="container"><div className="skeleton" style={{height:260}}/></main>;

  const here = cart.state.restaurant?.id === r.id;
  const qtyOf = (itemId) => (here ? cart.state.items[itemId]?.qty || 0 : 0);
  const restaurantMeta = { id: r.id, name: r.name, emoji: r.emoji, accent: r.accent };
  const onAdd = (item) => { if (!cart.add(restaurantMeta, item)) setPending(item); };
  const cartTotal = bill(cart.subtotal).subtotal;

  return (
    <main className="restaurant-page">
      <Link to="/restaurants" className="back restaurant-back"><ArrowLeft size={16}/> All restaurants</Link>
      <section className="restaurant-banner">
        <div className="restaurant-banner-image"><FoodArt className="restaurant-cover-art" emoji={r.emoji} accent={r.accent} imageUrl={r.imageUrl} fallbackImage={cuisineFallback(r)} alt={r.name}/></div>
        <div className="restaurant-banner-info">
          <span className="section-eyebrow">MUNCHLY RESTAURANT</span>
          <h1>{r.name}</h1>
          <p className="muted">{r.cuisines.join(' • ')}</p>
          <div className="restaurant-facts"><span className="fact-rating"><Star size={15} fill="currentColor"/> {r.rating.toFixed(1)}</span><span><Clock size={16}/> {r.deliveryMins}–{r.deliveryMins + 8} min</span><span><Truck size={16}/> {money(r.costForTwo)} for two</span><span><MapPin size={16}/> {r.area}</span></div>
          {r.offer && <div className="offer-strip">{r.offer}</div>}
        </div>
      </section>

      <div className="menu-toolbar"><div><span className="section-eyebrow">FRESH FROM THE KITCHEN</span><h2>Explore the Menu</h2></div>{!r.pureVeg && <label className="switch"><input type="checkbox" checked={vegOnly} onChange={(e) => setVegOnly(e.target.checked)}/><span>Veg only</span></label>}</div>
      <div className="menu-layout">
        <nav className="cat-nav" aria-label="Menu categories">{sections.map(([cat, items]) => <a key={cat} href={`#cat-${cat.replace(/\W+/g, '-')}`}>{cat}<small>{items.length}</small></a>)}</nav>
        <div className="menu">
          {sections.map(([cat, items]) => <section key={cat} id={`cat-${cat.replace(/\W+/g, '-')}`} className="menu-section"><h3>{cat}</h3>
            {items.map((m) => <article key={m.id} className="dish-card">
              <div className="dish-card-image"><FoodArt className="dish-art" emoji={m.emoji} accent={r.accent} imageUrl={m.imageUrl} alt={m.name}/></div>
              <div className="dish-card-content"><div className="dish-labels"><VegMark veg={m.veg}/>{m.bestseller && <span className="tag-best">Bestseller</span>}</div><h4>{m.name}</h4><p className="dish-price">{money(m.price)}</p><p className="muted dish-description">{m.description}</p>
                <div className="dish-actions">{qtyOf(m.id) === 0 ? <button className="add-btn" onClick={() => onAdd(m)}>Add <span>+</span></button> : <div className="add-qty"><Qty qty={qtyOf(m.id)} onDec={() => cart.dec(m.id)} onInc={() => onAdd(m)}/></div>}</div>
              </div>
            </article>)}
          </section>)}
          {sections.length === 0 && <p className="muted">No veg dishes match here.</p>}
        </div>
        <div className="menu-cart"><CartPanel/></div>
      </div>
      {cart.count > 0 && <Link to="/checkout" className="cart-bar"><span>{cart.count} item{cart.count > 1 ? 's' : ''} | {money(cartTotal)}</span><strong>View cart</strong></Link>}
      {pending && <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="swap-title"><div className="modal"><h3 id="swap-title">Start a new cart?</h3><p className="muted">Your cart has items from {cart.state.restaurant.name}. You can only order from one restaurant at a time.</p><div className="modal-actions"><button className="btn btn-ghost" onClick={() => setPending(null)}>Keep current cart</button><button className="btn btn-primary" onClick={() => { cart.startNew(restaurantMeta, pending); setPending(null); }}>Start new cart</button></div></div></div>}
    </main>
  );
}
