import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AccountDto, SaveSavingsGoalRequest, SavingsGoalDto } from '../../api/models';
import { AccountsService, SavingsGoalsService } from '../../api/services';
import { I18n } from '../../i18n/i18n';
import { TranslatePipe } from '../../i18n/translate.pipe';

@Component({
  selector: 'app-savings-goals',
  imports: [CurrencyPipe, DatePipe, ReactiveFormsModule, TranslatePipe],
  templateUrl: './savings-goals.html',
  styleUrl: './savings-goals.scss',
})
export class SavingsGoalsPage implements OnInit {
  private readonly savingsGoalService = inject(SavingsGoalsService);
  private readonly accountService = inject(AccountsService);
  private readonly fb = inject(FormBuilder);
  private readonly i18n = inject(I18n);

  protected readonly goals = signal<SavingsGoalDto[]>([]);
  protected readonly accounts = signal<AccountDto[]>([]);
  protected readonly error = signal<string | null>(null);
  /** Goal being edited in the form, or null when the form creates a new goal. */
  protected readonly editing = signal<SavingsGoalDto | null>(null);

  protected readonly totalTarget = computed(() =>
    this.goals().reduce((sum, goal) => sum + goal.targetAmount, 0),
  );
  protected readonly totalSaved = computed(() =>
    this.goals().reduce(
      (sum, goal) => sum + Math.min(Math.max(goal.currentAmount, 0), goal.targetAmount),
      0,
    ),
  );

  protected readonly form = this.fb.group({
    name: ['', [Validators.required, Validators.maxLength(100)]],
    targetAmount: [null as number | null, [Validators.required, Validators.min(0.01)]],
    targetDate: [null as string | null],
    accountId: [null as number | null],
    savedAmount: [0 as number | null, [Validators.min(0)]],
  });

  ngOnInit(): void {
    this.accountService.listAccounts().subscribe((accounts) => this.accounts.set(accounts));
    this.reload();
  }

  protected submit(): void {
    const value = this.form.getRawValue();
    if (this.form.invalid || !value.name?.trim() || !value.targetAmount) {
      this.form.markAllAsTouched();
      this.error.set(this.i18n.t('savingsGoals.missingInput'));
      return;
    }
    const request: SaveSavingsGoalRequest = {
      name: value.name.trim(),
      targetAmount: value.targetAmount,
      targetDate: value.targetDate || null,
      accountId: value.accountId,
      savedAmount: value.accountId === null ? (value.savedAmount ?? 0) : 0,
    };
    const editing = this.editing();
    const save = editing
      ? this.savingsGoalService.updateSavingsGoal({ id: editing.id, body: request })
      : this.savingsGoalService.createSavingsGoal({ body: request });
    save.subscribe({
      next: () => {
        this.cancel();
        this.reload();
      },
      error: (err: HttpErrorResponse) =>
        this.error.set(this.i18n.errorMessage(err, 'savingsGoals.saveFailed')),
    });
  }

  protected edit(goal: SavingsGoalDto): void {
    this.editing.set(goal);
    this.error.set(null);
    this.form.setValue({
      name: goal.name,
      targetAmount: goal.targetAmount,
      targetDate: goal.targetDate,
      accountId: goal.accountId,
      savedAmount: goal.savedAmount,
    });
  }

  protected cancel(): void {
    this.editing.set(null);
    this.error.set(null);
    this.form.reset({
      name: '',
      targetAmount: null,
      targetDate: null,
      accountId: null,
      savedAmount: 0,
    });
  }

  /** Sets the manually saved amount of a goal without an account. */
  protected updateSaved(goal: SavingsGoalDto, value: number): void {
    if (value >= 0 && value !== goal.savedAmount) {
      this.savingsGoalService
        .updateSavingsGoal({
          id: goal.id,
          body: {
            name: goal.name,
            targetAmount: goal.targetAmount,
            targetDate: goal.targetDate,
            accountId: null,
            savedAmount: value,
          },
        })
        .subscribe(() => this.reload());
    }
  }

  protected remove(goal: SavingsGoalDto): void {
    this.savingsGoalService.deleteSavingsGoal({ id: goal.id }).subscribe(() => {
      if (this.editing()?.id === goal.id) {
        this.cancel();
      }
      this.reload();
    });
  }

  protected level(goal: SavingsGoalDto): 'done' | 'late' | 'ok' {
    if (goal.reached) {
      return 'done';
    }
    return goal.overdue ? 'late' : 'ok';
  }

  private reload(): void {
    this.savingsGoalService.listSavingsGoals().subscribe({
      next: (goals) => this.goals.set(goals),
      error: () => this.error.set(this.i18n.t('common.serverUnreachable')),
    });
  }
}
