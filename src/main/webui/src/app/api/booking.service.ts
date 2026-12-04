import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AssignCategoryResult, BookingPage, BookingQuery } from './models';

@Injectable({ providedIn: 'root' })
export class BookingService {
  private readonly http = inject(HttpClient);

  search(query: BookingQuery): Observable<BookingPage> {
    let params = new HttpParams();
    for (const [key, value] of Object.entries(query)) {
      if (value !== null && value !== undefined && value !== '' && value !== false) {
        params = params.set(key, String(value));
      }
    }
    return this.http.get<BookingPage>('/api/bookings', { params });
  }

  assignCategory(
    id: number,
    categoryId: number | null,
    createRule: boolean,
  ): Observable<AssignCategoryResult> {
    return this.http.put<AssignCategoryResult>(`/api/bookings/${id}/category`, {
      categoryId,
      createRule,
    });
  }
}
