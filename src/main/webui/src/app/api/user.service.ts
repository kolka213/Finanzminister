import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { CreateUserRequest, User } from './models';

/** The logged-in user and, for admins, the user management. */
@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly http = inject(HttpClient);

  /** The logged-in user, loaded once at startup by the app shell. */
  readonly me = signal<User | null>(null);

  loadMe(): Observable<User> {
    return this.http.get<User>('/api/me').pipe(tap((user) => this.me.set(user)));
  }

  changeOwnPassword(currentPassword: string, newPassword: string): Observable<void> {
    return this.http.put<void>('/api/me/password', { currentPassword, newPassword });
  }

  list(): Observable<User[]> {
    return this.http.get<User[]>('/api/users');
  }

  create(request: CreateUserRequest): Observable<User> {
    return this.http.post<User>('/api/users', request);
  }

  setPassword(id: number, password: string): Observable<void> {
    return this.http.put<void>(`/api/users/${id}/password`, { password });
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`/api/users/${id}`);
  }
}
