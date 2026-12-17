import { useEffect, useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api } from '../api.js';
import { useApp } from '../AppContext.jsx';
import { BookCard, Section } from '../components.jsx';

const PRICE_RANGES = {
  '': { label: 'All' },
  '0-199': { label: 'Under \u20B9200', minPrice: 0, maxPrice: 199 },
  '200-399': { label: '\u20B9200 - \u20B9399', minPrice: 200, maxPrice: 399 },
  '400-': { label: '\u20B9400 & above', minPrice: 400 },
};
const SORTS = [
  ['relevance', 'Relevance'], ['price_asc', 'Price: low to high'], ['price_desc', 'Price: high to low'],
  ['newest', 'Newest'], ['bestselling', 'Bestselling'], ['rating', 'Rating'],
];

export default function Home() {
  const { user } = useApp();
  const [sp, setSp] = useSearchParams();
  const q = sp.get('q') || '';
  const categoryId = sp.get('categoryId') || '';
  const language = sp.get('language') || '';
  const format = sp.get('format') || '';
  const price = sp.get('price') || '';
  const sort = sp.get('sort') || 'relevance';
  const page = Number(sp.get('page') || 0);

  const [categories, setCategories] = useState([]);
  const [sections, setSections] = useState({ rec: [], best: [], fresh: [] });
  const [results, setResults] = useState(null);
  const [searchText, setSearchText] = useState(q);
  const [error, setError] = useState('');

  const filtering = Boolean(q || categoryId || language || format || price || sort !== 'relevance');

  const set = (changes) => {
    const next = new URLSearchParams(sp);
    Object.entries({ page: 0, ...changes }).forEach(([k, v]) => {
      if (v === '' || v === undefined || v === null || (k === 'sort' && v === 'relevance') || (k === 'page' && !v)) next.delete(k);
      else next.set(k, v);
    });
    setSp(next);
  };

  useEffect(() => {
    api.categories().then(setCategories).catch((e) => setError(e.message));
  }, []);

  useEffect(() => setSearchText(q), [q]);

  useEffect(() => {
    if (filtering) return;
    Promise.all([api.recommendations(), api.bestsellers(), api.newLaunches()])
      .then(([rec, best, fresh]) => setSections({ rec: rec.slice(0, 3), best: best.slice(0, 3), fresh: fresh.slice(0, 3) }))
      .catch((e) => setError(e.message));
  }, [filtering, user]);

  useEffect(() => {
    if (!filtering) return;
    const range = PRICE_RANGES[price] || {};
    api.books({ q, categoryId, language, format, minPrice: range.minPrice, maxPrice: range.maxPrice, sort, page, size: 9 })
      .then(setResults)
      .catch((e) => setError(e.message));
  }, [filtering, q, categoryId, language, format, price, sort, page]);

  const categoryName = useMemo(() => categories.find((c) => String(c.id) === categoryId)?.name, [categories, categoryId]);

  return (
    <div className="layout">
      <aside className="sidebar">
        <button className={!categoryId ? 'active' : ''} onClick={() => set({ categoryId: '' })}>All</button>
        {categories.map((c) => (
          <button key={c.id} className={String(c.id) === categoryId ? 'active' : ''} onClick={() => set({ categoryId: c.id })}>
            {c.name}
          </button>
        ))}
      </aside>

      <main className="content">
        <form className="filters" onSubmit={(e) => { e.preventDefault(); set({ q: searchText.trim() }); }}>
          <label className="field wide">
            <span>Search you want to read here</span>
            <input value={searchText} onChange={(e) => setSearchText(e.target.value)} placeholder="Search" />
          </label>
          <label className="field">
            <span>Language</span>
            <select value={language} onChange={(e) => set({ language: e.target.value })}>
              <option value="">All</option><option>English</option><option>Hindi</option>
            </select>
          </label>
          <label className="field">
            <span>Format (Paperback, ebook etc)</span>
            <select value={format} onChange={(e) => set({ format: e.target.value })}>
              <option value="">All</option>
              <option value="PAPERBACK">Paperback</option><option value="HARDCOVER">Hard Cover</option><option value="EBOOK">eBook</option>
            </select>
          </label>
          <label className="field">
            <span>Price Range</span>
            <select value={price} onChange={(e) => set({ price: e.target.value })}>
              {Object.entries(PRICE_RANGES).map(([k, v]) => <option key={k} value={k}>{v.label}</option>)}
            </select>
          </label>
          <label className="field">
            <span>Sort by</span>
            <select value={sort} onChange={(e) => set({ sort: e.target.value })}>
              {SORTS.map(([k, label]) => <option key={k} value={k}>{label}</option>)}
            </select>
          </label>
        </form>

        {error && <div className="error-box">{error}</div>}

        {!filtering ? (
          <>
            <Section title="Recommended for You" books={sections.rec} />
            <Section title="Bestsellers this Month" books={sections.best} />
            <Section title="New Launches" books={sections.fresh} />
          </>
        ) : (
          <section className="section">
            <h2>
              {q ? `Results for "${q}"` : categoryName || 'Books'}
              {results && <span className="muted small"> &nbsp;{results.totalElements} found</span>}
            </h2>
            {results && results.content.length === 0 && <p className="muted">No books match these filters.</p>}
            <div className="grid">{results?.content.map((b) => <BookCard key={b.id} book={b} />)}</div>
            {results && results.totalPages > 1 && (
              <div className="pager">
                <button className="btn small-btn ghost" disabled={page === 0} onClick={() => set({ page: page - 1 })}>Previous</button>
                <span className="muted small">Page {page + 1} of {results.totalPages}</span>
                <button className="btn small-btn ghost" disabled={page + 1 >= results.totalPages} onClick={() => set({ page: page + 1 })}>Next</button>
              </div>
            )}
          </section>
        )}
      </main>
    </div>
  );
}
