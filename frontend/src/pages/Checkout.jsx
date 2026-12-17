import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api.js';
import { useApp } from '../AppContext.jsx';
import { inr } from '../format.js';
import { Totals } from './Cart.jsx';

const EMPTY_ADDR = { firstName: '', lastName: '', line1: '', city: '', state: '', pinCode: '', phone: '' };
const METHODS = [['CREDIT_CARD', 'Credit card'], ['DEBIT_CARD', 'Debit card'], ['UPI', 'UPI'], ['WALLET', 'Wallet']];

export default function Checkout() {
  const { cart, user, refreshCart, notify } = useApp();
  const navigate = useNavigate();
  const [addresses, setAddresses] = useState([]);
  const [addressId, setAddressId] = useState(null);
  const [newAddr, setNewAddr] = useState(null);
  const [points, setPoints] = useState(0);
  const [balance, setBalance] = useState(0);
  const [method, setMethod] = useState('UPI');
  const [pay, setPay] = useState({ cardNumber: '', nameOnCard: '', expiry: '', cvv: '', upiId: '', walletId: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    api.addresses().then((list) => {
      setAddresses(list);
      setAddressId((list.find((a) => a.isDefault) || list[0])?.id ?? null);
      if (list.length === 0) setNewAddr({ ...EMPTY_ADDR });
    });
    api.giftPoints().then((g) => setBalance(g.balance));
  }, []);

  if (!cart) return <div className="page muted">Loading...</div>;
  if (cart.items.length === 0) {
    return <div className="page narrow center"><h1>Your basket is empty</h1><Link to="/" className="btn">Browse books</Link></div>;
  }

  const maxPoints = Math.min(balance, Math.floor(Number(cart.total) * 0.2));
  const pf = (k) => (e) => setPay({ ...pay, [k]: e.target.value });
  const af = (k) => (e) => setNewAddr({ ...newAddr, [k]: e.target.value });

  const saveAddress = async () => {
    try {
      const saved = await api.addAddress({ ...newAddr, country: 'India' });
      setAddresses([...addresses, saved]);
      setAddressId(saved.id);
      setNewAddr(null);
    } catch (e) {
      setError([e.message, ...(Array.isArray(e.details) ? e.details : [])].join(' \u2013 '));
    }
  };

  const paymentBody = () => {
    if (method === 'UPI') return { method, upiId: pay.upiId };
    if (method === 'WALLET') return { method, walletId: pay.walletId };
    return { method, cardNumber: pay.cardNumber.replace(/\s+/g, ''), nameOnCard: pay.nameOnCard, expiry: pay.expiry, cvv: pay.cvv };
  };

  const placeAndPay = async (e) => {
    e.preventDefault();
    setError('');
    if (!addressId) return setError('Please select or add a delivery address.');
    setBusy(true);
    let order;
    try {
      order = await api.placeOrder(addressId, Number(points) || 0);
    } catch (err) {
      const items = Array.isArray(err.details) ? err.details.map((d) => (typeof d === 'string' ? d : d.title || JSON.stringify(d))) : [];
      setError([err.message, ...items].join(' \u2013 '));
      setBusy(false);
      return;
    }
    try {
      const confirmation = await api.pay(order.id, paymentBody(), `pay-${order.id}`);
      await refreshCart();
      notify('Payment successful', 'ok');
      navigate(`/orders/${order.id}`, { state: { confirmation } });
    } catch (err) {
      // Order exists in PENDING_PAYMENT; the user can retry from the order page.
      await refreshCart();
      notify(`Payment failed: ${err.message}. The order is held for 30 minutes and then released.`, 'error');
      navigate(`/orders/${order.id}`);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="page">
      <h1>Checkout</h1>
      <form className="two-col" onSubmit={placeAndPay}>
        <div>
          <section className="panel">
            <h3>1. Delivery address</h3>
            {addresses.map((a) => (
              <label key={a.id} className={`choice ${addressId === a.id ? 'sel' : ''}`}>
                <input type="radio" name="addr" checked={addressId === a.id} onChange={() => setAddressId(a.id)} />
                <span><b>{a.firstName} {a.lastName}</b><br />{a.line1}{a.line2 ? `, ${a.line2}` : ''}, {a.city}, {a.state} {a.pinCode}<br />{a.phone}</span>
              </label>
            ))}
            {newAddr ? (
              <div className="form">
                <div className="two">
                  <label>First name<input value={newAddr.firstName} onChange={af('firstName')} /></label>
                  <label>Last name<input value={newAddr.lastName} onChange={af('lastName')} /></label>
                </div>
                <label>Address<input value={newAddr.line1} onChange={af('line1')} /></label>
                <div className="two">
                  <label>City<input value={newAddr.city} onChange={af('city')} /></label>
                  <label>State<input value={newAddr.state} onChange={af('state')} /></label>
                </div>
                <div className="two">
                  <label>PIN code<input value={newAddr.pinCode} maxLength={6} onChange={af('pinCode')} /></label>
                  <label>Phone<input value={newAddr.phone} onChange={af('phone')} /></label>
                </div>
                <button type="button" className="btn small-btn ghost" onClick={saveAddress}>Save address</button>
              </div>
            ) : (
              <button type="button" className="link-btn" onClick={() => setNewAddr({ ...EMPTY_ADDR, firstName: user.firstName, lastName: user.lastName })}>+ Add new address</button>
            )}
          </section>

          <section className="panel">
            <h3>2. Gift points</h3>
            <p className="small muted">Balance: {balance} points (1 point = {inr(1)}). Up to 20% of the order, here {maxPoints}.</p>
            <input type="number" min="0" max={maxPoints} value={points} onChange={(e) => setPoints(Math.min(maxPoints, Math.max(0, e.target.value)))} />
          </section>

          <section className="panel">
            <h3>3. Payment</h3>
            <div className="methods">
              {METHODS.map(([k, label]) => (
                <label key={k} className={`choice ${method === k ? 'sel' : ''}`}>
                  <input type="radio" name="method" checked={method === k} onChange={() => setMethod(k)} /> {label}
                </label>
              ))}
            </div>
            {(method === 'CREDIT_CARD' || method === 'DEBIT_CARD') && (
              <div className="form">
                <label>Card number<input value={pay.cardNumber} onChange={pf('cardNumber')} inputMode="numeric" placeholder="4242 4242 4242 4242" /></label>
                <label>Name on card<input value={pay.nameOnCard} onChange={pf('nameOnCard')} /></label>
                <div className="two">
                  <label>Expiry (MM/YY)<input value={pay.expiry} onChange={pf('expiry')} placeholder="12/30" maxLength={7} /></label>
                  <label>CVV<input type="password" value={pay.cvv} onChange={pf('cvv')} maxLength={4} autoComplete="off" /></label>
                </div>
              </div>
            )}
            {method === 'UPI' && <div className="form"><label>UPI ID<input value={pay.upiId} onChange={pf('upiId')} placeholder="name@okbank" /></label></div>}
            {method === 'WALLET' && <div className="form"><label>Wallet number (10 digits)<input value={pay.walletId} onChange={pf('walletId')} inputMode="numeric" maxLength={10} /></label></div>}
            <p className="small muted">The CVV and full card number are sent to the payment gateway only; the server stores a masked reference.</p>
          </section>
        </div>

        <aside className="summary">
          <h3>Order summary</h3>
          {cart.items.map((i) => <div key={i.bookId} className="mini"><span>{i.title} {'\u00D7'} {i.quantity}</span><span>{inr(i.lineTotal)}</span></div>)}
          <Totals cart={cart} />
          {Number(points) > 0 && <div className="small ok">{points} gift points will be applied at order placement (total reduces by {inr(points)}).</div>}
          {error && <div className="error-box">{error}</div>}
          <button className="btn full" disabled={busy}>{busy ? 'Processing...' : `Pay ${inr(Math.max(0, Number(cart.total) - (Number(points) || 0)))}`}</button>
        </aside>
      </form>
    </div>
  );
}
