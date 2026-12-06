import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { AppInfo } from './models';

/** Build information of the backend, such as the release version. */
@Injectable({ providedIn: 'root' })
export class AppInfoService {
  private readonly http = inject(HttpClient);

  /** The backend's build information, loaded once at startup by the app shell. */
  readonly info = signal<AppInfo | null>(null);

  load(): Observable<AppInfo> {
    return this.http.get<AppInfo>('/api/info').pipe(tap((info) => this.info.set(info)));
  }
}
