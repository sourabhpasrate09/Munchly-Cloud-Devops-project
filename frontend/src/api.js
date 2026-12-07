export const TOKEN_KEY = 'munchly_token';

export class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

async function request(path, { method = 'GET', body, auth = true } = {}) {
  const headers = { 'Content-Type': 'application/json' };
  const token = localStorage.getItem(TOKEN_KEY);
  if (auth && token) headers.Authorization = `Bearer ${token}`;

  let res;
  try {
    res = await fetch(`/api${path}`, { method, headers, body: body ? JSON.stringify(body) : undefined });
  } catch {
    throw new ApiError(0, 'Cannot reach the server. Check that the backend is running.');
  }

  if (!res.ok) {
    let message = '';
    try {
      message = (await res.json()).message || '';
    } catch {
      /* empty body */
    }
    if (res.status === 401 && token && auth) {
      window.dispatchEvent(new Event('munchly:unauthorized'));
      message = 'Your session expired. Please sign in again.';
    }
    if (message.startsWith('Validation failed')) message = 'Please check the details you entered.';
    throw new ApiError(res.status, message || 'Something went wrong. Please try again.');
  }
  return res.status === 204 ? null : res.json();
}

const qs = (params) => new URLSearchParams(params).toString();

export const api = {
  // auth and profile
  register: (body) => request('/auth/register', { method: 'POST', body, auth: false }),
  login: (body) => request('/auth/login', { method: 'POST', body, auth: false }),
  me: () => request('/users/me'),
  addresses: () => request('/users/me/addresses'),
  addAddress: (body) => request('/users/me/addresses', { method: 'POST', body }),
  deleteAddress: (id) => request(`/users/me/addresses/${id}`, { method: 'DELETE' }),
  // restaurants
  restaurants: (params) => request(`/restaurants?${qs(params)}`, { auth: false }),
  cuisines: () => request('/restaurants/cuisines', { auth: false }),
  restaurant: (id) => request(`/restaurants/${id}`, { auth: false }),
  // orders and delivery
  placeOrder: (body) => request('/orders', { method: 'POST', body }),
  orders: () => request('/orders'),
  order: (id) => request(`/orders/${id}`),
  tracking: (orderId) => request(`/orders/${orderId}/tracking`),
};
