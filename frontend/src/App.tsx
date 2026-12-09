import { useCallback, useEffect, useState } from 'react';
import { GroupDetailPanel } from './components/GroupDetailPanel';
import { GroupsPanel } from './components/GroupsPanel';
import { LoginPage } from './pages/LoginPage';
import { MyDebtsPage } from './pages/MyDebtsPage';
import { RegisterPage } from './pages/RegisterPage';
import { loadStoredSession, saveStoredSession } from './services/api';
import { gestorService } from './services/gestorService';
import type {
  AuthSession,
  Expense,
  Group,
  GroupBalance,
  GroupMember,
  User,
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
      const [loadedMembers, loadedExpenses, loadedBalance] = await Promise.all([
        gestorService.getGroupMembers(groupId),
        gestorService.getGroupExpenses(groupId),
        gestorService.getGroupBalances(groupId),
      ]);
      setMembers(loadedMembers);
      setExpenses(loadedExpenses);
      setBalance(loadedBalance);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al cargar el detalle del grupo');
    } finally {
      setLoadingDetail(false);
    }
  }, []);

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
    setActivePage('groups');
    setSession(newSession);
  }

  function handleLogout() {
    saveStoredSession(null);
    setSession(null);
    setGroups([]);
    setUsers([]);
    setSelectedGroupId(null);
    setMembers([]);
    setExpenses([]);
    setBalance(null);
    setError(null);
    setActivePage('groups');
    setAuthView('login');
  }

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
      await gestorService.createExpense(selectedGroupId, payload);
      await loadGroupDetail(selectedGroupId);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al crear gasto');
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
          userId={session.user.id}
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
                  allUsers={users}
                  members={members}
                  expenses={expenses}
                  balance={balance}
                  loading={loadingDetail}
                  onAddMember={handleAddMember}
                  onAddExpense={handleAddExpense}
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
