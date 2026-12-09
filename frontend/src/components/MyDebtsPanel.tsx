import { formatCents } from '../services/gestorService';
import type { UserDebt } from '../types';

interface MyDebtsPanelProps {
  debts: UserDebt[];
  onSelectGroup: (groupId: number) => void;
}

export function MyDebtsPanel({ debts, onSelectGroup }: MyDebtsPanelProps) {
  const totalOwedCents = debts.reduce((acc, d) => acc + d.totalOwedCents, 0);

  return (
    <section className="card">
      <div className="panel-header">
        <h2>Mis deudas ({debts.length})</h2>
        {totalOwedCents > 0 && (
          <span className="negative">{formatCents(totalOwedCents)}</span>
        )}
      </div>

      {debts.length === 0 ? (
        <p className="muted">No tenés deudas actuales.</p>
      ) : (
        <ul className="list">
          {debts.map((debt) => (
            <li key={debt.groupId} className="list-item debt-item">
              <div className="debt-top">
                <button
                  type="button"
                  className="link-btn"
                  onClick={() => onSelectGroup(debt.groupId)}
                >
                  {debt.groupName}
                </button>
                <span className="negative">{formatCents(debt.totalOwedCents)}</span>
              </div>
              {debt.transfers.map((t, idx) => (
                <span key={`${t.toUser.id}-${idx}`} className="muted">
                  A {t.toUser.name}: {formatCents(t.amountCents)}
                </span>
              ))}
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
