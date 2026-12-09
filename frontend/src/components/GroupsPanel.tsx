import { useState, type FormEvent } from 'react';
import type { Group } from '../types';

interface GroupsPanelProps {
  groups: Group[];
  selectedGroupId: number | null;
  onSelectGroup: (groupId: number) => void;
  onCreateGroup: (name: string) => Promise<void>;
}

export function GroupsPanel({
  groups,
  selectedGroupId,
  onSelectGroup,
  onCreateGroup,
}: GroupsPanelProps) {
  const [name, setName] = useState('');
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    if (!name.trim()) return;
    setSubmitting(true);
    try {
      await onCreateGroup(name.trim());
      setName('');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <section className="card">
      <h2>Tus grupos ({groups.length})</h2>
      <form onSubmit={handleSubmit} className="row">
        <input
          type="text"
          placeholder="Nombre del grupo (ej. Asado)"
          value={name}
          onChange={(e) => setName(e.target.value)}
          required
        />
        <button type="submit" disabled={submitting}>
          {submitting ? '...' : 'Crear'}
        </button>
      </form>

      {groups.length === 0 ? (
        <p className="muted">Creá tu primer grupo para empezar.</p>
      ) : (
        <ul className="list">
          {groups.map((g) => (
            <li key={g.id}>
              <button
                type="button"
                className={`group-btn ${selectedGroupId === g.id ? 'active' : ''}`}
                onClick={() => onSelectGroup(g.id)}
              >
                <span>{g.name}</span>
                <span className="badge">#{g.id}</span>
              </button>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
