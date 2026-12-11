import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { PriceProviderStatus, PriceProviderType, UserDto } from '../../api/models';
import { MeService, PortfolioService, UsersService } from '../../api/services';
import { Session } from '../../core/session';
import { I18n } from '../../i18n/i18n';
import { TranslatePipe } from '../../i18n/translate.pipe';

/** Same minimum as the backend (UserService.MIN_PASSWORD_LENGTH). */
const MIN_PASSWORD_LENGTH = 8;

/** Providers offered for price data; the backend's PriceProviderType. */
const PRICE_PROVIDERS: PriceProviderType[] = ['EODHD'];

/**
 * The logged-in user's own password, their price data provider and, for admins, the user management.
 */
@Component({
  selector: 'app-profile',
  imports: [ReactiveFormsModule, DatePipe, TranslatePipe],
  templateUrl: './profile.html',
  styleUrl: './profile.scss',
})
export class ProfilePage implements OnInit {
  protected readonly session = inject(Session);
  private readonly meService = inject(MeService);
  private readonly usersService = inject(UsersService);
  private readonly portfolioService = inject(PortfolioService);
  private readonly fb = inject(FormBuilder);
  private readonly i18n = inject(I18n);

  protected readonly minLength = MIN_PASSWORD_LENGTH;
  protected readonly users = signal<UserDto[]>([]);
  protected readonly priceProviders = PRICE_PROVIDERS;
  protected readonly priceProvider = signal<PriceProviderStatus | null>(null);
  protected readonly providerMessage = signal<{ text: string; error: boolean } | null>(null);
  protected readonly passwordMessage = signal<{ text: string; error: boolean } | null>(null);
  protected readonly usersMessage = signal<{ text: string; error: boolean } | null>(null);
  /** User whose password the admin is resetting. */
  protected readonly resetting = signal<number | null>(null);

  protected readonly passwordForm = this.fb.nonNullable.group({
    currentPassword: ['', Validators.required],
    newPassword: ['', [Validators.required, Validators.minLength(MIN_PASSWORD_LENGTH)]],
    repeatPassword: ['', Validators.required],
  });

  protected readonly userForm = this.fb.nonNullable.group({
    username: [
      '',
      [Validators.required, Validators.maxLength(60), Validators.pattern(/^[A-Za-z0-9._@-]+$/)],
    ],
    password: ['', [Validators.required, Validators.minLength(MIN_PASSWORD_LENGTH)]],
    admin: [false],
  });

  protected readonly providerForm = this.fb.nonNullable.group({
    provider: [PRICE_PROVIDERS[0], Validators.required],
    apiKey: ['', Validators.maxLength(200)],
  });

  protected readonly resetForm = this.fb.nonNullable.group({
    password: ['', [Validators.required, Validators.minLength(MIN_PASSWORD_LENGTH)]],
  });

  ngOnInit(): void {
    this.portfolioService.getPriceProvider().subscribe((status) => this.showProvider(status));
    if (this.session.user()) {
      this.reloadUsers();
    } else {
      this.session.loadUser().subscribe(() => this.reloadUsers());
    }
  }

  protected changePassword(): void {
    const value = this.passwordForm.getRawValue();
    if (this.passwordForm.invalid || value.newPassword !== value.repeatPassword) {
      this.passwordForm.markAllAsTouched();
      this.passwordMessage.set({
        text: this.i18n.t('profile.passwordInvalid', { min: MIN_PASSWORD_LENGTH }),
        error: true,
      });
      return;
    }
    const request = { currentPassword: value.currentPassword, newPassword: value.newPassword };
    this.meService.changeOwnPassword({ body: request }).subscribe({
      next: () => {
        this.passwordForm.reset();
        this.passwordMessage.set({ text: this.i18n.t('profile.passwordChanged'), error: false });
      },
      error: (err: HttpErrorResponse) =>
        this.passwordMessage.set({
          text: this.i18n.errorMessage(err, 'common.serverUnreachable'),
          error: true,
        }),
    });
  }

  protected saveProvider(): void {
    const value = this.providerForm.getRawValue();
    const apiKey = value.apiKey.trim();
    if (!apiKey && !this.priceProvider()?.provider) {
      this.providerMessage.set({ text: this.i18n.t('profile.keyMissing'), error: true });
      return;
    }
    this.portfolioService
      .savePriceProvider({ body: { provider: value.provider, apiKey: apiKey || null } })
      .subscribe({
        next: (status) => {
          this.showProvider(status);
          this.providerMessage.set({ text: this.i18n.t('profile.providerSaved'), error: false });
        },
        error: (err: HttpErrorResponse) =>
          this.providerMessage.set({
            text: this.i18n.errorMessage(err, 'common.serverUnreachable'),
            error: true,
          }),
      });
  }

  protected removeProvider(): void {
    this.portfolioService.deletePriceProvider().subscribe({
      next: () => {
        this.showProvider(null);
        this.providerMessage.set({ text: this.i18n.t('profile.providerRemoved'), error: false });
      },
      error: (err: HttpErrorResponse) =>
        this.providerMessage.set({
          text: this.i18n.errorMessage(err, 'common.serverUnreachable'),
          error: true,
        }),
    });
  }

  protected createUser(): void {
    if (this.userForm.invalid) {
      this.userForm.markAllAsTouched();
      this.usersMessage.set({
        text: this.i18n.t('profile.userInvalid', { min: MIN_PASSWORD_LENGTH }),
        error: true,
      });
      return;
    }
    this.usersService.createUser({ body: this.userForm.getRawValue() }).subscribe({
      next: (user) => {
        this.userForm.reset();
        this.usersMessage.set({
          text: this.i18n.t('profile.userCreated', { name: user.username }),
          error: false,
        });
        this.reloadUsers();
      },
      error: (err: HttpErrorResponse) => this.showUsersError(err),
    });
  }

  protected startReset(user: UserDto): void {
    this.resetForm.reset();
    this.resetting.set(this.resetting() === user.id ? null : user.id);
  }

  protected resetPassword(user: UserDto): void {
    if (this.resetForm.invalid) {
      this.usersMessage.set({
        text: this.i18n.t('profile.passwordTooShort', { min: MIN_PASSWORD_LENGTH }),
        error: true,
      });
      return;
    }
    const request = { password: this.resetForm.getRawValue().password };
    this.usersService.setUserPassword({ id: user.id, body: request }).subscribe({
      next: () => {
        this.resetting.set(null);
        this.usersMessage.set({
          text: this.i18n.t('profile.passwordReset', { name: user.username }),
          error: false,
        });
      },
      error: (err: HttpErrorResponse) => this.showUsersError(err),
    });
  }

  protected remove(user: UserDto): void {
    this.usersService.deleteUser({ id: user.id }).subscribe({
      next: () => {
        this.usersMessage.set({
          text: this.i18n.t('profile.userDeleted', { name: user.username }),
          error: false,
        });
        this.reloadUsers();
      },
      error: (err: HttpErrorResponse) => this.showUsersError(err),
    });
  }

  /** Shows the stored provider; the API key itself never comes back from the server. */
  private showProvider(status: PriceProviderStatus | null): void {
    this.priceProvider.set(status);
    this.providerForm.reset({ provider: status?.provider ?? PRICE_PROVIDERS[0], apiKey: '' });
  }

  private reloadUsers(): void {
    if (this.session.user()?.admin) {
      this.usersService.listUsers().subscribe((users) => this.users.set(users));
    }
  }

  private showUsersError(err: HttpErrorResponse): void {
    this.usersMessage.set({
      text: this.i18n.errorMessage(err, 'common.serverUnreachable'),
      error: true,
    });
  }
}
