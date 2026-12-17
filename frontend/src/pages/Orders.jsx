import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { useApp } from '../AppContext.jsx';
import { Cover } from '../components.jsx';
import { fmtDateTime, inr } from '../format.js';

const STATUS_COLOURS = {
  PENDING_PAYMENT: '#e6a817', CONFIRMED: '#3b82d4', SHIPPED: '#7c5cd8',
  DELIVERED: '#1f8a55', CANCELLED: '#888', REFUNDED: '#c0392b',
};

export default function Orders() {
  const { notify, refreshCart } = useApp();
  const [data, setData] = useState(null);
  const [page, setPage] = useState(0);
  const [error, setError] = useState('');

  const load = (p = 0) => {
    setPage(p);
    api.orders({ page: p, size: 10 }).then(setData).catch((e) => setError(e.message));
  };
  useEffect(() => load(0), []); // eslint-disable-line react-hooks/exhaustive-deps

  const buyAgain = async (id) => {
    try {
      const res = await api.buyAgain(id);
      await refreshCart();
      const msgs = res.unavailable?.length ? ` (${res.unavailable.map((u) => u.title).join(', ')} unavailable)` : '';
      notify(`Items added to basket${msgs}`, 'ok');
    } catch (e) {
      notify(e.message, 'error');
    }
  };

  if (error) return <div className="page"><div className="error-box">{error}</div></div>;
  if (!data) return <div className="page muted">Loading...</div>;

  return (
    <div className="page">
      <h1>My Orders</h1>
      {data.content.length === 0 && <p className="muted">You have no orders yet. <Link to="/" className="link">Browse books</Link></p>}
      {data.content.map((o) => (
        <div className="order-row" key={o.id}>
          <div className="order-row-top">
            <Link to={`/orders/${o.id}`} className="card-title">Order #{o.id}</Link>
            <span className="badge-status" style={{ background: STATUS_COLOURS[o.status] || '#888' }}>{o.status.replace('_', ' ')}</span>
            <span className="muted small">{fmtDateTime(o.placedAt)}</span>
            <span className="spacer" />
            <span className="price">{inr(o.totalAmount)}</span>
          </div>
          <div className="thumbnail-row">
            {o.items.map((t) => (
              <Link key={t.bookId} to={`/books/${t.bookId}`} title={t.title}>
                <Cover book={{ id: t.bookId, title: t.title }} size="xs" />
              </Link>
            ))}
          </div>
          <div className="order-row-actions">
            <Link to={`/orders/${o.id}`} className="link small">View details</Link>
            <button className="btn small-btn ghost" onClick={() => buyAgain(o.id)}>Buy again</button>
          </div>
        </div>
      ))}
      {data.totalPages > 1 && (
        <div className="pager">
          <button className="btn small-btn ghost" disabled={page === 0} onClick={() => load(page - 1)}>Previous</button>
          <span className="muted small">Page {page + 1} of {data.totalPages}</span>
          <button className="btn small-btn ghost" disabled={page + 1 >= data.totalPages} onClick={() => load(page + 1)}>Next</button>
        </div>
      )}
    </div>
  );
}
