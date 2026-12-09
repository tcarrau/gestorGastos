import { useState, type FormEvent } from 'react';
import { gestorService } from '../services/gestorService';
import type { AuthSession } from '../types';

interface RegisterPageProps {
  onSuccess: (session: AuthSession) => void;
  onSwitchToLogin: () => void;
}

export function RegisterPage({ onSuccess, onSwitchToLogin }: RegisterPageProps) {
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const session = await gestorService.register({
        name: name.trim(),
        email: email.trim(),
        password,
      });
      onSuccess(session);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al crear usuario');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="auth-container">
      <section className="card auth-card">
        <h1>Crear usuario</h1>
        <p className="muted">Registrate para crear grupos y dividir gastos.</p>

        {error && (
          <div className="error-banner" role="alert">
            <span>{error}</span>
          </div>
        )}

        <form onSubmit={handleSubmit} className="stack">
          <label className="field">
            <span>Nombre</span>
            <input
              type="text"
              placeholder="Tomás"
              value={name}
              onChange={(e) => setName(e.target.value)}
              autoComplete="name"
              required
            />
          </label>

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
            <span>Contraseña (mín. 6 caracteres)</span>
            <input
              type="password"
              placeholder="••••••••"
              minLength={6}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              autoComplete="new-password"
              required
            />
          </label>

          <button type="submit" disabled={submitting}>
            {submitting ? 'Creando cuenta...' : 'Crear cuenta y entrar'}
          </button>
        </form>

        <p className="auth-switch muted">
          ¿Ya tenés cuenta?{' '}
          <button type="button" className="link-btn" onClick={onSwitchToLogin}>
            Iniciar sesión
          </button>
        </p>
      </section>
    </div>
  );
}
