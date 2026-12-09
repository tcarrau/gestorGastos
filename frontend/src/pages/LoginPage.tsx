import { useState, type FormEvent } from 'react';
import { gestorService } from '../services/gestorService';
import type { AuthSession } from '../types';

interface LoginPageProps {
  onSuccess: (session: AuthSession) => void;
  onSwitchToRegister: () => void;
}

export function LoginPage({ onSuccess, onSwitchToRegister }: LoginPageProps) {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const session = await gestorService.login({
        email: email.trim(),
        password,
      });
      onSuccess(session);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al iniciar sesión');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="auth-container">
      <section className="card auth-card">
        <h1>Iniciar sesión</h1>
        <p className="muted">Ingresá para ver tus grupos, gastos y balances.</p>

        {error && (
          <div className="error-banner" role="alert">
            <span>{error}</span>
          </div>
        )}

        <form onSubmit={handleSubmit} className="stack">
          <label className="field">
            <span>Email</span>
            <input
              type="email"
              placeholder="tomas@mail.com"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              autoComplete="email"
              required
            />
          </label>

          <label className="field">
            <span>Contraseña</span>
            <input
              type="password"
              placeholder="••••••••"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              autoComplete="current-password"
              required
            />
          </label>

          <button type="submit" disabled={submitting}>
            {submitting ? 'Ingresando...' : 'Entrar'}
          </button>
        </form>

        <p className="auth-switch muted">
          ¿No tenés cuenta?{' '}
          <button type="button" className="link-btn" onClick={onSwitchToRegister}>
            Crear usuario
          </button>
        </p>
      </section>
    </div>
  );
}
