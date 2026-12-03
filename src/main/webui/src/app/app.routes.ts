import { Routes } from '@angular/router';
import { AccountsPage } from './pages/accounts/accounts';
import { BookingsPage } from './pages/bookings/bookings';
import { BudgetsPage } from './pages/budgets/budgets';
import { ContractsPage } from './pages/contracts/contracts';
import { PlaceholderPage } from './pages/placeholder/placeholder';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'konten' },
  { path: 'dashboard', component: PlaceholderPage, data: { title: 'Dashboard', step: 'Schritt 4' } },
  { path: 'umsaetze', component: BookingsPage, title: 'Umsätze' },
  { path: 'vertraege', component: ContractsPage, title: 'Verträge' },
  { path: 'budgets', component: BudgetsPage, title: 'Budgets' },
  { path: 'konten', component: AccountsPage, title: 'Konten' },
  { path: '**', redirectTo: 'konten' },
];
