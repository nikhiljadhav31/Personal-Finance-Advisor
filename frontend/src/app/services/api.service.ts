import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiResponse } from '../core/api.config';
import { AuthTokenService } from '../core/auth-token.service';
import { CrudResource } from '../core/crud-resource';
import { HttpApiClient } from '../core/http-api.client';

export { ApiResponse };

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
  private readonly expenses: CrudResource<ExpenseRequest, ExpenseResponse>;
  private readonly incomes: CrudResource<IncomeRequest, IncomeResponse>;
  private readonly budgets: CrudResource<BudgetRequest, BudgetResponse>;
  private readonly categories: CrudResource<CategoryRequest, CategoryResponse>;
  private readonly savingsGoals: CrudResource<SavingsGoalRequest, SavingsGoalResponse>;

  constructor(private api: HttpApiClient, private authToken: AuthTokenService) {
    this.expenses = new CrudResource(api, '/expenses');
    this.incomes = new CrudResource(api, '/incomes');
    this.budgets = new CrudResource(api, '/budgets');
    this.categories = new CrudResource(api, '/categories');
    this.savingsGoals = new CrudResource(api, '/savings-goals');
  }

  setAuthToken(token: string | null) {
    this.authToken.setToken(token);
  }

  login(request: LoginRequest): Observable<ApiResponse<LoginResponse>> {
    return this.api.post<LoginResponse>('/auth/login', request);
  }

  register(request: RegisterRequest): Observable<ApiResponse<LoginResponse>> {
    return this.api.post<LoginResponse>('/auth/register', request);
  }

  listExpenses() {
    return this.expenses.list();
  }

  createExpense(request: ExpenseRequest) {
    return this.expenses.create(request);
  }

  updateExpense(id: number, request: ExpenseRequest) {
    return this.expenses.update(id, request);
  }

  deleteExpense(id: number) {
    return this.expenses.remove(id);
  }

  listIncomes() {
    return this.incomes.list();
  }

  createIncome(request: IncomeRequest) {
    return this.incomes.create(request);
  }

  updateIncome(id: number, request: IncomeRequest) {
    return this.incomes.update(id, request);
  }

  deleteIncome(id: number) {
    return this.incomes.remove(id);
  }

  listBudgets() {
    return this.budgets.list();
  }

  createBudget(request: BudgetRequest) {
    return this.budgets.create(request);
  }

  updateBudget(id: number, request: BudgetRequest) {
    return this.budgets.update(id, request);
  }

  deleteBudget(id: number) {
    return this.budgets.remove(id);
  }

  listCategories() {
    return this.categories.list();
  }

  createCategory(request: CategoryRequest) {
    return this.categories.create(request);
  }

  updateCategory(id: number, request: CategoryRequest) {
    return this.categories.update(id, request);
  }

  deleteCategory(id: number) {
    return this.categories.remove(id);
  }

  listSavingsGoals() {
    return this.savingsGoals.list();
  }

  createSavingsGoal(request: SavingsGoalRequest) {
    return this.savingsGoals.create(request);
  }

  updateSavingsGoal(id: number, request: SavingsGoalRequest) {
    return this.savingsGoals.update(id, request);
  }

  addAmountToSavingsGoal(id: number, request: AddAmountRequest): Observable<ApiResponse<SavingsGoalResponse>> {
    return this.api.post<SavingsGoalResponse>(`/savings-goals/${id}/add`, request);
  }

  deleteSavingsGoal(id: number) {
    return this.savingsGoals.remove(id);
  }
}
