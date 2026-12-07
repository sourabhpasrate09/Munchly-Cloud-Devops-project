import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Check, Star } from 'lucide-react';
import { api } from '../api.js';
import { formatDate, initials, money } from '../utils.js';

const STAGES = [
  { title: 'Order confirmed', text: 'The restaurant has your order.' },
  { title: 'Preparing your food', text: 'The kitchen is cooking it fresh.' },
  { title: 'On the way', text: 'Your rider is heading to you.' },
  { title: 'Delivered', text: 'Enjoy your meal.' },
];
const FINISHED = ['DELIVERED', 'PAYMENT_FAILED'];

export default function OrderTracking() {
  const { id } = useParams();
  const [order, setOrder] = useState(null);
  const [track, setTrack] = useState(null);
  const [error, setError] = useState('');

  // Poll every 3 seconds until the order is delivered (or never got paid).
  useEffect(() => {
    let stopped = false;
    let timer;
    const load = async () => {
      try {
        const [o, t] = await Promise.all([api.order(id), api.tracking(id).catch(() => null)]);
        if (stopped) return;
        setOrder(o);
        setTrack(t);
        setError('');
        if (!FINISHED.includes(o.status)) timer = setTimeout(load, 3000);
      } catch (e) {
        if (!stopped) setError(e.message);
      }
    };
    load();
    return () => {
      stopped = true;
      clearTimeout(timer);
    };
  }, [id]);

  if (error) {
    return (
      <main className="container narrow">
        <div className="alert alert-bad">{error}</div>
        <Link to="/orders" className="back"><ArrowLeft size={16} /> All orders</Link>
      </main>
    );
  }
  if (!order) return <main className="container"><div className="skeleton" style={{ height: 320 }} /></main>;

  const stage = track ? track.stageIndex : 0;
  const delivered = stage === 3;
  const failed = order.status === 'PAYMENT_FAILED';

  return (
    <main className="container">
      <Link to="/orders" className="back"><ArrowLeft size={16} /> All orders</Link>

      <div className="track-grid">
        <section className="card tracker">
          <p className="muted">Order #{order.id} from {order.restaurantName}</p>

          {failed ? (
            <div className="alert alert-bad">Payment did not go through, so this order was not placed.</div>
          ) : !track ? (
            <>
              <h1 className="eta-text">Finding a rider</h1>
              <p className="muted">Your order is confirmed. A delivery partner is being assigned.</p>
            </>
          ) : (
            <>
              <div className="eta">
                {delivered ? <h1>Delivered</h1> : (<><h1>{track.etaMinutes}</h1><span>min away</span></>)}
              </div>
              <h2>{STAGES[stage].title}</h2>
              <p className="muted">{STAGES[stage].text}</p>

              <div className="route" aria-hidden="true">
                <span className="route-node">{order.restaurantEmoji}</span>
                <div className="route-road">
                  <span className="rider" style={{ left: `${track.routeProgress * 100}%` }}>
                    {track.partnerVehicle === 'Bike' ? '🏍️' : '🛵'}
                  </span>
                </div>
                <span className="route-node">🏠</span>
              </div>

              <ol className="stepper">
                {STAGES.map((s, i) => {
                  const done = i < stage || delivered;
                  const current = i === stage && !delivered;
                  return (
                    <li key={s.title} className={done ? 'done' : current ? 'current' : ''}>
                      <span className="dot">{done && <Check size={14} />}</span>
                      <span><strong>{s.title}</strong></span>
                    </li>
                  );
                })}
              </ol>

              <div className="partner">
                <span className="avatar lg">{initials(track.partnerName)}</span>
                <div>
                  <strong>{track.partnerName}</strong>
                  <p className="muted">{track.partnerVehicle} rider</p>
                </div>
                <span className="rating"><Star size={12} fill="currentColor" /> {track.partnerRating.toFixed(1)}</span>
              </div>
            </>
          )}
        </section>

        <aside className="card details">
          <h2>Order details</h2>
          <p className="muted">Placed {formatDate(order.createdAt)}</p>
          <ul className="cart-lines">
            {order.items.map((i) => (
              <li key={i.itemId}>
                <span className="cart-line-name">{i.quantity} x {i.name}</span>
                <span className="cart-line-price">{money(i.price * i.quantity)}</span>
              </li>
            ))}
          </ul>
          <div className="bill-row"><span>Item total</span><span>{money(order.subtotal)}</span></div>
          <div className="bill-row"><span>Delivery fee</span><span>{order.deliveryFee === 0 ? 'Free' : money(order.deliveryFee)}</span></div>
          <div className="bill-row"><span>Taxes</span><span>{money(order.taxes)}</span></div>
          <div className="bill-row total"><span>Total</span><span>{money(order.total)}</span></div>
          <dl className="facts">
            <dt>Delivering to</dt><dd>{order.deliveryAddress}</dd>
            <dt>Payment</dt><dd>{order.paymentMethod} ({order.paymentStatus === 'PENDING_COLLECTION' ? 'pay on delivery' : order.paymentStatus?.toLowerCase()})</dd>
            {order.paymentRef && (<><dt>Reference</dt><dd>{order.paymentRef}</dd></>)}
          </dl>
        </aside>
      </div>
    </main>
  );
}
