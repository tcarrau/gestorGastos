import { useCallback, useEffect, useState } from 'react';
import { GroupDetailPanel } from './components/GroupDetailPanel';
import { GroupsPanel } from './components/GroupsPanel';
import { UsersPanel } from './components/UsersPanel';
import { gestorService } from './services/gestorService';
import type { Expense, Group, GroupBalance, GroupMember, User } from './types';

export default function App() {
  const [users, setUsers] = useState<User[]>([]);
  const [groups, setGroups] = useState<Group[]>([]);
  const [selectedGroupId, setSelectedGroupId] = useState<number | null>(null);

  const [members, setMembers] = useState<GroupMember[]>([]);
  const [expenses, setExpenses] = useState<Expense[]>([]);
  const [balance, setBalance] = useState<GroupBalance | null>(null);

  const [loadingDetail, setLoadingDetail] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadInitialData = useCallback(async () => {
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
      setError(err instanceof Error ? err.message : 'Error al cargar datos iniciales');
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
    void loadInitialData();
  }, [loadInitialData]);

  useEffect(() => {
    if (selectedGroupId !== null) {
      void loadGroupDetail(selectedGroupId);
    } else {
      setMembers([]);
      setExpenses([]);
      setBalance(null);
    }
  }, [selectedGroupId, loadGroupDetail]);

  async function handleCreateUser(name: string, email: string) {
    setError(null);
    try {
      const created = await gestorService.createUser({ name, email });
      setUsers((prev) => [...prev, created]);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al crear usuario');
      throw err;
    }
  }

  async function handleCreateGroup(name: string) {
    setError(null);
    try {
      const created = await gestorService.createGroup({ name });
      setGroups((prev) => [...prev, created]);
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

  const selectedGroup = groups.find((g) => g.id === selectedGroupId) ?? null;

  return (
    <div className="app">
      <header className="topbar">
        <h1>Gestor de Gastos</h1>
        <button type="button" className="secondary" onClick={() => void loadInitialData()}>
          Recargar todo
        </button>
      </header>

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
          <UsersPanel users={users} onCreateUser={handleCreateUser} />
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
              <p className="muted">Seleccioná o creá un grupo en la columna izquierda para ver sus miembros, gastos y balances.</p>
            </section>
          )}
        </main>
      </div>
    </div>
  );
}
