import { Injectable, computed, signal } from '@angular/core';
import {
  BudgetResponse,
  CategoryResponse,
  ExpenseResponse,
  IncomeResponse,
  SavingsGoalResponse,
} from '../services/api.service';

@Injectable({
  providedIn: 'root',
})
export class AppStateService {
  authToken = signal<string | null>(null);
  currentUser = signal<{ username: string; email: string } | null>(null);
  expenses = signal<ExpenseResponse[]>([]);
  incomes = signal<IncomeResponse[]>([]);
  budgets = signal<BudgetResponse[]>([]);
  categories = signal<CategoryResponse[]>([]);
  savingsGoals = signal<SavingsGoalResponse[]>([]);
  loading = signal(false);
  error = signal<string | null>(null);

  totalIncome = computed(() => this.incomes().reduce((sum, item) => sum + item.amount, 0));
  totalExpense = computed(() => this.expenses().reduce((sum, item) => sum + item.amount, 0));
  balance = computed(() => this.totalIncome() - this.totalExpense());

  setAuth(token: string | null, user: { username: string; email: string } | null) {
    this.authToken.set(token);
    this.currentUser.set(user);
  }

  clearAuth() {
    this.authToken.set(null);
    this.currentUser.set(null);
  }

  setExpenses(items: ExpenseResponse[]) {
    this.expenses.set(items);
  }

  setIncomes(items: IncomeResponse[]) {
    this.incomes.set(items);
  }

  setBudgets(items: BudgetResponse[]) {
    this.budgets.set(items);
  }

  setCategories(items: CategoryResponse[]) {
    this.categories.set(items);
  }

  setSavingsGoals(items: SavingsGoalResponse[]) {
    this.savingsGoals.set(items);
  }

  setLoading(isLoading: boolean) {
    this.loading.set(isLoading);
  }

  setError(message: string | null) {
    this.error.set(message);
  }
}
