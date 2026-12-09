export interface User {
  id: number;
  name: string;
  email: string;
  createdAt: string;
}

export interface AuthSession {
  token: string;
  user: User;
}

export interface Group {
  id: number;
  name: string;
  createdAt: string;
}

export interface GroupMember {
  id: number;
  groupId: number;
  userId: number;
  userName: string;
  userEmail: string;
  joinedAt: string;
}

export interface ExpenseSplit {
  userId: number;
  userName: string;
  owedCents: number;
}

export interface Expense {
  id: number;
  groupId: number;
  description: string;
  amountCents: number;
  paidById: number;
  paidByName: string;
  createdAt: string;
  splits: ExpenseSplit[];
}

export interface UserSummary {
  id: number;
  name: string;
  email: string;
}

export interface MemberBalance {
  user: UserSummary;
  totalPaidCents: number;
  totalOwedCents: number;
  netBalanceCents: number;
}

export interface Transfer {
  fromUser: UserSummary;
  toUser: UserSummary;
  amountCents: number;
}

export interface GroupBalance {
  groupId: number;
  balances: MemberBalance[];
  transfers: Transfer[];
}

export interface UserDebt {
  groupId: number;
  groupName: string;
  totalOwedCents: number;
  transfers: Transfer[];
}

export interface Settlement {
  id: number;
  groupId: number;
  fromUser: UserSummary;
  toUser: UserSummary;
  amountCents: number;
  paidAt: string;
}

export interface CreateSettlementPayload {
  fromUserId: number;
  toUserId: number;
  amountCents: number;
}

export interface LoginPayload {
  email: string;
  password: string;
}

export interface RegisterPayload {
  name: string;
  email: string;
  password: string;
}

export interface CreateGroupPayload {
  name: string;
}

export interface AddGroupMemberPayload {
  email: string;
}

export interface AddExpensePayload {
  description: string;
  amountCents: number;
  paidById: number;
  participantIds: number[];
}
