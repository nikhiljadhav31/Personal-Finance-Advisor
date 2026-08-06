import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable, catchError, map, of, tap } from 'rxjs';
import { environment } from '../../environments/environment';

const API_BASE = environment.apiBase;

export interface ApiResponse<T> {
  success: boolean;
  message?: string;
  data: T;
}

export interface UserSummary {
  id: number;
  name: string;
  email: string;
  role: string;
}

export interface Expense {
  id?: number;
  amount: number;
  description?: string;
  categoryId?: number | null;
  categoryName?: string;
  date: string;
}

export interface Income {
  id?: number;
  amount: number;
  source: string;
  description?: string;
  date: string;
}

export interface Category {
  id: number;
  name: string;
  icon?: string;
  colorCode?: string;
}

/**
 * The access token lives in an httpOnly cookie, so it is never readable here.
 * Session state is the user returned by `/auth/me`, cached after the first check.
 */
@Injectable({ providedIn: 'root' })
export class FinanceService {
  private readonly currentUser$ = new BehaviorSubject<UserSummary | null>(null);

  constructor(private http: HttpClient) {}

  get user(): UserSummary | null {
    return this.currentUser$.value;
  }

  userChanges(): Observable<UserSummary | null> {
    return this.currentUser$.asObservable();
  }

  /** Asks the server whether the cookie still identifies a session. */
  loadSession(): Observable<boolean> {
    return this.http.get<ApiResponse<UserSummary>>(`${API_BASE}/auth/me`).pipe(
      tap(res => this.currentUser$.next(res.data)),
      map(() => true),
      catchError(() => {
        this.currentUser$.next(null);
        return of(false);
      })
    );
  }

  login(email: string, password: string): Observable<ApiResponse<UserSummary>> {
    return this.http.post<ApiResponse<UserSummary>>(`${API_BASE}/auth/login`, { email, password })
      .pipe(tap(res => this.currentUser$.next(res.data)));
  }

  register(name: string, email: string, password: string): Observable<ApiResponse<UserSummary>> {
    return this.http.post<ApiResponse<UserSummary>>(`${API_BASE}/auth/register`, { name, email, password })
      .pipe(tap(res => this.currentUser$.next(res.data)));
  }

  logout(): Observable<unknown> {
    return this.http.post(`${API_BASE}/auth/logout`, {}).pipe(
      catchError(() => of(null)),
      tap(() => this.currentUser$.next(null))
    );
  }

  /** Clears client-side session state without calling the server (used on a 401). */
  clearSession() {
    this.currentUser$.next(null);
  }

  listCategories(): Observable<ApiResponse<Category[]>> {
    return this.http.get<ApiResponse<Category[]>>(`${API_BASE}/categories`);
  }

  createCategory(name: string): Observable<ApiResponse<Category>> {
    return this.http.post<ApiResponse<Category>>(`${API_BASE}/categories`, { name });
  }

  listExpenses(): Observable<ApiResponse<Expense[]>> {
    return this.http.get<ApiResponse<Expense[]>>(`${API_BASE}/expenses`);
  }

  createExpense(expense: Expense): Observable<ApiResponse<Expense>> {
    return this.http.post<ApiResponse<Expense>>(`${API_BASE}/expenses`, expense);
  }

  deleteExpense(id: number): Observable<ApiResponse<void>> {
    return this.http.delete<ApiResponse<void>>(`${API_BASE}/expenses/${id}`);
  }

  listIncomes(): Observable<ApiResponse<Income[]>> {
    return this.http.get<ApiResponse<Income[]>>(`${API_BASE}/incomes`);
  }

  createIncome(income: Income): Observable<ApiResponse<Income>> {
    return this.http.post<ApiResponse<Income>>(`${API_BASE}/incomes`, income);
  }

  deleteIncome(id: number): Observable<ApiResponse<void>> {
    return this.http.delete<ApiResponse<void>>(`${API_BASE}/incomes/${id}`);
  }
}
