import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { User } from '../../api/models';
import { UserService } from '../../api/user.service';
import { I18n } from '../../i18n/i18n';
import { TranslatePipe } from '../../i18n/translate.pipe';

/** Same minimum as the backend (UserService.MIN_PASSWORD_LENGTH). */
const MIN_PASSWORD_LENGTH = 8;

/**
 * The logged-in user's own password and, for admins, the user management.
 */
@Component({
  selector: 'app-profile',
  imports: [ReactiveFormsModule, DatePipe, TranslatePipe],
  templateUrl: './profile.html',
  styleUrl: './profile.scss',
})
export class ProfilePage implements OnInit {
  protected readonly userService = inject(UserService);
  private readonly fb = inject(FormBuilder);
  private readonly i18n = inject(I18n);

  protected readonly minLength = MIN_PASSWORD_LENGTH;
  protected readonly users = signal<User[]>([]);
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

  protected readonly resetForm = this.fb.nonNullable.group({
    password: ['', [Validators.required, Validators.minLength(MIN_PASSWORD_LENGTH)]],
  });

  ngOnInit(): void {
    if (this.userService.me()) {
      this.reloadUsers();
    } else {
      this.userService.loadMe().subscribe(() => this.reloadUsers());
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
    this.userService.changeOwnPassword(value.currentPassword, value.newPassword).subscribe({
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

  protected createUser(): void {
    if (this.userForm.invalid) {
      this.userForm.markAllAsTouched();
      this.usersMessage.set({
        text: this.i18n.t('profile.userInvalid', { min: MIN_PASSWORD_LENGTH }),
        error: true,
      });
      return;
    }
    this.userService.create(this.userForm.getRawValue()).subscribe({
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

  protected startReset(user: User): void {
    this.resetForm.reset();
    this.resetting.set(this.resetting() === user.id ? null : user.id);
  }

  protected resetPassword(user: User): void {
    if (this.resetForm.invalid) {
      this.usersMessage.set({
        text: this.i18n.t('profile.passwordTooShort', { min: MIN_PASSWORD_LENGTH }),
        error: true,
      });
      return;
    }
    this.userService.setPassword(user.id, this.resetForm.getRawValue().password).subscribe({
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

  protected remove(user: User): void {
    this.userService.delete(user.id).subscribe({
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

  private reloadUsers(): void {
    if (this.userService.me()?.admin) {
      this.userService.list().subscribe((users) => this.users.set(users));
    }
  }

  private showUsersError(err: HttpErrorResponse): void {
    this.usersMessage.set({
      text: this.i18n.errorMessage(err, 'common.serverUnreachable'),
      error: true,
    });
  }
}
