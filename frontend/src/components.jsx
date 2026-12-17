import { Link, useNavigate } from 'react-router-dom';
import { useApp } from './AppContext.jsx';
import { FORMAT_LABEL, fmtDate, inr, palette } from './format.js';

export function Cover({ book, size = 'md' }) {
  const [bg, fg] = palette(book.id ?? book.bookId);
  const author = book.authorName || '';
  return (
    <div className={`cover cover-${size}`} style={{ background: bg, color: fg }} aria-label={`Cover of ${book.title}`}>
      <span className="cover-title">{book.title}</span>
      <span className="cover-author">{author}</span>
    </div>
  );
}

export function Stars({ value, count }) {
  const v = Number(value || 0);
  if (!count && !v) return <span className="muted small">No ratings yet</span>;
  return (
    <span className="stars" title={`${v.toFixed(1)} out of 5`}>
      {'\u2605'.repeat(Math.round(v))}
      <span className="dim">{'\u2605'.repeat(5 - Math.round(v))}</span>
      <span className="muted small"> {v.toFixed(1)}{count ? ` (${count})` : ''}</span>
    </span>
  );
}

export function BookCard({ book }) {
  const { addToCart, toggleWish, wishIds, notify } = useApp();
  const navigate = useNavigate();
  const wished = wishIds.has(book.id);

  const guard = async (fn, ok) => {
    try {
      await fn();
      if (ok) notify(ok, 'ok');
    } catch (e) {
      notify(e.message, 'error');
      if (/sign in/i.test(e.message)) navigate('/login');
    }
  };

  return (
    <article className="card">
      <Link to={`/books/${book.id}`} className="card-cover">
        <Cover book={book} />
      </Link>
      <div className="card-body">
        <Link to={`/books/${book.id}`} className="card-title">{book.title}</Link>
        <div className="small">
          by <Link to={`/authors/${book.authorId}`} className="link">{book.authorName}</Link>
        </div>
        <p className="desc">{book.description}</p>
        <div className="small">{FORMAT_LABEL[book.format] || book.format}</div>
        <div className="small tags">
          {(book.tags || []).map((t) => (
            <Link key={t} to={`/?q=${encodeURIComponent(t)}`} className="link">{t}</Link>
          ))}
        </div>
        <div className="price">{inr(book.price)}</div>
        <div className="small">
          {book.inStock ? <>Delivery by <b>{fmtDate(book.estimatedDeliveryDate)}</b></> : <span className="warn">Out of stock</span>}
        </div>
        <div className="row-actions">
          <button className="btn small-btn" disabled={!book.inStock} onClick={() => guard(() => addToCart(book.id), 'Added to basket')}>
            Add to basket
          </button>
          <button
            className={`icon-btn ${wished ? 'on' : ''}`}
            title={wished ? 'Remove from wishlist' : 'Add to wishlist'}
            onClick={() => guard(() => toggleWish(book.id))}
          >
            {wished ? '\u2665' : '\u2661'}
          </button>
        </div>
      </div>
    </article>
  );
}

export function Section({ title, books }) {
  if (!books || books.length === 0) return null;
  return (
    <section className="section">
      <h2>{title}</h2>
      <div className="grid">
        {books.map((b) => <BookCard key={b.id} book={b} />)}
      </div>
    </section>
  );
}
