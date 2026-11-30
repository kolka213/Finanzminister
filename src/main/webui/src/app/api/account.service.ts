import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Account, CreateAccountRequest } from './models';

@Injectable({ providedIn: 'root' })
export class AccountService {
  private readonly http = inject(HttpClient);

  list(): Observable<Account[]> {
    return this.http.get<Account[]>('/api/accounts');
  }

  create(request: CreateAccountRequest): Observable<Account> {
    return this.http.post<Account>('/api/accounts', request);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`/api/accounts/${id}`);
  }
}
