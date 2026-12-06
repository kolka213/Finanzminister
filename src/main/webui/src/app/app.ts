import { Component, DestroyRef, HostListener, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  ActivatedRoute,
  NavigationEnd,
  Router,
  RouterLink,
  RouterLinkActive,
  RouterOutlet,
} from '@angular/router';
import { filter } from 'rxjs';
import { AppInfoService } from './api/app-info.service';
import { UserService } from './api/user.service';
import { I18n } from './i18n/i18n';
import { LANGUAGES, Language } from './i18n/language';
import { TranslatePipe } from './i18n/translate.pipe';

const DESKTOP_QUERY = '(min-width: 900px)';

@Component({
  imports: [RouterOutlet, RouterLink, RouterLinkActive, TranslatePipe],
  selector: 'app-root',
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App {
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  protected readonly i18n = inject(I18n);
  protected readonly userService = inject(UserService);
  protected readonly appInfoService = inject(AppInfoService);
  protected readonly languages = LANGUAGES;

  protected readonly navigation = [
    {
      path: '/dashboard',
      label: 'nav.dashboard',
      icon: 'M3 13h8V3H3v10zm0 8h8v-6H3v6zm10 0h8V11h-8v10zm0-18v6h8V3h-8z',
    },
    {
      path: '/prognose',
      label: 'nav.forecast',
      icon: 'M3 17l6-6 4 4 7-7v5h2V4h-9v2h5l-5 5-4-4-8 8 2 2zm0 3h18v2H3v-2z',
    },
    {
      path: '/umsaetze',
      label: 'nav.bookings',
      icon: 'M4 6h16v2H4V6zm0 5h16v2H4v-2zm0 5h10v2H4v-2z',
    },
    {
      path: '/vertraege',
      label: 'nav.contracts',
      icon: 'M6 2h9l5 5v15H6V2zm8 1.5V8h4.5L14 3.5zM8 12h10v2H8v-2zm0 4h10v2H8v-2z',
    },
    {
      path: '/budgets',
      label: 'nav.budgets',
      icon: 'M12 2a10 10 0 1 0 10 10h-10V2zm2 0v8h8a10 10 0 0 0-8-8z',
    },
    {
      path: '/depot',
      label: 'nav.portfolio',
      icon: 'M3 3h2v16h16v2H3V3zm4 12l4-5 3 3 5-6 1.5 1.3-6.4 7.6-3-3-2.6 3.3L7 15z',
    },
    {
      path: '/sparziele',
      label: 'nav.savingsGoals',
      icon: 'M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zm0 4a6 6 0 1 1 0 12 6 6 0 0 1 0-12zm0 3a3 3 0 1 0 0 6 3 3 0 0 0 0-6z',
    },
    {
      path: '/konten',
      label: 'nav.accounts',
      icon: 'M2 8l10-5 10 5v2H2V8zm2 4h3v6H4v-6zm6.5 0h3v6h-3v-6zm6.5 0h3v6h-3v-6zM2 20h20v2H2v-2z',
    },
    {
      path: '/profil',
      label: 'nav.profile',
      icon: 'M12 12a5 5 0 1 0 0-10 5 5 0 0 0 0 10zm0 2c-4.4 0-9 2.2-9 5v3h18v-3c0-2.8-4.6-5-9-5z',
    },
  ];

  /** On small screens: menu as a slide-out sidebar. */
  protected readonly menuOpen = signal(false);
  /** On large screens: sidebar collapsed (icons only). */
  protected readonly collapsed = signal(false);
  protected readonly pageTitle = signal('');

  private readonly desktop = window.matchMedia?.(DESKTOP_QUERY);

  constructor() {
    this.userService.loadMe().subscribe();
    this.appInfoService.load().subscribe();
    this.router.events
      .pipe(
        filter((event) => event instanceof NavigationEnd),
        takeUntilDestroyed(inject(DestroyRef)),
      )
      .subscribe(() => {
        this.menuOpen.set(false);
        this.pageTitle.set(this.currentTitle());
      });
  }

  protected toggleMenu(): void {
    if (this.desktop?.matches) {
      this.collapsed.update((value) => !value);
    } else {
      this.menuOpen.update((value) => !value);
    }
  }

  protected selectLanguage(language: Language): void {
    this.i18n.setLanguage(language);
  }

  protected closeMenu(): void {
    this.menuOpen.set(false);
  }

  @HostListener('document:keydown.escape')
  protected onEscape(): void {
    this.closeMenu();
  }

  private currentTitle(): string {
    let route = this.route.snapshot;
    while (route.firstChild) {
      route = route.firstChild;
    }
    return typeof route.title === 'string' ? this.i18n.t(route.title) : '';
  }
}
