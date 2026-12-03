import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

@Component({
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  selector: 'app-root',
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App {
  protected readonly navigation = [
    { path: '/dashboard', label: 'Dashboard' },
    { path: '/umsaetze', label: 'Umsätze' },
    { path: '/vertraege', label: 'Verträge' },
    { path: '/budgets', label: 'Budgets' },
    { path: '/konten', label: 'Konten' },
  ];
}
