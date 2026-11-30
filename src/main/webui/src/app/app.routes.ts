import { Routes } from '@angular/router';
import { AccountsPage } from './pages/accounts/accounts';
import { BookingsPage } from './pages/bookings/bookings';
import { BudgetsPage } from './pages/budgets/budgets';
import { ContractsPage } from './pages/contracts/contracts';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
  {
    path: 'dashboard',
    loadComponent: () => import('./pages/dashboard/dashboard').then((m) => m.DashboardPage),
    title: 'Dashboard',
  },
  { path: 'umsaetze', component: BookingsPage, title: 'Umsätze' },
  { path: 'vertraege', component: ContractsPage, title: 'Verträge' },
  { path: 'budgets', component: BudgetsPage, title: 'Budgets' },
  { path: 'konten', component: AccountsPage, title: 'Konten' },
  { path: '**', redirectTo: 'dashboard' },
];
