import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';

const API_BASE = 'http://localhost:8080/api';

export interface ApiResponse<T> {
  success: boolean;
  message?: string;
  data: T;
}

export interface Expense {
  id?: number;
  amount: number;
  description: string;
  categoryId?: number;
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
}

@Injectable({ providedIn: 'root' })
export class FinanceService {
  private token: string | null = null;
  private tokenLoaded = false;

  constructor(private http: HttpClient) {
    this.loadToken();
  }

  private loadToken() {
    if (!this.tokenLoaded) {
      try {
        this.token = localStorage.getItem('token');
      } catch (e) {
        console.warn('Failed to load token from localStorage:', e);
        this.token = null;
      }
      this.tokenLoaded = true;
    }
  }

  getToken(): string | null {
    this.loadToken();
    return this.token;
  }

  setToken(token: string) {
    this.token = token;
    try {
      localStorage.setItem('token', token);
    } catch (e) {
      console.warn('Failed to save token to localStorage:', e);
    }
  }

  logout() {
    this.token = null;
    try {
      localStorage.removeItem('token');
    } catch (e) {
      console.warn('Failed to remove token from localStorage:', e);
    }
  }

  private authHeaders() {
    let headers = new HttpHeaders({ 'Content-Type': 'application/json' });
    if (this.token) {
      headers = headers.set('Authorization', `Bearer ${this.token}`);
    }
    return { headers };
  }

  login(email: string, password: string): Observable<ApiResponse<any>> {
    return this.http.post<ApiResponse<any>>(`${API_BASE}/auth/login`, { email, password });
  }

  register(name: string, email: string, password: string): Observable<ApiResponse<any>> {
    return this.http.post<ApiResponse<any>>(`${API_BASE}/auth/register`, { name, email, password });
  }

  listCategories(): Observable<ApiResponse<Category[]>> {
    return this.http.get<ApiResponse<Category[]>>(`${API_BASE}/categories`, this.authHeaders());
  }

  listExpenses(): Observable<ApiResponse<Expense[]>> {
    return this.http.get<ApiResponse<Expense[]>>(`${API_BASE}/expenses`, this.authHeaders());
  }

  createExpense(expense: Expense): Observable<ApiResponse<Expense>> {
    return this.http.post<ApiResponse<Expense>>(`${API_BASE}/expenses`, expense, this.authHeaders());
  }

  deleteExpense(id: number): Observable<ApiResponse<void>> {
    return this.http.delete<ApiResponse<void>>(`${API_BASE}/expenses/${id}`, this.authHeaders());
  }

  listIncomes(): Observable<ApiResponse<Income[]>> {
    return this.http.get<ApiResponse<Income[]>>(`${API_BASE}/incomes`, this.authHeaders());
  }

  createIncome(income: Income): Observable<ApiResponse<Income>> {
    return this.http.post<ApiResponse<Income>>(`${API_BASE}/incomes`, income, this.authHeaders());
  }

  deleteIncome(id: number): Observable<ApiResponse<void>> {
    return this.http.delete<ApiResponse<void>>(`${API_BASE}/incomes/${id}`, this.authHeaders());
  }
}
