// Thin fetch wrapper for the Book Worm API. The JWT lives in localStorage and is sent as a Bearer token.
const BASE = '/api/v1';
const TOKEN_KEY = 'bw_token';

export const getToken = () => localStorage.getItem(TOKEN_KEY);
export const setToken = (t) => (t ? localStorage.setItem(TOKEN_KEY, t) : localStorage.removeItem(TOKEN_KEY));

export class ApiError extends Error {
  constructor(status, body) {
    super(body?.message || `Request failed (${status})`);
    this.status = status;
    this.code = body?.code;
    this.details = body?.details;
  }
}

async function request(method, path, { body, params, headers } = {}) {
  const url = new URL(BASE + path, window.location.origin);
  Object.entries(params || {}).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') url.searchParams.set(k, v);
  });
  const h = { Accept: 'application/json', ...headers };
  if (body !== undefined) h['Content-Type'] = 'application/json';
  const token = getToken();
  if (token) h.Authorization = `Bearer ${token}`;

  const res = await fetch(url, { method, headers: h, body: body !== undefined ? JSON.stringify(body) : undefined });
  const text = await res.text();
  const data = text ? JSON.parse(text) : null;
  if (!res.ok) {
    if (res.status === 401 && token) {
      setToken(null);
      window.dispatchEvent(new Event('bw-logout'));
    }
    throw new ApiError(res.status, data);
  }
  return data;
}

export const api = {
  // auth & profile
  login: (email, password) => request('POST', '/auth/login', { body: { email, password } }),
  register: (b) => request('POST', '/auth/register', { body: b }),
  me: () => request('GET', '/users/me'),
  addresses: () => request('GET', '/users/me/addresses'),
  addAddress: (b) => request('POST', '/users/me/addresses', { body: b }),
  giftPoints: () => request('GET', '/users/me/gift-points'),
  // catalogue
  categories: () => request('GET', '/categories'),
  books: (params) => request('GET', '/books', { params }),
  book: (id) => request('GET', `/books/${id}`),
  related: (id) => request('GET', `/books/${id}/related`),
  bestsellers: () => request('GET', '/books/sections/bestsellers'),
  newLaunches: () => request('GET', '/books/sections/new-launches'),
  recommendations: () => request('GET', '/recommendations'),
  authors: () => request('GET', '/authors'),
  author: (id) => request('GET', `/authors/${id}`),
  reviews: (id, params) => request('GET', `/books/${id}/reviews`, { params }),
  addReview: (id, b) => request('POST', `/books/${id}/reviews`, { body: b }),
  // wishlist
  wishlist: () => request('GET', '/wishlist'),
  addWish: (id) => request('POST', `/wishlist/${id}`),
  removeWish: (id) => request('DELETE', `/wishlist/${id}`),
  // cart
  cart: () => request('GET', '/cart'),
  addToCart: (bookId, quantity = 1) => request('POST', '/cart/items', { body: { bookId, quantity } }),
  setQty: (bookId, quantity) => request('PATCH', `/cart/items/${bookId}`, { body: { quantity } }),
  removeItem: (bookId) => request('DELETE', `/cart/items/${bookId}`),
  applyCoupon: (code) => request('POST', '/cart/coupon', { body: { code } }),
  removeCoupon: () => request('DELETE', '/cart/coupon'),
  // orders & payments
  placeOrder: (addressId, giftPointsToRedeem) =>
    request('POST', '/orders', { body: { addressId, giftPointsToRedeem } }),
  orders: (params) => request('GET', '/orders', { params }),
  order: (id) => request('GET', `/orders/${id}`),
  cancelOrder: (id) => request('POST', `/orders/${id}/cancel`),
  buyAgain: (id) => request('POST', `/orders/${id}/buy-again`),
  pay: (orderId, body, key) =>
    request('POST', `/orders/${orderId}/payments`, { body, headers: { 'Idempotency-Key': key } }),
  shipment: (id) => request('GET', `/orders/${id}/shipment`),
};
