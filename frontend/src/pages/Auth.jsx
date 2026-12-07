import { useEffect, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../context/AuthContext.jsx';

export default function Auth({ mode }) {
  const isLogin = mode === 'login';
  const { user, signIn } = useAuth();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const requested = params.get('next') || '/';
  const next = requested.startsWith('/') && !requested.startsWith('//') ? requested : '/';

  const [form, setForm] = useState({ name: '', email: '', phone: '', password: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const set = (key) => (e) => setForm({ ...form, [key]: e.target.value });

  useEffect(() => {
    if (user) navigate(next, { replace: true });
  }, [user, next, navigate]);

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError('');
    try {
      const res = isLogin
        ? await api.login({ email: form.email, password: form.password })
        : await api.register(form);
      signIn(res);
    } catch (err) {
      setError(err.message);
      setBusy(false);
    }
  };

  return (
    <main className="auth-wrap">
      <section className="auth-side">
        <h1>Hot food, tracked to your door.</h1>
        <ul>
          <li>Live order tracking from kitchen to doorstep</li>
          <li>Clear bills with no surprise charges</li>
          <li>Pay with UPI, card or cash</li>
        </ul>
      </section>

      <section className="auth-form">
        <form onSubmit={submit}>
          <h2>{isLogin ? 'Welcome back' : 'Create your account'}</h2>
          <p className="muted">{isLogin ? 'Sign in to place and track orders.' : 'It takes less than a minute.'}</p>

          {error && <div className="alert alert-bad" role="alert">{error}</div>}

          {!isLogin && (
            <label className="field">Full name
              <input required value={form.name} onChange={set('name')} autoComplete="name" />
            </label>
          )}
          <label className="field">Email
            <input required type="email" value={form.email} onChange={set('email')} autoComplete="email" />
          </label>
          {!isLogin && (
            <label className="field">Phone (optional)
              <input value={form.phone} onChange={set('phone')} inputMode="tel" autoComplete="tel" />
            </label>
          )}
          <label className="field">Password
            <input required type="password" minLength={6} value={form.password} onChange={set('password')}
                   autoComplete={isLogin ? 'current-password' : 'new-password'} />
          </label>

          <button className="btn btn-primary btn-block btn-lg" disabled={busy}>
            {busy ? 'Please wait...' : isLogin ? 'Sign in' : 'Create account'}
          </button>

          <p className="muted switch-auth">
            {isLogin ? 'New to Munchly?' : 'Already have an account?'}{' '}
            <Link to={`${isLogin ? '/register' : '/login'}?next=${encodeURIComponent(next)}`}>
              {isLogin ? 'Create an account' : 'Sign in'}
            </Link>
          </p>
        </form>
      </section>
    </main>
  );
}
