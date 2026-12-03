import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Contract, ContractOverview } from './models';

@Injectable({ providedIn: 'root' })
export class ContractService {
  private readonly http = inject(HttpClient);

  overview(): Observable<ContractOverview> {
    return this.http.get<ContractOverview>('/api/contracts');
  }

  detect(): Observable<ContractOverview> {
    return this.http.post<ContractOverview>('/api/contracts/detect', null);
  }

  update(id: number, changes: { name?: string; ignored?: boolean }): Observable<Contract> {
    return this.http.patch<Contract>(`/api/contracts/${id}`, changes);
  }
}
