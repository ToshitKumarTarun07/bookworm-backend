import { useEffect, useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import { api } from '../api.js';
import { useApp } from '../AppContext.jsx';
import { Cover } from '../components.jsx';
import { fmtDate, fmtDateTime, inr } from '../format.js';

const STATUS_COLOURS = {
  PENDING_PAYMENT: '#e6a817', CONFIRMED: '#3b82d4', SHIPPED: '#7c5cd8',
  DELIVERED: '#1f8a55', CANCELLED: '#888', REFUNDED: '#c0392b',
};

export default function OrderDetail() {
  const { id } = useParams();
  const location = useLocation();
  const { notify, addToCart } = useApp();
  const [order, setOrder] = useState(null);
  const [shipment, setShipment] = useState(null);
  const [error, setError] = useState('');

  const confirmation = location.state?.confirmation;

  const load = () => {
    api.order(id).then(setOrder).catch((e) => setError(e.message));
    api.shipment(id).then(setShipment).catch(() => setShipment(null));
  };
  useEffect(load, [id]); // eslint-disable-line react-hooks/exhaustive-deps

  const cancel = async () => {
    try {
      setOrder(await api.cancelOrder(id));
      notify('Order cancelled', 'ok');
    } catch (e) {
      notify(e.message, 'error');
    }
  };

  if (error) return <div className="page"><div className="error-box">{error}</div></div>;
  if (!order) return <div className="page muted">Loading...</div>;

  return (
    <div className="page">
      {confirmation && (
        <div className="success-banner">
          <h2>&#10003; Purchase confirmed!</h2>
          <p>{confirmation.message}</p>
        </div>
      )}
      <div className="order-header">
        <h1>Order #{order.id}</h1>
        <span className="badge-status" style={{ background: STATUS_COLOURS[order.status] || '#888' }}>{order.status.replace('_', ' ')}</span>
      </div>
      <div className="small muted">Placed {fmtDateTime(order.placedAt)}</div>

      {order.status === 'PENDING_PAYMENT' && (
        <div className="error-box">Payment has not been completed. This order is held for 30 minutes and then released.</div>
      )}
      {['PENDING_PAYMENT', 'CONFIRMED'].includes(order.status) && order.cancellableUntil && new Date(order.cancellableUntil) > new Date() && (
        <button className="btn ghost small-btn" style={{ marginTop: '0.5rem' }} onClick={cancel}>Cancel order</button>
      )}

      <div className="two-col">
        <div>
          <h3>Items</h3>
          {order.items.map((i) => (
            <div className="line" key={i.bookId}>
              <Cover book={{ id: i.bookId, title: i.title, authorName: i.authorName }} size="sm" />
              <div className="line-info">
                <Link to={`/books/${i.bookId}`} className="card-title">{i.title}</Link>
                <div className="small muted">by {i.authorName} &middot; {i.format}</div>
                <div className="small">{inr(i.unitPrice)} &times; {i.quantity}</div>
                <div className="small">Delivery by <b>{fmtDate(i.deliveryDate)}</b></div>
              </div>
              <div className="line-price">{inr(i.lineTotal)}</div>
            </div>
          ))}

          <h3>Delivery address</h3>
          {order.shippingAddress && (
            <div className="addr-box">
              <b>{order.shippingAddress.firstName} {order.shippingAddress.lastName}</b><br />
              {order.shippingAddress.line1}{order.shippingAddress.line2 ? `, ${order.shippingAddress.line2}` : ''}<br />
              {order.shippingAddress.city}, {order.shippingAddress.state} {order.shippingAddress.pinCode}<br />
              {order.shippingAddress.phone}
            </div>
          )}
        </div>

        <aside className="summary">
          <h3>Price breakdown</h3>
          <div className="totals">
            <div><span>Subtotal</span><span>{inr(order.subtotal)}</span></div>
            <div><span>Tax</span><span>{inr(order.tax)}</span></div>
            <div><span>Delivery</span><span>{Number(order.deliveryCharge) === 0 ? 'FREE' : inr(order.deliveryCharge)}</span></div>
            {Number(order.couponDiscount) > 0 && <div className="ok"><span>Coupon{order.couponCode ? ` (${order.couponCode})` : ''}</span><span>{'\u2212'}{inr(order.couponDiscount)}</span></div>}
            {order.giftPointsRedeemed > 0 && <div className="ok"><span>Gift points</span><span>{'\u2212'}{inr(order.giftPointsRedeemed)}</span></div>}
            <div className="grand"><span>Total</span><span>{inr(order.totalAmount)}</span></div>
          </div>
          {shipment && (
            <div className="panel">
              <h4>Shipment</h4>
              <div className="small"><b>Status:</b> {shipment.status}</div>
              {shipment.carrier && <div className="small"><b>Carrier:</b> {shipment.carrier}</div>}
              {shipment.trackingNumber && <div className="small"><b>Tracking:</b> {shipment.trackingNumber}</div>}
              {shipment.estimatedDelivery && <div className="small">Est. delivery: <b>{fmtDate(shipment.estimatedDelivery)}</b></div>}
            </div>
          )}
        </aside>
      </div>
      <div className="spacer" />
      <Link to="/orders" className="link small">{'\u2190'} Back to orders</Link>
    </div>
  );
}
