import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api } from '../api.js';
import { useApp } from '../AppContext.jsx';
import { Cover, Section, Stars } from '../components.jsx';
import { FORMAT_LABEL, fmtDate, fmtDateTime, inr } from '../format.js';

export default function BookDetail() {
  const { id } = useParams();
  const { user, addToCart, toggleWish, wishIds, notify } = useApp();
  const navigate = useNavigate();
  const [book, setBook] = useState(null);
  const [related, setRelated] = useState([]);
  const [reviews, setReviews] = useState([]);
  const [qty, setQty] = useState(1);
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');
  const [error, setError] = useState('');

  const load = () => {
    api.book(id).then(setBook).catch((e) => setError(e.message));
    api.related(id).then(setRelated).catch(() => setRelated([]));
    api.reviews(id, { size: 20 }).then((p) => setReviews(p.content)).catch(() => setReviews([]));
  };
  useEffect(() => { setBook(null); setQty(1); load(); window.scrollTo(0, 0); }, [id]); // eslint-disable-line react-hooks/exhaustive-deps

  const guard = async (fn, ok) => {
    try {
      await fn();
      if (ok) notify(ok, 'ok');
    } catch (e) {
      notify(e.message, 'error');
      if (/sign in/i.test(e.message)) navigate('/login');
    }
  };

  const submitReview = (e) => {
    e.preventDefault();
    guard(async () => {
      if (!user) throw new Error('Please sign in to write a review.');
      await api.addReview(id, { rating: Number(rating), comment });
      setComment('');
      load();
    }, 'Thanks for your review');
  };

  if (error) return <div className="page"><div className="error-box">{error}</div></div>;
  if (!book) return <div className="page muted">Loading...</div>;
  const wished = wishIds.has(book.id);
  const cover = { id: book.id, title: book.title, authorName: book.author?.name };

  return (
    <div className="page">
      <Link to="/" className="link small">{'\u2190'} Back to catalogue</Link>
      <div className="detail">
        <Cover book={cover} size="lg" />
        <div className="detail-info">
          <h1>{book.title}</h1>
          <div>by <Link to={`/authors/${book.author?.id}`} className="link">{book.author?.name}</Link>
            {book.publisher && <span className="muted"> &middot; {book.publisher.name}</span>}</div>
          <Stars value={book.avgRating} count={book.ratingCount} />
          <p>{book.description}</p>
          <div className="meta">
            <span>{FORMAT_LABEL[book.format] || book.format}</span>
            <span>{book.language}</span>
            <span>{book.categoryName}</span>
            <span>{book.copiesSold.toLocaleString('en-IN')} copies sold</span>
          </div>
          <div className="small tags">{(book.tags || []).map((t) => <Link key={t} to={`/?q=${encodeURIComponent(t)}`} className="link">{t}</Link>)}</div>
          <div className="price big">{inr(book.price)}</div>
          {book.stock > 0 ? (
            <div className="small">Delivery by <b>{fmtDate(book.estimatedDeliveryDate)}</b>{book.stock <= 5 && <span className="warn"> &middot; only {book.stock} left</span>}</div>
          ) : <div className="warn">Out of stock</div>}
          <div className="row-actions">
            <div className="qty">
              <button onClick={() => setQty(Math.max(1, qty - 1))}>{'\u2212'}</button>
              <span>{qty}</span>
              <button onClick={() => setQty(Math.min(10, qty + 1))}>+</button>
            </div>
            <button className="btn" disabled={book.stock === 0} onClick={() => guard(() => addToCart(book.id, qty), 'Added to basket')}>Add to basket</button>
            <button className={`btn ghost ${wished ? 'on' : ''}`} onClick={() => guard(() => toggleWish(book.id), wished ? 'Removed from wishlist' : 'Added to wishlist')}>
              {wished ? '\u2665 In wishlist' : '\u2661 Wishlist'}
            </button>
          </div>
          {book.about && <><h3>About this book</h3><p className="muted">{book.about}</p></>}
        </div>
      </div>

      <section className="section">
        <h2>Reviews</h2>
        {reviews.length === 0 && <p className="muted">No reviews yet.</p>}
        {reviews.map((r) => (
          <div className="review" key={r.id}>
            <b>{r.reviewerName}</b> <span className="stars">{'\u2605'.repeat(r.rating)}</span>
            <span className="muted small"> &nbsp;{fmtDateTime(r.createdAt)}</span>
            {r.comment && <div>{r.comment}</div>}
          </div>
        ))}
        <form className="review-form" onSubmit={submitReview}>
          <select value={rating} onChange={(e) => setRating(e.target.value)}>
            {[5, 4, 3, 2, 1].map((n) => <option key={n} value={n}>{n} star{n > 1 ? 's' : ''}</option>)}
          </select>
          <input value={comment} maxLength={100} onChange={(e) => setComment(e.target.value)} placeholder="Short comment (max 100 characters)" />
          <button className="btn small-btn">Post review</button>
        </form>
      </section>

      <Section title="Related Reads" books={related.slice(0, 3)} />
    </div>
  );
}
