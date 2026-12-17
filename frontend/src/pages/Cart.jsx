import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api.js';
import { useApp } from '../AppContext.jsx';
import { Cover } from '../components.jsx';
import { fmtDate, inr } from '../format.js';

export function Totals({ cart }) {
  return (
    <div className="totals">
      <div><span>Subtotal</span><span>{inr(cart.subtotal)}</span></div>
      <div><span>Tax (GST)</span><span>{inr(cart.tax)}</span></div>
      <div><span>Delivery charges</span><span>{Number(cart.deliveryCharge) === 0 ? 'FREE' : inr(cart.deliveryCharge)}</span></div>
      {Number(cart.discount) > 0 && <div className="ok"><span>Discount {cart.couponCode && `(${cart.couponCode})`}</span><span>{'\u2212'}{inr(cart.discount)}</span></div>}
      <div className="grand"><span>Total</span><span>{inr(cart.total)}</span></div>
    </div>
  );
}

export default function Cart() {
  const { cart, setCart, notify } = useApp();
  const navigate = useNavigate();
  const [code, setCode] = useState('');

  const run = async (fn, ok) => {
    try {
      setCart(await fn());
      if (ok) notify(ok, 'ok');
    } catch (e) {
      notify([e.message, ...(Array.isArray(e.details) ? e.details : [])].join(': '), 'error');
    }
  };

  if (!cart) return <div className="page muted">Loading...</div>;
  if (cart.items.length === 0) {
    return (
      <div className="page narrow center">
        <h1>Your basket is empty</h1>
        <Link to="/" className="btn">Browse books</Link>
      </div>
    );
  }

  return (
    <div className="page">
      <h1>Shopping basket</h1>
      <div className="two-col">
        <div>
          {cart.items.map((i) => (
            <div className="line" key={i.bookId}>
              <Cover book={{ id: i.bookId, title: i.title, authorName: i.authorName }} size="sm" />
              <div className="line-info">
                <Link to={`/books/${i.bookId}`} className="card-title">{i.title}</Link>
                <div className="small muted">by {i.authorName}</div>
                <div className="small">{i.inStock ? <>Delivery by <b>{fmtDate(i.estimatedDeliveryDate)}</b></> : <span className="warn">Out of stock</span>}</div>
                <div className="row-actions">
                  <div className="qty">
                    <button onClick={() => run(() => api.setQty(i.bookId, i.quantity - 1))}>{'\u2212'}</button>
                    <span>{i.quantity}</span>
                    <button disabled={i.quantity >= 10} onClick={() => run(() => api.setQty(i.bookId, i.quantity + 1))}>+</button>
                  </div>
                  <button className="link-btn" onClick={() => run(() => api.removeItem(i.bookId), 'Removed')}>Remove</button>
                </div>
              </div>
              <div className="line-price">{inr(i.lineTotal)}<div className="small muted">{inr(i.unitPrice)} each</div></div>
            </div>
          ))}
        </div>

        <aside className="summary">
          <h3>Order summary</h3>
          <Totals cart={cart} />
          {cart.couponCode ? (
            <div className="coupon-applied">
              Coupon <b>{cart.couponCode}</b> applied
              <button className="link-btn" onClick={() => run(() => api.removeCoupon(), 'Coupon removed')}>Remove</button>
            </div>
          ) : (
            <form className="coupon" onSubmit={(e) => { e.preventDefault(); if (code.trim()) run(() => api.applyCoupon(code.trim()), 'Coupon applied'); }}>
              <input value={code} onChange={(e) => setCode(e.target.value)} placeholder="Coupon code (e.g. WELCOME10)" />
              <button className="btn small-btn ghost">Apply</button>
            </form>
          )}
          <button className="btn full" onClick={() => navigate('/checkout')}>Proceed to checkout</button>
        </aside>
      </div>
    </div>
  );
}
