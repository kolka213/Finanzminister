import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { SaveSavingsGoalRequest, SavingsGoal } from './models';

@Injectable({ providedIn: 'root' })
export class SavingsGoalService {
  private readonly http = inject(HttpClient);

  list(): Observable<SavingsGoal[]> {
    return this.http.get<SavingsGoal[]>('/api/savings-goals');
  }

  create(request: SaveSavingsGoalRequest): Observable<SavingsGoal> {
    return this.http.post<SavingsGoal>('/api/savings-goals', request);
  }

  update(id: number, request: SaveSavingsGoalRequest): Observable<SavingsGoal> {
    return this.http.put<SavingsGoal>(`/api/savings-goals/${id}`, request);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`/api/savings-goals/${id}`);
  }
}
