import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Banknote, CreditCard, MapPin, Smartphone, Trash2 } from 'lucide-react';
import { api } from '../api.js';
import { useCart } from '../context/CartContext.jsx';
import Qty from '../components/Qty.jsx';
import VegMark from '../components/VegMark.jsx';
import { bill, money } from '../utils.js';

const METHODS = [
  { id: 'UPI', label: 'UPI', hint: 'Pay with any UPI app', icon: Smartphone },
  { id: 'CARD', label: 'Credit or debit card', hint: 'Visa, Mastercard, RuPay', icon: CreditCard },
  { id: 'COD', label: 'Cash on delivery', hint: 'Pay your rider at the door', icon: Banknote },
];
const LABELS = ['Home', 'Work', 'Other'];
const emptyForm = { label: 'Home', line1: '', area: '', city: '', pincode: '' };

const formatAddress = (a) => `${a.label}: ${a.line1}, ${a.area}, ${a.city} ${a.pincode}`;

export default function Checkout() {
  const { state, lines, subtotal, add, dec, clear } = useCart();
  const navigate = useNavigate();
  const [addresses, setAddresses] = useState(null);
  const [addressId, setAddressId] = useState(null);
  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState(emptyForm);
  const [method, setMethod] = useState('UPI');
  const [placing, setPlacing] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    api.addresses().then((list) => {
      setAddresses(list);
      if (list.length) setAddressId(list[0].id);
      else setShowForm(true);
    }).catch((e) => setError(e.message));
  }, []);

  if (lines.length === 0) {
    return (
      <main className="container narrow">
        <div className="empty">
          <h3>Your cart is empty</h3>
          <p className="muted">Pick a restaurant and add a few dishes to get started.</p>
          <Link to="/" className="btn btn-primary">Browse restaurants</Link>
        </div>
      </main>
    );
  }

  const b = bill(subtotal);
  const selected = addresses?.find((a) => a.id === addressId);

  const saveAddress = async (e) => {
    e.preventDefault();
    setError('');
    try {
      const created = await api.addAddress(form);
      setAddresses([created, ...(addresses || [])]);
      setAddressId(created.id);
      setForm(emptyForm);
      setShowForm(false);
    } catch (err) {
      setError(err.message);
    }
  };

  const removeAddress = async (id) => {
    await api.deleteAddress(id).catch(() => {});
    const rest = addresses.filter((a) => a.id !== id);
    setAddresses(rest);
    if (addressId === id) setAddressId(rest[0]?.id ?? null);
    if (rest.length === 0) setShowForm(true);
  };

  const placeOrder = async () => {
    setPlacing(true);
    setError('');
    try {
      const order = await api.placeOrder({
        restaurantId: state.restaurant.id,
        items: lines.map((l) => ({ itemId: l.id, quantity: l.qty })),
        deliveryAddress: formatAddress(selected),
        paymentMethod: method,
      });
      clear();
      navigate(`/orders/${order.id}`);
    } catch (err) {
      setError(err.message);
      setPlacing(false);
    }
  };

  return (
    <main className="container">
      <h1 className="page-title">Checkout</h1>
      {error && <div className="alert alert-bad" role="alert">{error}</div>}

      <div className="checkout-layout">
        <div className="checkout-steps">
          <section className="card">
            <h2><span className="step-num">1</span> Delivery address</h2>
            {addresses === null && <div className="skeleton" style={{ height: 80 }} />}
            {addresses?.map((a) => (
              <label key={a.id} className={`radio-card ${addressId === a.id ? 'selected' : ''}`}>
                <input type="radio" name="address" checked={addressId === a.id} onChange={() => setAddressId(a.id)} />
                <MapPin size={20} />
                <span className="radio-text">
                  <strong>{a.label}</strong>
                  <span className="muted">{a.line1}, {a.area}, {a.city} {a.pincode}</span>
                </span>
                <button type="button" className="icon-btn" onClick={() => removeAddress(a.id)} aria-label={`Delete ${a.label} address`}>
                  <Trash2 size={16} />
                </button>
              </label>
            ))}
            {!showForm && addresses && (
              <button className="btn btn-ghost" onClick={() => setShowForm(true)}>Add a new address</button>
            )}
            {showForm && (
              <form className="addr-form" onSubmit={saveAddress}>
                <div className="chips">
                  {LABELS.map((l) => (
                    <button type="button" key={l} className={`chip ${form.label === l ? 'active' : ''}`} onClick={() => setForm({ ...form, label: l })}>{l}</button>
                  ))}
                </div>
                <input required placeholder="Flat, building and street" value={form.line1} onChange={(e) => setForm({ ...form, line1: e.target.value })} />
                <div className="row">
                  <input required placeholder="Area" value={form.area} onChange={(e) => setForm({ ...form, area: e.target.value })} />
                  <input required placeholder="City" value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} />
                  <input required placeholder="Pincode" inputMode="numeric" pattern="[0-9]{6}" title="6 digit pincode" value={form.pincode} onChange={(e) => setForm({ ...form, pincode: e.target.value })} />
                </div>
                <div className="row-actions">
                  <button className="btn btn-primary" type="submit">Save address</button>
                  {addresses?.length > 0 && <button type="button" className="btn btn-ghost" onClick={() => setShowForm(false)}>Cancel</button>}
                </div>
              </form>
            )}
          </section>

          <section className="card">
            <h2><span className="step-num">2</span> Payment</h2>
            {METHODS.map(({ id, label, hint, icon: Icon }) => (
              <label key={id} className={`radio-card ${method === id ? 'selected' : ''}`}>
                <input type="radio" name="method" checked={method === id} onChange={() => setMethod(id)} />
                <Icon size={20} />
                <span className="radio-text"><strong>{label}</strong><span className="muted">{hint}</span></span>
              </label>
            ))}
            <p className="muted small">Demo payments only: no real money moves.</p>
          </section>
        </div>

        <aside className="card summary">
          <h2>Order summary</h2>
          <p className="muted">from {state.restaurant.name}</p>
          <ul className="cart-lines">
            {lines.map((l) => (
              <li key={l.id}>
                <VegMark veg={l.veg} />
                <span className="cart-line-name">{l.name}</span>
                <Qty small qty={l.qty} onDec={() => dec(l.id)} onInc={() => add(state.restaurant, l)} />
                <span className="cart-line-price">{money(l.price * l.qty)}</span>
              </li>
            ))}
          </ul>
          <div className="bill-row"><span>Item total</span><span>{money(b.subtotal)}</span></div>
          <div className="bill-row"><span>Delivery fee</span><span>{b.fee === 0 ? 'Free' : money(b.fee)}</span></div>
          <div className="bill-row"><span>Taxes (5%)</span><span>{money(b.taxes)}</span></div>
          <div className="bill-row total"><span>To pay</span><span>{money(b.total)}</span></div>
          <button className="btn btn-primary btn-block btn-lg" disabled={!selected || placing} onClick={placeOrder}>
            {placing ? 'Placing your order...' : `Place order | ${money(b.total)}`}
          </button>
          {!selected && <p className="muted small">Choose or add a delivery address to continue.</p>}
        </aside>
      </div>
    </main>
  );
}
