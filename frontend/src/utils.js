export const money = (n) =>
  '₹' + Number(n).toLocaleString('en-IN', { maximumFractionDigits: 2 });

// Mirrors the pricing rules in order-service (Billing.java). The server is the source of truth.
export const bill = (subtotal) => {
  const fee = subtotal >= 400 ? 0 : 40;
  const taxes = Math.round(subtotal * 0.05 * 100) / 100;
  return { subtotal, fee, taxes, total: Math.round((subtotal + fee + taxes) * 100) / 100 };
};

export const initials = (name = '') =>
  name.split(' ').filter(Boolean).slice(0, 2).map((s) => s[0].toUpperCase()).join('');

export const formatDate = (iso) =>
  new Date(iso).toLocaleString('en-IN', { day: 'numeric', month: 'short', hour: 'numeric', minute: '2-digit' });

export const CUISINE_EMOJI = {
  'North Indian': '🍛',
  Biryani: '🍚',
  Pizza: '🍕',
  Italian: '🍝',
  Burgers: '🍔',
  'Fast Food': '🍟',
  Asian: '🍜',
  Chinese: '🥡',
  'South Indian': '🥞',
  Healthy: '🥗',
  Salads: '🥬',
  Desserts: '🍰',
  Beverages: '🧋',
};

export const STATUS = {
  PENDING: { label: 'Pending', tone: 'warn' },
  PAYMENT_FAILED: { label: 'Payment failed', tone: 'bad' },
  CONFIRMED: { label: 'Confirmed', tone: 'info' },
  PREPARING: { label: 'Preparing', tone: 'info' },
  OUT_FOR_DELIVERY: { label: 'On the way', tone: 'info' },
  DELIVERED: { label: 'Delivered', tone: 'ok' },
};
