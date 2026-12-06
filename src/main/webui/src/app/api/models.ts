export type BankFormat = 'SPARKASSE_CSV_CAMT_V2' | 'TRADE_REPUBLIC_CSV' | 'VR_BANK_CSV' | 'MANUAL';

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
  /** Code of a default category; the UI translates its name. Null for categories created by the user. */
  code: string | null;
  kind: CategoryKind;
  parentId: number | null;
  color: string;
}

export const BANK_FORMATS: BankFormat[] = [
  'SPARKASSE_CSV_CAMT_V2',
  'TRADE_REPUBLIC_CSV',
  'VR_BANK_CSV',
  'MANUAL',
];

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
  categoryCode: string | null;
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
  categoryCode: string | null;
  field: string;
  matchType: string;
  pattern: string;
  priority: number;
  /** Default rule shared by all users; only an admin can delete it. */
  shared: boolean;
}

export interface AssignCategoryResult {
  booking: Booking;
  rule: Rule | null;
  recategorized: number;
}

export type BillingInterval = 'WEEKLY' | 'MONTHLY' | 'QUARTERLY' | 'HALF_YEARLY' | 'YEARLY';

export interface Contract {
  id: number;
  name: string;
  categoryId: number | null;
  categoryName: string | null;
  categoryCode: string | null;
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
  categoryCode: string | null;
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
  code: string | null;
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

export type ForecastEntryKind = 'CONTRACT' | 'INCOME';

export interface ForecastPoint {
  date: string;
  balance: number;
}

export interface ForecastEntry {
  date: string;
  name: string;
  kind: ForecastEntryKind;
  amount: number;
}

export interface Forecast {
  available: boolean;
  today: string;
  until: string;
  balance: number;
  endOfMonth: number;
  endBalance: number;
  lowest: ForecastPoint;
  variableMonthly: number;
  incomeMonthly: number;
  fixedCostsMonthly: number;
  points: ForecastPoint[];
  monthEnds: ForecastPoint[];
  entries: ForecastEntry[];
}

export interface User {
  id: number;
  username: string;
  admin: boolean;
  createdAt: string;
}

export interface CreateUserRequest {
  username: string;
  password: string;
  admin: boolean;
}

export type PriceSource = 'TRADE' | 'MANUAL';

export interface Holding {
  isin: string;
  name: string;
  quantity: number;
  netInvested: number;
  price: number;
  priceDate: string;
  priceSource: PriceSource;
  value: number;
  gain: number;
}

export interface Portfolio {
  holdings: Holding[];
  value: number;
  netInvested: number;
  gain: number;
}

export interface NetWorthPoint {
  date: string;
  cash: number;
  securities: number;
  total: number;
}

export interface SavingsGoal {
  id: number;
  name: string;
  targetAmount: number;
  targetDate: string | null;
  accountId: number | null;
  accountName: string | null;
  savedAmount: number;
  currentAmount: number;
  remaining: number;
  percent: number;
  monthlyRate: number | null;
  reached: boolean;
  overdue: boolean;
}

export interface SaveSavingsGoalRequest {
  name: string;
  targetAmount: number;
  targetDate: string | null;
  accountId: number | null;
  savedAmount: number;
}

/** Build information of the running backend. */
export interface AppInfo {
  version: string;
}
