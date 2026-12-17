import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { useApp } from '../AppContext.jsx';
import { BookCard } from '../components.jsx';

export default function Wishlist() {
  const { wishIds } = useApp();
  const [books, setBooks] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api.wishlist().then(setBooks).catch(() => setBooks([])).finally(() => setLoading(false));
  }, [wishIds]);

  if (loading) return <div className="page muted">Loading...</div>;
  return (
    <div className="page">
      <h1>My Wishlist</h1>
      {books.length === 0 && <p className="muted">Your wishlist is empty.</p>}
      <div className="grid">{books.map((b) => <BookCard key={b.id} book={b} />)}</div>
    </div>
  );
}
