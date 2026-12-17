export const inr = (n) => '\u20B9' + Number(n ?? 0).toLocaleString('en-IN', { maximumFractionDigits: 2 });

export const FORMAT_LABEL = { PAPERBACK: 'Paperback', HARDCOVER: 'Hard Cover', EBOOK: 'eBook' };

export function fmtDate(iso) {
  if (!iso) return '';
  const d = new Date(iso.length === 10 ? `${iso}T00:00:00` : iso);
  return d.toLocaleDateString('en-IN', { weekday: 'short', day: 'numeric', month: 'short' });
}

export function fmtDateTime(iso) {
  if (!iso) return '';
  return new Date(iso).toLocaleString('en-IN', { day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' });
}

// Seed cover URLs point to a placeholder domain, so covers are drawn from the title instead.
const PALETTES = [
  ['#f4efe6', '#1b1b1b'], ['#c9302c', '#ffffff'], ['#0f6e7a', '#ffd23f'], ['#1c2b3a', '#e8d9a8'],
  ['#3b2a5c', '#f5b8d0'], ['#12324a', '#ffffff'], ['#f6c90e', '#1b1b1b'], ['#17352f', '#e8e0c0'],
  ['#f26f1e', '#fff3d6'], ['#26264a', '#9ad1ff'],
];
export function palette(id) {
  return PALETTES[Math.abs(Number(id) || 0) % PALETTES.length];
}
