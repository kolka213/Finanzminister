import { Routes } from '@angular/router';
import { AccountsPage } from './pages/accounts/accounts';
import { BookingsPage } from './pages/bookings/bookings';
import { PlaceholderPage } from './pages/placeholder/placeholder';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'konten' },
  { path: 'dashboard', component: PlaceholderPage, data: { title: 'Dashboard', step: 'Schritt 4' } },
  { path: 'umsaetze', component: BookingsPage, title: 'Umsätze' },
  { path: 'vertraege', component: PlaceholderPage, data: { title: 'Verträge', step: 'Schritt 3' } },
  { path: 'budgets', component: PlaceholderPage, data: { title: 'Budgets', step: 'Schritt 3' } },
  { path: 'konten', component: AccountsPage, title: 'Konten' },
  { path: '**', redirectTo: 'konten' },
];
