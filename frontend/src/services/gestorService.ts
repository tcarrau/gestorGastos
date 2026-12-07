import { apiFetch } from './api';
import type {
  AddExpensePayload,
  AddGroupMemberPayload,
  CreateGroupPayload,
  CreateUserPayload,
  Expense,
  Group,
  GroupBalance,
  GroupMember,
  User,
} from '../types';

export const gestorService = {
  getUsers: () => apiFetch<User[]>('/users'),

  createUser: (payload: CreateUserPayload) =>
    apiFetch<User>('/users', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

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
};

export function formatCents(cents: number): string {
  const sign = cents < 0 ? '-' : '';
  const abs = Math.abs(cents);
  return `${sign}$${(abs / 100).toFixed(2)}`;
}
