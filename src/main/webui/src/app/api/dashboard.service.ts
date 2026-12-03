import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Dashboard } from './models';

@Injectable({ providedIn: 'root' })
export class DashboardService {
  private readonly http = inject(HttpClient);

  load(from: string, to: string): Observable<Dashboard> {
    return this.http.get<Dashboard>('/api/dashboard', { params: { from, to } });
  }
}
