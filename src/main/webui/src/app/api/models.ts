export type BankFormat = 'SPARKASSE_CSV_CAMT_V2' | 'TRADE_REPUBLIC_CSV' | 'MANUAL';

export interface Account {
  id: number;
  name: string;
  iban: string | null;
  bankFormat: BankFormat;
  currency: string;
  createdAt: string;
  balance: number | null;
  balanceDate: string | null;
}

export interface CreateAccountRequest {
  name: string;
  iban: string | null;
  bankFormat: BankFormat;
}

export type CategoryKind = 'INCOME' | 'EXPENSE' | 'TRANSFER';

export interface Category {
  id: number;
  name: string;
  kind: CategoryKind;
  parentId: number | null;
  color: string;
}

export const BANK_FORMAT_LABELS: Record<BankFormat, string> = {
  SPARKASSE_CSV_CAMT_V2: 'Sparkasse / Ospa (CSV-CAMT V2)',
  TRADE_REPUBLIC_CSV: 'Trade Republic (CSV)',
  MANUAL: 'Manuell',
};

export type BookingStatus = 'BOOKED' | 'PENDING';

export interface Booking {
  id: number;
  accountId: number;
  accountName: string;
  bookingDate: string;
  valueDate: string | null;
  amount: number;
  currency: string;
  bookingText: string | null;
  purpose: string | null;
  counterpartyName: string | null;
  counterpartyIban: string | null;
  creditorId: string | null;
  mccCode: string | null;
  status: BookingStatus;
  categoryId: number | null;
  categoryName: string | null;
  categoryColor: string | null;
  categoryManual: boolean;
}

export interface BookingPage {
  items: Booking[];
  totalCount: number;
  page: number;
  size: number;
  income: number;
  expenses: number;
}

export interface BookingQuery {
  accountId?: number | null;
  categoryId?: number | null;
  contractId?: number | null;
  uncategorized?: boolean;
  from?: string | null;
  to?: string | null;
  search?: string | null;
  page?: number;
  size?: number;
}

export interface ImportResult {
  total: number;
  imported: number;
  duplicates: number;
  pendingReplaced: number;
  uncategorized: number;
}

export interface Rule {
  id: number;
  categoryId: number;
  categoryName: string;
  field: string;
  matchType: string;
  pattern: string;
  priority: number;
}

export interface AssignCategoryResult {
  booking: Booking;
  rule: Rule | null;
  recategorized: number;
}

export type BillingInterval = 'WEEKLY' | 'MONTHLY' | 'QUARTERLY' | 'HALF_YEARLY' | 'YEARLY';

export const INTERVAL_LABELS: Record<BillingInterval, string> = {
  WEEKLY: 'wöchentlich',
  MONTHLY: 'monatlich',
  QUARTERLY: 'vierteljährlich',
  HALF_YEARLY: 'halbjährlich',
  YEARLY: 'jährlich',
};

export interface Contract {
  id: number;
  name: string;
  categoryId: number | null;
  categoryName: string | null;
  categoryColor: string | null;
  interval: BillingInterval;
  expectedAmount: number;
  monthlyCost: number;
  firstSeen: string | null;
  lastSeen: string | null;
  nextDue: string | null;
  active: boolean;
  ignored: boolean;
  bookingCount: number;
}

export interface ContractOverview {
  contracts: Contract[];
  monthlyFixedCosts: number;
}

export interface Budget {
  id: number;
  categoryId: number;
  categoryName: string;
  categoryColor: string;
  monthlyLimit: number;
  spent: number;
  remaining: number;
  percent: number;
}

export interface BudgetOverview {
  month: string;
  budgets: Budget[];
  totalLimit: number;
  totalSpent: number;
}

export interface MonthlyCashflow {
  month: string;
  income: number;
  expenses: number;
  net: number;
}

export interface CategorySpending {
  categoryId: number | null;
  name: string;
  color: string;
  amount: number;
}

export interface BalancePoint {
  date: string;
  balance: number;
}

export interface Dashboard {
  from: string;
  to: string;
  income: number;
  expenses: number;
  savingsRate: number | null;
  monthlyFixedCosts: number;
  uncategorizedCount: number;
  months: MonthlyCashflow[];
  categories: CategorySpending[];
  balances: BalancePoint[];
}
