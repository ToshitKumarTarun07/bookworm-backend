import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api.js';
import { BookCard } from '../components.jsx';

export default function Writers() {
  const { id } = useParams();
  const [author, setAuthor] = useState(null);
  const [all, setAll] = useState([]);
  const [error, setError] = useState('');

  useEffect(() => {
    if (id) {
      api.author(id).then(setAuthor).catch((e) => setError(e.message));
    } else {
      api.authors().then(setAll).catch((e) => setError(e.message));
    }
  }, [id]);

  if (error) return <div className="page"><div className="error-box">{error}</div></div>;

  if (id) {
    if (!author) return <div className="page muted">Loading...</div>;
    return (
      <div className="page">
        <div className="author-hero">
          <div className="author-avatar">{author.name.charAt(0)}</div>
          <div>
            <h1>{author.name}</h1>
            {author.bio && <p className="muted">{author.bio}</p>}
          </div>
        </div>
        <h2>Books by {author.name}</h2>
        <div className="grid">{(author.books || []).map((b) => <BookCard key={b.id} book={b} />)}</div>
      </div>
    );
  }

  return (
    <div className="page">
      <h1>Authors</h1>
      <div className="grid-3">
        {all.map((a) => (
          <Link key={a.id} to={`/authors/${a.id}`} className="author-card">
            <div className="author-avatar">{a.name.charAt(0)}</div>
            <div><b>{a.name}</b>{a.bio && <div className="small muted">{a.bio.substring(0, 80)}{a.bio.length > 80 ? '…' : ''}</div>}</div>
          </Link>
        ))}
      </div>
    </div>
  );
}
