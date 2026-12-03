import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { DatePipe } from '@angular/common';
import { AccountService } from '../../api/account.service';
import { Account, BANK_FORMATS, BankFormat, ImportResult } from '../../api/models';
import { I18n } from '../../i18n/i18n';
import { TranslatePipe } from '../../i18n/translate.pipe';

@Component({
  selector: 'app-accounts',
  imports: [ReactiveFormsModule, RouterLink, DatePipe, TranslatePipe],
  templateUrl: './accounts.html',
  styleUrl: './accounts.scss',
})
export class AccountsPage implements OnInit {
  private readonly accountService = inject(AccountService);
  private readonly fb = inject(FormBuilder);
  private readonly i18n = inject(I18n);

  protected readonly accounts = signal<Account[]>([]);
  protected readonly error = signal<string | null>(null);
  protected readonly importing = signal<number | null>(null);
  protected readonly importResults = signal<Record<number, ImportResult>>({});
  protected readonly formats = BANK_FORMATS;

  protected readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(120)]],
    iban: [''],
    bankFormat: ['SPARKASSE_CSV_CAMT_V2' as BankFormat, Validators.required],
  });

  ngOnInit(): void {
    this.reload();
  }

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const value = this.form.getRawValue();
    this.accountService
      .create({ name: value.name, iban: value.iban.trim() || null, bankFormat: value.bankFormat })
      .subscribe({
        next: () => {
          this.form.reset();
          this.error.set(null);
          this.reload();
        },
        error: (err: HttpErrorResponse) => this.error.set(this.describe(err)),
      });
  }

  protected importFile(account: Account, event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.item(0);
    if (!file) {
      return;
    }
    this.importing.set(account.id);
    this.error.set(null);
    this.accountService.importFile(account.id, file).subscribe({
      next: (result) => {
        this.importResults.update((results) => ({ ...results, [account.id]: result }));
        this.importing.set(null);
        input.value = '';
      },
      error: (err: HttpErrorResponse) => {
        this.error.set(this.i18n.errorMessage(err, 'accounts.importFailed'));
        this.importing.set(null);
        input.value = '';
      },
    });
  }

  protected saveBalance(account: Account, value: number): void {
    if (Number.isNaN(value) || value === account.balance) {
      return;
    }
    const today = new Date();
    const date = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`;
    this.accountService.updateBalance(account.id, value, date).subscribe(() => this.reload());
  }

  protected remove(account: Account): void {
    this.accountService.delete(account.id).subscribe(() => this.reload());
  }

  protected importSummary(result: ImportResult): string {
    return [
      this.i18n.t('accounts.imported', { count: result.imported }),
      result.duplicates > 0 ? this.i18n.t('accounts.duplicates', { count: result.duplicates }) : '',
      result.uncategorized > 0
        ? this.i18n.t('accounts.uncategorized', { count: result.uncategorized })
        : '',
    ].join('');
  }

  private reload(): void {
    this.accountService.list().subscribe({
      next: (accounts) => this.accounts.set(accounts),
      error: (err: HttpErrorResponse) => this.error.set(this.describe(err)),
    });
  }

  private describe(err: HttpErrorResponse): string {
    if (err.status === 409) {
      return this.i18n.errorMessage(err, 'accounts.alreadyExists');
    }
    if (err.status === 400) {
      return this.i18n.t('accounts.checkInput');
    }
    return this.i18n.t('common.serverUnreachable');
  }
}
