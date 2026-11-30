import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, shareReplay } from 'rxjs';
import { Category } from './models';

@Injectable({ providedIn: 'root' })
export class CategoryService {
  private readonly http = inject(HttpClient);
  private readonly categories$ = this.http.get<Category[]>('/api/categories').pipe(shareReplay(1));

  list(): Observable<Category[]> {
    return this.categories$;
  }
}
