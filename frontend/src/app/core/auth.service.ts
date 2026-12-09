import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { API_URL } from './api';
import { User } from './models';

const STORAGE_KEY = 'fullsquad-auth';

/**
 * HTTP Basic login. The backend has no login endpoint: we call GET /api/auth/me with the
 * credentials, and if it answers 200 they are correct. The credentials are kept in
 * sessionStorage and the authInterceptor adds them to every request.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);

  readonly user = signal<User | null>(null);
  readonly isLoggedIn = computed(() => this.user() !== null);
  readonly isAdmin = computed(() => this.user()?.role === 'ADMIN');

  private token: string | null = null;

  constructor() {
    const saved = sessionStorage.getItem(STORAGE_KEY);
    if (saved) {
      const { token, user } = JSON.parse(saved);
      this.token = token;
      this.user.set(user);
    }
  }

  /** Value of the Authorization header, e.g. "Basic YWxwQGZ1bGxzcXVhZC5odTpwYXNzd29yZA==". */
  get authHeader(): string | null {
    return this.token ? `Basic ${this.token}` : null;
  }

  login(email: string, password: string): Observable<User> {
    const token = btoa(`${email.trim().toLowerCase()}:${password}`);
    const headers = new HttpHeaders({ Authorization: `Basic ${token}` });
    return this.http.get<User>(`${API_URL}/auth/me`, { headers }).pipe(
      tap((user) => {
        this.token = token;
        this.user.set(user);
        sessionStorage.setItem(STORAGE_KEY, JSON.stringify({ token, user }));
      }),
    );
  }

  register(fullName: string, email: string, password: string): Observable<User> {
    return this.http.post<User>(`${API_URL}/auth/register`, { fullName, email, password });
  }

  logout(): void {
    this.token = null;
    this.user.set(null);
    sessionStorage.removeItem(STORAGE_KEY);
  }
}
