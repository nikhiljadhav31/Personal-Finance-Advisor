import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

const API_BASE = environment.apiBase;
const TOKEN_KEY = 'token';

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

export interface LoginResponse {
  token: string;
  user: UserSummary;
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

@Injectable({ providedIn: 'root' })
export class FinanceService {
  constructor(private http: HttpClient) {}

  getToken(): string | null {
    try {
      return localStorage.getItem(TOKEN_KEY);
    } catch (e) {
      console.warn('Failed to read token from localStorage:', e);
      return null;
    }
  }

  setToken(token: string) {
    try {
      localStorage.setItem(TOKEN_KEY, token);
    } catch (e) {
      console.warn('Failed to save token to localStorage:', e);
    }
  }

  logout() {
    try {
      localStorage.removeItem(TOKEN_KEY);
    } catch (e) {
      console.warn('Failed to remove token from localStorage:', e);
    }
  }

  /** True when a token exists and carries an `exp` claim that is still in the future. */
  hasValidToken(): boolean {
    const token = this.getToken();
    if (!token) {
      return false;
    }
    const expiresAt = this.expiryOf(token);
    return expiresAt !== null && expiresAt > Date.now();
  }

  private expiryOf(token: string): number | null {
    const parts = token.split('.');
    if (parts.length !== 3) {
      return null;
    }
    try {
      const payload = JSON.parse(atob(parts[1].replace(/-/g, '+').replace(/_/g, '/')));
      return typeof payload.exp === 'number' ? payload.exp * 1000 : null;
    } catch {
      return null;
    }
  }

  login(email: string, password: string): Observable<ApiResponse<LoginResponse>> {
    return this.http.post<ApiResponse<LoginResponse>>(`${API_BASE}/auth/login`, { email, password });
  }

  register(name: string, email: string, password: string): Observable<ApiResponse<LoginResponse>> {
    return this.http.post<ApiResponse<LoginResponse>>(`${API_BASE}/auth/register`, { name, email, password });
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
