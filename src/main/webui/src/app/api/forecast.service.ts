import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Forecast } from './models';

@Injectable({ providedIn: 'root' })
export class ForecastService {
  private readonly http = inject(HttpClient);

  /** Forecast for the given number of month ends, starting with the current month. */
  load(months: number): Observable<Forecast> {
    return this.http.get<Forecast>('/api/forecast', { params: { months } });
  }
}
