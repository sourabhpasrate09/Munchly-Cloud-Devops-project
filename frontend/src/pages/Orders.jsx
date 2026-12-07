import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import FoodArt from '../components/FoodArt.jsx';
import { formatDate, money, STATUS } from '../utils.js';

export default function Orders() {
  const [orders, setOrders] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    api.orders().then(setOrders).catch((e) => setError(e.message));
  }, []);

  return (
    <main className="container narrow">
      <h1 className="page-title">Your orders</h1>
      {error && <div className="alert alert-bad">{error}</div>}
      {orders === null && !error && <div className="skeleton" style={{ height: 120 }} />}

      {orders && orders.length === 0 && (
        <div className="empty">
          <h3>No orders yet</h3>
          <p className="muted">When you place an order it shows up here, with live tracking.</p>
          <Link to="/" className="btn btn-primary">Find something to eat</Link>
        </div>
      )}

      <div className="order-list">
        {orders?.map((o) => {
          const s = STATUS[o.status] || { label: o.status, tone: 'info' };
          return (
            <Link key={o.id} to={`/orders/${o.id}`} className="order-row card">
              <FoodArt className="order-art" emoji={o.restaurantEmoji} accent={o.restaurantAccent} />
              <div className="order-info">
                <div className="order-top">
                  <h3>{o.restaurantName}</h3>
                  <span className={`status status-${s.tone}`}>{s.label}</span>
                </div>
                <p className="muted clamp">{o.items.map((i) => `${i.quantity} x ${i.name}`).join(', ')}</p>
                <p className="order-meta">
                  <span>{formatDate(o.createdAt)}</span>
                  <strong>{money(o.total)}</strong>
                </p>
              </div>
            </Link>
          );
        })}
      </div>
    </main>
  );
}
