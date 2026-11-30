import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AccountService } from '../../api/account.service';
import { Account, BANK_FORMAT_LABELS, BankFormat } from '../../api/models';

@Component({
  selector: 'app-accounts',
  imports: [ReactiveFormsModule],
  templateUrl: './accounts.html',
  styleUrl: './accounts.scss',
})
export class AccountsPage implements OnInit {
  private readonly accountService = inject(AccountService);
  private readonly fb = inject(FormBuilder);

  protected readonly accounts = signal<Account[]>([]);
  protected readonly error = signal<string | null>(null);
  protected readonly formatLabels = BANK_FORMAT_LABELS;
  protected readonly formats = Object.keys(BANK_FORMAT_LABELS) as BankFormat[];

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

  protected remove(account: Account): void {
    this.accountService.delete(account.id).subscribe(() => this.reload());
  }

  private reload(): void {
    this.accountService.list().subscribe({
      next: (accounts) => this.accounts.set(accounts),
      error: (err: HttpErrorResponse) => this.error.set(this.describe(err)),
    });
  }

  private describe(err: HttpErrorResponse): string {
    if (err.status === 409) {
      return err.error?.message ?? 'Konto existiert bereits';
    }
    if (err.status === 400) {
      return 'Bitte Eingaben prüfen (Name und gültige IBAN).';
    }
    return 'Server nicht erreichbar.';
  }
}
