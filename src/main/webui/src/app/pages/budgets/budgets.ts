import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { BudgetDto, BudgetOverview, CategoryDto } from '../../api/models';
import { BudgetsService, CategoriesService } from '../../api/services';
import { CategoryNamePipe, TranslatePipe } from '../../i18n/translate.pipe';

@Component({
  selector: 'app-budgets',
  imports: [CurrencyPipe, FormsModule, RouterLink, TranslatePipe, CategoryNamePipe],
  templateUrl: './budgets.html',
  styleUrl: './budgets.scss',
})
export class BudgetsPage implements OnInit {
  private readonly budgetService = inject(BudgetsService);
  private readonly categoryService = inject(CategoriesService);

  protected readonly overview = signal<BudgetOverview | null>(null);
  protected readonly categories = signal<CategoryDto[]>([]);
  protected readonly error = signal<string | null>(null);

  protected month = new Date().toISOString().slice(0, 7);
  protected newCategoryId: number | null = null;
  protected newLimit: number | null = null;

  protected readonly availableCategories = computed(() => {
    const used = new Set((this.overview()?.budgets ?? []).map((budget) => budget.categoryId));
    return this.categories().filter((category) => category.kind === 'EXPENSE' && !used.has(category.id));
  });

  ngOnInit(): void {
    this.categoryService.listCategories().subscribe((categories) => this.categories.set(categories));
    this.reload();
  }

  protected reload(): void {
    if (this.month) {
      this.budgetService
        .getBudgetOverview({ month: this.month })
        .subscribe((overview) => this.overview.set(overview));
    }
  }

  protected add(): void {
    if (this.newCategoryId === null || !this.newLimit || this.newLimit <= 0) {
      this.error.set('budgets.missingInput');
      return;
    }
    const request = { categoryId: this.newCategoryId, monthlyLimit: this.newLimit };
    this.budgetService.saveBudget({ body: request }).subscribe(() => {
      this.newCategoryId = null;
      this.newLimit = null;
      this.error.set(null);
      this.reload();
    });
  }

  protected updateLimit(budget: BudgetDto, value: number): void {
    if (value > 0 && value !== budget.monthlyLimit) {
      this.budgetService
        .saveBudget({ body: { categoryId: budget.categoryId, monthlyLimit: value } })
        .subscribe(() => this.reload());
    }
  }

  protected remove(budget: BudgetDto): void {
    this.budgetService.deleteBudget({ id: budget.id }).subscribe(() => this.reload());
  }

  protected monthRange(): { from: string; to: string } {
    const [year, month] = this.month.split('-').map(Number);
    const lastDay = new Date(year, month, 0).getDate();
    return { from: `${this.month}-01`, to: `${this.month}-${String(lastDay).padStart(2, '0')}` };
  }

  protected level(budget: BudgetDto): 'ok' | 'warn' | 'over' {
    if (budget.percent > 100) {
      return 'over';
    }
    return budget.percent >= 80 ? 'warn' : 'ok';
  }
}
