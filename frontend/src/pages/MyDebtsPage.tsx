import { useCallback, useEffect, useState } from 'react';
import { formatCents, gestorService } from '../services/gestorService';
import type { UserDebt } from '../types';

interface MyDebtsPageProps {
  userId: number;
  onOpenGroup: (groupId: number) => void;
  onBack: () => void;
}

export function MyDebtsPage({ userId, onOpenGroup, onBack }: MyDebtsPageProps) {
  const [debts, setDebts] = useState<UserDebt[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadDebts = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await gestorService.getUserDebts(userId);
      setDebts(data);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al cargar tus deudas');
    } finally {
      setLoading(false);
    }
  }, [userId]);

  useEffect(() => {
    void loadDebts();
  }, [loadDebts]);

  const totalOwedCents = debts.reduce((acc, d) => acc + d.totalOwedCents, 0);

  return (
    <div className="detail-stack">
      <div className="detail-header">
        <div>
          <h1>Mis deudas actuales</h1>
          <span className="muted">
            {loading
              ? 'Calculando balances...'
              : debts.length === 0
                ? 'Estás al día en todos tus grupos'
                : `Total adeudado: ${formatCents(totalOwedCents)}`}
          </span>
        </div>
        <div className="row">
          <button type="button" className="secondary" onClick={() => void loadDebts()} disabled={loading}>
            {loading ? 'Cargando...' : 'Recargar'}
          </button>
          <button type="button" className="secondary" onClick={onBack}>
            Volver a grupos
          </button>
        </div>
      </div>

      {error && (
        <div className="error-banner" role="alert">
          <span>{error}</span>
          <button type="button" className="close-btn" onClick={() => setError(null)}>
            ×
          </button>
        </div>
      )}

      {loading ? (
        <section className="card empty-state">
          <p className="muted">Cargando tus deudas...</p>
        </section>
      ) : debts.length === 0 ? (
        <section className="card empty-state">
          <p className="muted">No tenés deudas actuales en ningún grupo.</p>
        </section>
      ) : (
        <div className="detail-stack">
          {debts.map((debt) => (
            <section key={debt.groupId} className="card">
              <div className="panel-header">
                <h2>{debt.groupName}</h2>
                <div className="row">
                  <span className="negative amount">{formatCents(debt.totalOwedCents)}</span>
                  <button
                    type="button"
                    className="secondary"
                    onClick={() => onOpenGroup(debt.groupId)}
                  >
                    Ver grupo
                  </button>
                </div>
              </div>

              <ul className="list">
                {debt.transfers.map((t, idx) => (
                  <li key={`${t.toUser.id}-${idx}`} className="transfer-item">
                    <span>
                      Debés a <strong>{t.toUser.name}</strong>{' '}
                      <span className="muted">({t.toUser.email})</span>
                    </span>
                    <span className="negative amount">{formatCents(t.amountCents)}</span>
                  </li>
                ))}
              </ul>
            </section>
          ))}
        </div>
      )}
    </div>
  );
}
