import { useEffect, useState, type FormEvent } from 'react';
import { formatCents } from '../services/gestorService';
import type { Expense, Group, GroupBalance, GroupMember, User } from '../types';

interface GroupDetailPanelProps {
  group: Group;
  allUsers: User[];
  members: GroupMember[];
  expenses: Expense[];
  balance: GroupBalance | null;
  loading: boolean;
  onAddMember: (email: string) => Promise<void>;
  onAddExpense: (payload: {
    description: string;
    amountCents: number;
    paidById: number;
    participantIds: number[];
  }) => Promise<void>;
  onRefresh: () => void;
}

export function GroupDetailPanel({
  group,
  allUsers,
  members,
  expenses,
  balance,
  loading,
  onAddMember,
  onAddExpense,
  onRefresh,
}: GroupDetailPanelProps) {
  const [memberEmail, setMemberEmail] = useState('');
  const [addingMember, setAddingMember] = useState(false);

  const [description, setDescription] = useState('');
  const [amountInput, setAmountInput] = useState('');
  const [paidById, setPaidById] = useState<number | ''>('');
  const [participantIds, setParticipantIds] = useState<number[]>([]);
  const [addingExpense, setAddingExpense] = useState(false);

  useEffect(() => {
    const memberUserIds = members.map((m) => m.userId);
    setParticipantIds(memberUserIds);
    setPaidById((prev) =>
      typeof prev === 'number' && memberUserIds.includes(prev)
        ? prev
        : (memberUserIds[0] ?? '')
    );
  }, [members]);

  async function handleAddMember(e: FormEvent) {
    e.preventDefault();
    if (!memberEmail.trim()) return;
    setAddingMember(true);
    try {
      await onAddMember(memberEmail.trim());
      setMemberEmail('');
    } finally {
      setAddingMember(false);
    }
  }

  function toggleParticipant(userId: number) {
    setParticipantIds((prev) =>
      prev.includes(userId) ? prev.filter((id) => id !== userId) : [...prev, userId]
    );
  }

  async function handleAddExpense(e: FormEvent) {
    e.preventDefault();
    const numericAmount = Number(amountInput.replace(',', '.'));
    if (!description.trim() || Number.isNaN(numericAmount) || numericAmount <= 0) return;
    if (paidById === '' || participantIds.length === 0) return;

    setAddingExpense(true);
    try {
      await onAddExpense({
        description: description.trim(),
        amountCents: Math.round(numericAmount * 100),
        paidById,
        participantIds,
      });
      setDescription('');
      setAmountInput('');
    } finally {
      setAddingExpense(false);
    }
  }

  const memberEmails = new Set(members.map((m) => m.userEmail));
  const availableUsers = allUsers.filter((u) => !memberEmails.has(u.email));

  return (
    <div className="detail-stack">
      <div className="detail-header">
        <div>
          <h1>{group.name}</h1>
          <span className="muted">Grupo #{group.id}</span>
        </div>
        <button type="button" className="secondary" onClick={onRefresh} disabled={loading}>
          {loading ? 'Actualizando...' : 'Recargar'}
        </button>
      </div>

      {/* Miembros */}
      <section className="card">
        <h2>Miembros ({members.length})</h2>
        <form onSubmit={handleAddMember} className="row">
          <input
            type="email"
            list="available-users"
            placeholder="Email del usuario a agregar"
            value={memberEmail}
            onChange={(e) => setMemberEmail(e.target.value)}
            required
          />
          <datalist id="available-users">
            {availableUsers.map((u) => (
              <option key={u.id} value={u.email}>
                {u.name}
              </option>
            ))}
          </datalist>
          <button type="submit" disabled={addingMember}>
            {addingMember ? 'Agregando...' : 'Agregar miembro'}
          </button>
        </form>

        {members.length === 0 ? (
          <p className="muted">Agregá usuarios por email para registrar gastos.</p>
        ) : (
          <div className="chips">
            {members.map((m) => (
              <span key={m.id} className="chip">
                {m.userName} <small>({m.userEmail})</small>
              </span>
            ))}
          </div>
        )}
      </section>

      {/* Balances y transferencias */}
      <section className="card">
        <h2>Balances y transferencias mínimas</h2>
        {!balance || balance.balances.length === 0 ? (
          <p className="muted">Sin datos de balance todavía.</p>
        ) : (
          <>
            <table className="table">
              <thead>
                <tr>
                  <th>Miembro</th>
                  <th>Pagó</th>
                  <th>Le correspondía</th>
                  <th>Neto</th>
                </tr>
              </thead>
              <tbody>
                {balance.balances.map((b) => (
                  <tr key={b.user.id}>
                    <td>{b.user.name}</td>
                    <td>{formatCents(b.totalPaidCents)}</td>
                    <td>{formatCents(b.totalOwedCents)}</td>
                    <td
                      className={
                        b.netBalanceCents > 0
                          ? 'positive'
                          : b.netBalanceCents < 0
                            ? 'negative'
                            : 'muted'
                      }
                    >
                      {b.netBalanceCents > 0 ? '+' : ''}
                      {formatCents(b.netBalanceCents)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>

            <div className="transfers">
              <h3>Transferencias sugeridas</h3>
              {balance.transfers.length === 0 ? (
                <p className="muted">Todas las cuentas están saldadas.</p>
              ) : (
                <ul className="list">
                  {balance.transfers.map((t, idx) => (
                    <li key={`${t.fromUser.id}-${t.toUser.id}-${idx}`} className="transfer-item">
                      <span>
                        <strong>{t.fromUser.name}</strong> → <strong>{t.toUser.name}</strong>
                      </span>
                      <span className="amount">{formatCents(t.amountCents)}</span>
                    </li>
                  ))}
                </ul>
              )}
            </div>
          </>
        )}
      </section>

      {/* Gastos */}
      <section className="card">
        <h2>Gastos ({expenses.length})</h2>
        {members.length > 0 && (
          <form onSubmit={handleAddExpense} className="stack expense-form">
            <div className="row">
              <input
                type="text"
                placeholder="Descripción (ej. Asado)"
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                required
              />
              <input
                type="number"
                step="0.01"
                min="0.01"
                placeholder="Monto (ej. 150.00)"
                value={amountInput}
                onChange={(e) => setAmountInput(e.target.value)}
                required
              />
              <select
                value={paidById}
                onChange={(e) => setPaidById(Number(e.target.value))}
                required
              >
                {members.map((m) => (
                  <option key={m.userId} value={m.userId}>
                    Pagó: {m.userName}
                  </option>
                ))}
              </select>
            </div>

            <div className="participants">
              <span className="muted">Participantes:</span>
              {members.map((m) => (
                <label key={m.userId} className="checkbox-label">
                  <input
                    type="checkbox"
                    checked={participantIds.includes(m.userId)}
                    onChange={() => toggleParticipant(m.userId)}
                  />
                  {m.userName}
                </label>
              ))}
            </div>

            <button
              type="submit"
              disabled={addingExpense || participantIds.length === 0 || paidById === ''}
            >
              {addingExpense ? 'Guardando...' : 'Agregar gasto'}
            </button>
          </form>
        )}

        {expenses.length === 0 ? (
          <p className="muted">No hay gastos cargados en este grupo.</p>
        ) : (
          <ul className="list">
            {expenses.map((exp) => (
              <li key={exp.id} className="expense-item">
                <div className="expense-top">
                  <div>
                    <strong>{exp.description}</strong>
                    <span className="muted"> · Pagó {exp.paidByName}</span>
                  </div>
                  <span className="amount">{formatCents(exp.amountCents)}</span>
                </div>
                <div className="splits">
                  {exp.splits.map((s) => (
                    <span key={s.userId} className="split-pill">
                      {s.userName}: {formatCents(s.owedCents)}
                    </span>
                  ))}
                </div>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  );
}
