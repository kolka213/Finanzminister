import { Routes } from '@angular/router';
import { AccountsPage } from './pages/accounts/accounts';
import { BookingsPage } from './pages/bookings/bookings';
import { BudgetsPage } from './pages/budgets/budgets';
import { ContractsPage } from './pages/contracts/contracts';
import { ProfilePage } from './pages/profile/profile';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
  {
    path: 'dashboard',
    loadComponent: () => import('./pages/dashboard/dashboard').then((m) => m.DashboardPage),
    title: 'nav.dashboard',
  },
  { path: 'umsaetze', component: BookingsPage, title: 'nav.bookings' },
  { path: 'vertraege', component: ContractsPage, title: 'nav.contracts' },
  { path: 'budgets', component: BudgetsPage, title: 'nav.budgets' },
  {
    path: 'depot',
    loadComponent: () => import('./pages/portfolio/portfolio').then((m) => m.PortfolioPage),
    title: 'nav.portfolio',
  },
  { path: 'konten', component: AccountsPage, title: 'nav.accounts' },
  { path: 'profil', component: ProfilePage, title: 'nav.profile' },
  { path: '**', redirectTo: 'dashboard' },
];
