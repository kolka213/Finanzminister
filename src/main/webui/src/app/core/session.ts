import { Injectable, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { AppInfo, UserDto } from '../api/models';
import { AppInfoService, MeService } from '../api/services';

/** State shared by the whole app: the logged-in user and the backend's build information. */
@Injectable({ providedIn: 'root' })
export class Session {
  private readonly meService = inject(MeService);
  private readonly appInfoService = inject(AppInfoService);

  /** The logged-in user, loaded once at startup by the app shell. */
  readonly user = signal<UserDto | null>(null);
  /** The backend's build information, such as the release version, loaded once at startup. */
  readonly appInfo = signal<AppInfo | null>(null);

  loadUser(): Observable<UserDto> {
    return this.meService.getMe().pipe(tap((user) => this.user.set(user)));
  }

  loadAppInfo(): Observable<AppInfo> {
    return this.appInfoService.getAppInfo().pipe(tap((info) => this.appInfo.set(info)));
  }
}
