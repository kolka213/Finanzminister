import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { NetWorthPoint, Portfolio } from './models';

@Injectable({ providedIn: 'root' })
export class PortfolioService {
  private readonly http = inject(HttpClient);

  portfolio(): Observable<Portfolio> {
    return this.http.get<Portfolio>('/api/portfolio');
  }

  netWorth(from: string, to: string): Observable<NetWorthPoint[]> {
    return this.http.get<NetWorthPoint[]>('/api/portfolio/net-worth', { params: { from, to } });
  }

  savePrice(isin: string, price: number, date: string): Observable<void> {
    return this.http.put<void>(`/api/portfolio/prices/${isin}`, { price, date });
  }
}
