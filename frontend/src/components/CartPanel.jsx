import { Link } from 'react-router-dom';
import { ShoppingBag } from 'lucide-react';
import { useCart } from '../context/CartContext.jsx';
import { bill, money } from '../utils.js';
import Qty from './Qty.jsx';
import VegMark from './VegMark.jsx';

export default function CartPanel() {
  const { state, lines, subtotal, add, dec } = useCart();

  if (lines.length === 0) {
    return (
      <aside className="cart-panel empty-cart">
        <ShoppingBag size={34} />
        <h3>Your cart is empty</h3>
        <p className="muted">Add something delicious from the menu.</p>
      </aside>
    );
  }

  const b = bill(subtotal);
  return (
    <aside className="cart-panel">
      <h3>Your cart</h3>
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
      <div className="bill-row muted">
        <span>{b.fee === 0 ? 'Delivery (free over ₹400)' : 'Delivery fee'}</span>
        <span>{b.fee === 0 ? 'Free' : money(b.fee)}</span>
      </div>
      <Link to="/checkout" className="btn btn-primary btn-block">Go to checkout</Link>
    </aside>
  );
}
