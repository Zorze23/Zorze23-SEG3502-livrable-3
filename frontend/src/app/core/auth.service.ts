import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, catchError, map, of, tap } from 'rxjs';
import { CurrentUser } from './models';

const ANONYMOUS: CurrentUser = { authenticated: false, roles: [], organizer: false };

/** Cas Se connecter / Se déconnecter. La session est un témoin HttpOnly géré par le backend. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly state = signal<CurrentUser>(ANONYMOUS);
  private loaded = false;

  readonly user = this.state.asReadonly();
  readonly isLoggedIn = computed(() => this.state().authenticated);
  readonly isHiker = computed(() => this.state().roles.includes('HIKER'));
  readonly isAdmin = computed(() => this.state().roles.includes('ADMINISTRATOR'));
  readonly isOrganizer = computed(() => this.state().organizer);

  /** Charge l'utilisateur de la session (une seule fois, sauf si force). */
  refresh(force = false): Observable<CurrentUser> {
    if (this.loaded && !force) return of(this.state());
    return this.http.get<CurrentUser>('/api/auth/me').pipe(
      catchError(() => of(ANONYMOUS)),
      tap((user) => {
        this.loaded = true;
        this.state.set(user);
      }),
    );
  }

  login(email: string, password: string): Observable<CurrentUser> {
    return this.http.post<CurrentUser>('/api/auth/login', { email, password }).pipe(
      tap((user) => {
        this.loaded = true;
        this.state.set(user);
      }),
    );
  }

  logout(): Observable<void> {
    return this.http.post('/api/auth/logout', {}, { responseType: 'text' }).pipe(
      catchError(() => of('')),
      map(() => undefined),
      tap(() => this.state.set(ANONYMOUS)),
    );
  }
}
