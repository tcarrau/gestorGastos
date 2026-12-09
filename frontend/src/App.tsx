import { useCallback, useEffect, useState } from 'react';
import { GroupDetailPanel } from './components/GroupDetailPanel';
import { GroupsPanel } from './components/GroupsPanel';
import { LoginPage } from './pages/LoginPage';
import { MyDebtsPage } from './pages/MyDebtsPage';
import { RegisterPage } from './pages/RegisterPage';
import { AUTH_UNAUTHORIZED_EVENT, loadStoredSession, saveStoredSession } from './services/api';
import { gestorService } from './services/gestorService';
import type {
  AuthSession,
  CreateSettlementPayload,
  Expense,
  Group,
  GroupBalance,
  GroupMember,
  Settlement,
  User,
  UserDebt,
} from './types';

export default function App() {
  const [session, setSession] = useState<AuthSession | null>(() => loadStoredSession());
  const [authView, setAuthView] = useState<'login' | 'register'>('login');
  const [activePage, setActivePage] = useState<'groups' | 'debts'>('groups');

  const [users, setUsers] = useState<User[]>([]);
  const [groups, setGroups] = useState<Group[]>([]);
  const [selectedGroupId, setSelectedGroupId] = useState<number | null>(null);

  const [members, setMembers] = useState<GroupMember[]>([]);
  const [expenses, setExpenses] = useState<Expense[]>([]);
  const [balance, setBalance] = useState<GroupBalance | null>(null);
  const [settlements, setSettlements] = useState<Settlement[]>([]);

  const [debtsCache, setDebtsCache] = useState<UserDebt[] | null>(null);
  const [loadingDebts, setLoadingDebts] = useState(false);
  const [debtsError, setDebtsError] = useState<string | null>(null);

  const [loadingDetail, setLoadingDetail] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadDashboardData = useCallback(async () => {
    setError(null);
    try {
      const [loadedUsers, loadedGroups] = await Promise.all([
        gestorService.getUsers(),
        gestorService.getGroups(),
      ]);
      setUsers(loadedUsers);
      setGroups(loadedGroups);
      setSelectedGroupId((prev) =>
        prev !== null && loadedGroups.some((g) => g.id === prev)
          ? prev
          : (loadedGroups[0]?.id ?? null)
      );
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al cargar tus grupos');
    }
  }, []);

  const loadGroupDetail = useCallback(async (groupId: number) => {
    setLoadingDetail(true);
    setError(null);
    try {
      const [loadedMembers, loadedExpenses, loadedBalance, loadedSettlements] = await Promise.all([
        gestorService.getGroupMembers(groupId),
        gestorService.getGroupExpenses(groupId),
        gestorService.getGroupBalances(groupId),
        gestorService.getGroupSettlements(groupId),
      ]);
      setMembers(loadedMembers);
      setExpenses(loadedExpenses);
      setBalance(loadedBalance);
      setSettlements(loadedSettlements);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al cargar el detalle del grupo');
    } finally {
      setLoadingDetail(false);
    }
  }, []);

  const fetchDebts = useCallback(async () => {
    if (!session) return;
    setLoadingDebts(true);
    setDebtsError(null);
    try {
      const data = await gestorService.getUserDebts(session.user.id);
      setDebtsCache(data);
    } catch (err) {
      setDebtsError(err instanceof Error ? err.message : 'Error al cargar tus deudas');
    } finally {
      setLoadingDebts(false);
    }
  }, [session]);

  const loadDebtsIfNeeded = useCallback(() => {
    if (debtsCache === null && !loadingDebts && debtsError === null) {
      void fetchDebts();
    }
  }, [debtsCache, loadingDebts, debtsError, fetchDebts]);

  useEffect(() => {
    if (session) {
      void loadDashboardData();
    }
  }, [session, loadDashboardData]);

  useEffect(() => {
    if (session && activePage === 'groups' && selectedGroupId !== null) {
      void loadGroupDetail(selectedGroupId);
    } else if (selectedGroupId === null) {
      setMembers([]);
      setExpenses([]);
      setBalance(null);
    }
  }, [session, activePage, selectedGroupId, loadGroupDetail]);

  function handleAuthSuccess(newSession: AuthSession) {
    saveStoredSession(newSession);
    setDebtsCache(null);
    setActivePage('groups');
    setSession(newSession);
  }

  const handleLogout = useCallback(() => {
    saveStoredSession(null);
    setSession(null);
    setGroups([]);
    setUsers([]);
    setSelectedGroupId(null);
    setMembers([]);
    setExpenses([]);
    setBalance(null);
    setSettlements([]);
    setDebtsCache(null);
    setDebtsError(null);
    setError(null);
    setActivePage('groups');
    setAuthView('login');
  }, []);

  useEffect(() => {
    window.addEventListener(AUTH_UNAUTHORIZED_EVENT, handleLogout);
    return () => window.removeEventListener(AUTH_UNAUTHORIZED_EVENT, handleLogout);
  }, [handleLogout]);

  async function handleCreateGroup(name: string) {
    setError(null);
    try {
      const created = await gestorService.createGroup({ name });
      setGroups((prev) => [created, ...prev]);
      setSelectedGroupId(created.id);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al crear grupo');
      throw err;
    }
  }

  async function handleAddMember(email: string) {
    if (selectedGroupId === null) return;
    setError(null);
    try {
      await gestorService.addGroupMember(selectedGroupId, { email });
      await loadGroupDetail(selectedGroupId);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al agregar miembro');
      throw err;
    }
  }

  async function handleAddExpense(payload: {
    description: string;
    amountCents: number;
    paidById: number;
    participantIds: number[];
  }) {
    if (selectedGroupId === null) return;
    setError(null);
    try {
      const created = await gestorService.createExpense(selectedGroupId, payload);
      setExpenses((prev) => [created, ...prev]);
      setDebtsCache(null);
      const updatedBalance = await gestorService.getGroupBalances(selectedGroupId);
      setBalance(updatedBalance);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al crear gasto');
      throw err;
    }
  }

  async function handleRecordSettlement(payload: CreateSettlementPayload) {
    if (selectedGroupId === null) return;
    setError(null);
    try {
      const created = await gestorService.createSettlement(selectedGroupId, payload);
      setSettlements((prev) => [created, ...prev]);
      setDebtsCache(null);
      const updatedBalance = await gestorService.getGroupBalances(selectedGroupId);
      setBalance(updatedBalance);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al registrar el pago');
      throw err;
    }
  }

  function handleOpenGroupFromDebts(groupId: number) {
    setSelectedGroupId(groupId);
    setActivePage('groups');
  }

  if (!session) {
    return authView === 'login' ? (
      <LoginPage
        onSuccess={handleAuthSuccess}
        onSwitchToRegister={() => setAuthView('register')}
      />
    ) : (
      <RegisterPage
        onSuccess={handleAuthSuccess}
        onSwitchToLogin={() => setAuthView('login')}
      />
    );
  }

  const selectedGroup = groups.find((g) => g.id === selectedGroupId) ?? null;

  return (
    <div className="app">
      <header className="topbar">
        <div>
          <h1>Gestor de Gastos</h1>
          <span className="muted">
            Hola, <strong>{session.user.name}</strong> ({session.user.email})
          </span>
        </div>
        <div className="row">
          <button
            type="button"
            className={activePage === 'groups' ? '' : 'secondary'}
            onClick={() => setActivePage('groups')}
          >
            Tus grupos
          </button>
          <button
            type="button"
            className={activePage === 'debts' ? '' : 'secondary'}
            onClick={() => setActivePage('debts')}
          >
            Mis deudas
          </button>
          <button type="button" className="secondary" onClick={handleLogout}>
            Cerrar sesión
          </button>
        </div>
      </header>

      {activePage === 'debts' ? (
        <MyDebtsPage
          debts={debtsCache}
          loading={loadingDebts}
          error={debtsError}
          onLoadIfNeeded={loadDebtsIfNeeded}
          onReload={() => void fetchDebts()}
          onDismissError={() => setDebtsError(null)}
          onOpenGroup={handleOpenGroupFromDebts}
          onBack={() => setActivePage('groups')}
        />
      ) : (
        <>
          {error && (
            <div className="error-banner" role="alert">
              <span>{error}</span>
              <button type="button" className="close-btn" onClick={() => setError(null)}>
                ×
              </button>
            </div>
          )}

          <div className="layout">
            <aside className="sidebar">
              <GroupsPanel
                groups={groups}
                selectedGroupId={selectedGroupId}
                onSelectGroup={setSelectedGroupId}
                onCreateGroup={handleCreateGroup}
              />
            </aside>

            <main className="main">
              {selectedGroup ? (
                <GroupDetailPanel
                  group={selectedGroup}
                  currentUserId={session.user.id}
                  allUsers={users}
                  members={members}
                  expenses={expenses}
                  balance={balance}
                  settlements={settlements}
                  loading={loadingDetail}
                  onAddMember={handleAddMember}
                  onAddExpense={handleAddExpense}
                  onRecordSettlement={handleRecordSettlement}
                  onRefresh={() => void loadGroupDetail(selectedGroup.id)}
                />
              ) : (
                <section className="card empty-state">
                  <p className="muted">
                    Todavía no pertenecés a ningún grupo. Creá uno a la izquierda o pedí que te agreguen con tu email ({session.user.email}).
                  </p>
                </section>
              )}
            </main>
          </div>
        </>
      )}
    </div>
  );
}
