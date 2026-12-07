import { useState, type FormEvent } from 'react';
import type { User } from '../types';

interface UsersPanelProps {
  users: User[];
  onCreateUser: (name: string, email: string) => Promise<void>;
}

export function UsersPanel({ users, onCreateUser }: UsersPanelProps) {
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    if (!name.trim() || !email.trim()) return;
    setSubmitting(true);
    try {
      await onCreateUser(name.trim(), email.trim());
      setName('');
      setEmail('');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <section className="card">
      <h2>Usuarios ({users.length})</h2>
      <form onSubmit={handleSubmit} className="stack">
        <input
          type="text"
          placeholder="Nombre (ej. Tomás)"
          value={name}
          onChange={(e) => setName(e.target.value)}
          required
        />
        <input
          type="email"
          placeholder="Email (ej. tomas@mail.com)"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          required
        />
        <button type="submit" disabled={submitting}>
          {submitting ? 'Creando...' : 'Crear usuario'}
        </button>
      </form>

      {users.length === 0 ? (
        <p className="muted">No hay usuarios todavía.</p>
      ) : (
        <ul className="list">
          {users.map((u) => (
            <li key={u.id} className="list-item">
              <strong>{u.name}</strong>
              <span className="muted">{u.email}</span>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
