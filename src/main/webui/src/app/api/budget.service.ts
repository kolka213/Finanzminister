import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { BudgetOverview } from './models';

@Injectable({ providedIn: 'root' })
export class BudgetService {
  private readonly http = inject(HttpClient);

  overview(month: string): Observable<BudgetOverview> {
    return this.http.get<BudgetOverview>('/api/budgets', { params: { month } });
  }

  save(categoryId: number, monthlyLimit: number): Observable<{ id: number }> {
    return this.http.post<{ id: number }>('/api/budgets', { categoryId, monthlyLimit });
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`/api/budgets/${id}`);
  }
}
