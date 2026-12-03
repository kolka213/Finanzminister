export type BankFormat = 'SPARKASSE_CSV_CAMT_V2' | 'TRADE_REPUBLIC_CSV' | 'MANUAL';

export interface Account {
  id: number;
  name: string;
  iban: string | null;
  bankFormat: BankFormat;
  currency: string;
  createdAt: string;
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
