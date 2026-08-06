import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiResponse } from '../core/api.config';
import { AuthTokenService } from '../core/auth-token.service';
import { CrudResource } from '../core/crud-resource';
import { HttpApiClient } from '../core/http-api.client';

export { ApiResponse };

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
  private readonly expenses: CrudResource<Expense, Expense>;
  private readonly incomes: CrudResource<Income, Income>;
  private readonly categories: CrudResource<Category, Category>;

  constructor(private api: HttpApiClient, private authToken: AuthTokenService) {
    this.expenses = new CrudResource(api, '/expenses');
    this.incomes = new CrudResource(api, '/incomes');
    this.categories = new CrudResource(api, '/categories');
  }

  getToken(): string | null {
    return this.authToken.getToken();
  }

  setToken(token: string) {
    this.authToken.setToken(token);
  }

  logout() {
    this.authToken.clear();
  }

  login(email: string, password: string): Observable<ApiResponse<any>> {
    return this.api.post<any>('/auth/login', { email, password });
  }

  register(name: string, email: string, password: string): Observable<ApiResponse<any>> {
    return this.api.post<any>('/auth/register', { name, email, password });
  }

  listCategories() {
    return this.categories.list();
  }

  listExpenses() {
    return this.expenses.list();
  }

  createExpense(expense: Expense) {
    return this.expenses.create(expense);
  }

  deleteExpense(id: number) {
    return this.expenses.remove(id);
  }

  listIncomes() {
    return this.incomes.list();
  }

  createIncome(income: Income) {
    return this.incomes.create(income);
  }

  deleteIncome(id: number) {
    return this.incomes.remove(id);
  }
}
