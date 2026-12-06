export interface Group {
  id: string;
  name: string;
  members: string[];
}

export interface Expense {
  id: string;
  groupId: string;
  description: string;
  amount: number;
  paidBy: string;
  createdAt: string;
}

export interface Debt {
  from: string;
  to: string;
  amount: number;
}
