import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, signal } from '@angular/core';
import { Observable } from 'rxjs';

const API_BASE = 'http://localhost:8080/api';

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
}

export interface LoginRequest {
  username: string;
  password: string;
}

export interface RegisterRequest {
  username: string;
  email: string;
  password: string;
}

export interface LoginResponse {
  token: string;
  username: string;
  email: string;
}

export interface ExpenseRequest {
  amount: number;
  description: string;
  categoryId: number;
  date: string;
}

export interface ExpenseResponse {
  id: number;
  amount: number;
  description: string;
  category: string;
  date: string;
}

export interface IncomeRequest {
  amount: number;
  source: string;
  date: string;
  description?: string;
}

export interface IncomeResponse {
  id: number;
  amount: number;
  source: string;
  date: string;
  description?: string;
}

export interface BudgetRequest {
  name: string;
  limit: number;
  categoryId?: number;
}

export interface BudgetResponse {
  id: number;
  name: string;
  limit: number;
  spent: number;
}

export interface CategoryRequest {
  name: string;
}

export interface CategoryResponse {
  id: number;
  name: string;
}

export interface SavingsGoalRequest {
  name: string;
  targetAmount: number;
  currentAmount?: number;
}

export interface SavingsGoalResponse {
  id: number;
  name: string;
  targetAmount: number;
  currentAmount: number;
}

export interface AddAmountRequest {
  amount: number;
}

@Injectable({
  providedIn: 'root',
})
export class ApiService {
  private token = signal<string | null>(null);

  constructor(private http: HttpClient) {}

  setAuthToken(token: string | null) {
    this.token.set(token);
  }

  private get authHeaders() {
    const headers = new HttpHeaders({ 'Content-Type': 'application/json' });
    return this.token() ? headers.set('Authorization', `Bearer ${this.token()}`) : headers;
  }

  login(request: LoginRequest): Observable<ApiResponse<LoginResponse>> {
    return this.http.post<ApiResponse<LoginResponse>>(`${API_BASE}/auth/login`, request, {
      headers: this.authHeaders,
    });
  }

  register(request: RegisterRequest): Observable<ApiResponse<LoginResponse>> {
    return this.http.post<ApiResponse<LoginResponse>>(`${API_BASE}/auth/register`, request, {
      headers: this.authHeaders,
    });
  }

  listExpenses(): Observable<ApiResponse<ExpenseResponse[]>> {
    return this.http.get<ApiResponse<ExpenseResponse[]>>(`${API_BASE}/expenses`, {
      headers: this.authHeaders,
    });
  }

  createExpense(request: ExpenseRequest): Observable<ApiResponse<ExpenseResponse>> {
    return this.http.post<ApiResponse<ExpenseResponse>>(`${API_BASE}/expenses`, request, {
      headers: this.authHeaders,
    });
  }

  updateExpense(id: number, request: ExpenseRequest): Observable<ApiResponse<ExpenseResponse>> {
    return this.http.put<ApiResponse<ExpenseResponse>>(`${API_BASE}/expenses/${id}`, request, {
      headers: this.authHeaders,
    });
  }

  deleteExpense(id: number): Observable<ApiResponse<void>> {
    return this.http.delete<ApiResponse<void>>(`${API_BASE}/expenses/${id}`, {
      headers: this.authHeaders,
    });
  }

  listIncomes(): Observable<ApiResponse<IncomeResponse[]>> {
    return this.http.get<ApiResponse<IncomeResponse[]>>(`${API_BASE}/incomes`, {
      headers: this.authHeaders,
    });
  }

  createIncome(request: IncomeRequest): Observable<ApiResponse<IncomeResponse>> {
    return this.http.post<ApiResponse<IncomeResponse>>(`${API_BASE}/incomes`, request, {
      headers: this.authHeaders,
    });
  }

  updateIncome(id: number, request: IncomeRequest): Observable<ApiResponse<IncomeResponse>> {
    return this.http.put<ApiResponse<IncomeResponse>>(`${API_BASE}/incomes/${id}`, request, {
      headers: this.authHeaders,
    });
  }

  deleteIncome(id: number): Observable<ApiResponse<void>> {
    return this.http.delete<ApiResponse<void>>(`${API_BASE}/incomes/${id}`, {
      headers: this.authHeaders,
    });
  }

  listBudgets(): Observable<ApiResponse<BudgetResponse[]>> {
    return this.http.get<ApiResponse<BudgetResponse[]>>(`${API_BASE}/budgets`, {
      headers: this.authHeaders,
    });
  }

  createBudget(request: BudgetRequest): Observable<ApiResponse<BudgetResponse>> {
    return this.http.post<ApiResponse<BudgetResponse>>(`${API_BASE}/budgets`, request, {
      headers: this.authHeaders,
    });
  }

  updateBudget(id: number, request: BudgetRequest): Observable<ApiResponse<BudgetResponse>> {
    return this.http.put<ApiResponse<BudgetResponse>>(`${API_BASE}/budgets/${id}`, request, {
      headers: this.authHeaders,
    });
  }

  deleteBudget(id: number): Observable<ApiResponse<void>> {
    return this.http.delete<ApiResponse<void>>(`${API_BASE}/budgets/${id}`, {
      headers: this.authHeaders,
    });
  }

  listCategories(): Observable<ApiResponse<CategoryResponse[]>> {
    return this.http.get<ApiResponse<CategoryResponse[]>>(`${API_BASE}/categories`, {
      headers: this.authHeaders,
    });
  }

  createCategory(request: CategoryRequest): Observable<ApiResponse<CategoryResponse>> {
    return this.http.post<ApiResponse<CategoryResponse>>(`${API_BASE}/categories`, request, {
      headers: this.authHeaders,
    });
  }

  updateCategory(id: number, request: CategoryRequest): Observable<ApiResponse<CategoryResponse>> {
    return this.http.put<ApiResponse<CategoryResponse>>(`${API_BASE}/categories/${id}`, request, {
      headers: this.authHeaders,
    });
  }

  deleteCategory(id: number): Observable<ApiResponse<void>> {
    return this.http.delete<ApiResponse<void>>(`${API_BASE}/categories/${id}`, {
      headers: this.authHeaders,
    });
  }

  listSavingsGoals(): Observable<ApiResponse<SavingsGoalResponse[]>> {
    return this.http.get<ApiResponse<SavingsGoalResponse[]>>(`${API_BASE}/savings-goals`, {
      headers: this.authHeaders,
    });
  }

  createSavingsGoal(request: SavingsGoalRequest): Observable<ApiResponse<SavingsGoalResponse>> {
    return this.http.post<ApiResponse<SavingsGoalResponse>>(`${API_BASE}/savings-goals`, request, {
      headers: this.authHeaders,
    });
  }

  updateSavingsGoal(id: number, request: SavingsGoalRequest): Observable<ApiResponse<SavingsGoalResponse>> {
    return this.http.put<ApiResponse<SavingsGoalResponse>>(`${API_BASE}/savings-goals/${id}`, request, {
      headers: this.authHeaders,
    });
  }

  addAmountToSavingsGoal(id: number, request: AddAmountRequest): Observable<ApiResponse<SavingsGoalResponse>> {
    return this.http.post<ApiResponse<SavingsGoalResponse>>(`${API_BASE}/savings-goals/${id}/add`, request, {
      headers: this.authHeaders,
    });
  }

  deleteSavingsGoal(id: number): Observable<ApiResponse<void>> {
    return this.http.delete<ApiResponse<void>>(`${API_BASE}/savings-goals/${id}`, {
      headers: this.authHeaders,
    });
  }
}
