import { useState } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { useApp } from '../AppContext.jsx';

export default function Login() {
  const { user, ready, login, register } = useApp();
  const navigate = useNavigate();
  const loc = useLocation();
  const [mode, setMode] = useState('login');
  const [form, setForm] = useState({ email: 'demo@bookworm.com', password: 'Demo@1234', firstName: '', lastName: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const f = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      if (mode === 'login') await login(form.email, form.password);
      else await register(form);
      navigate(loc.state?.from || '/', { replace: true });
    } catch (err) {
      setError([err.message, ...(Array.isArray(err.details) ? err.details : [])].join(' \u2013 '));
    } finally {
      setBusy(false);
    }
  };

  if (ready && user) return <Navigate to={loc.state?.from || '/'} replace />;

  return (
    <div className="page narrow">
      <h1>{mode === 'login' ? 'Sign in to Book Worm' : 'Create account'}</h1>
      <p className="muted small">Sign in to browse and buy books. The demo customer is pre-filled.</p>
      <form className="form" onSubmit={submit}>
        {mode === 'register' && (
          <div className="two">
            <label>First name<input value={form.firstName} onChange={f('firstName')} required /></label>
            <label>Last name<input value={form.lastName} onChange={f('lastName')} required /></label>
          </div>
        )}
        <label>Email<input type="email" value={form.email} onChange={f('email')} required /></label>
        <label>Password<input type="password" value={form.password} onChange={f('password')} required minLength={mode === 'register' ? 8 : 1} /></label>
        {error && <div className="error-box">{error}</div>}
        <button className="btn" disabled={busy}>{busy ? 'Please wait...' : mode === 'login' ? 'Sign in' : 'Register'}</button>
      </form>
      <button className="link-btn" onClick={() => { setMode(mode === 'login' ? 'register' : 'login'); setError(''); }}>
        {mode === 'login' ? 'New here? Create an account' : 'Already registered? Sign in'}
      </button>
    </div>
  );
}
