import { apiFetch } from './api';
import type {
  AddExpensePayload,
  AddGroupMemberPayload,
  AuthSession,
  CreateGroupPayload,
  CreateSettlementPayload,
  Expense,
  Group,
  GroupBalance,
  GroupMember,
  LoginPayload,
  RegisterPayload,
  Settlement,
  User,
  UserDebt,
} from '../types';

export const gestorService = {
  login: (payload: LoginPayload) =>
    apiFetch<AuthSession>('/auth/login', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  register: (payload: RegisterPayload) =>
    apiFetch<AuthSession>('/auth/register', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  getUsers: () => apiFetch<User[]>('/users'),

  getUserDebts: (userId: number) => apiFetch<UserDebt[]>(`/users/${userId}/debts`),

  getGroups: () => apiFetch<Group[]>('/groups'),

  createGroup: (payload: CreateGroupPayload) =>
    apiFetch<Group>('/groups', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  getGroupMembers: (groupId: number) =>
    apiFetch<GroupMember[]>(`/groups/${groupId}/members`),

  addGroupMember: (groupId: number, payload: AddGroupMemberPayload) =>
    apiFetch<GroupMember>(`/groups/${groupId}/members`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  getGroupExpenses: (groupId: number) =>
    apiFetch<Expense[]>(`/groups/${groupId}/expenses`),

  createExpense: (groupId: number, payload: AddExpensePayload) =>
    apiFetch<Expense>(`/groups/${groupId}/expenses`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  getGroupBalances: (groupId: number) =>
    apiFetch<GroupBalance>(`/groups/${groupId}/balances`),

  getGroupSettlements: (groupId: number) =>
    apiFetch<Settlement[]>(`/groups/${groupId}/settlements`),

  createSettlement: (groupId: number, payload: CreateSettlementPayload) =>
    apiFetch<Settlement>(`/groups/${groupId}/settlements`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
};

export function formatCents(cents: number): string {
  const sign = cents < 0 ? '-' : '';
  const abs = Math.abs(cents);
  return `${sign}$${(abs / 100).toFixed(2)}`;
}
