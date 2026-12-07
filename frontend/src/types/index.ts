export interface User {
  id: number;
  name: string;
  email: string;
  createdAt: string;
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

export interface CreateUserPayload {
  name: string;
  email: string;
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
