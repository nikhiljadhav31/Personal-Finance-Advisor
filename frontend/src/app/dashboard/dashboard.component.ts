import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { forkJoin, finalize } from 'rxjs';
import { Category, Expense, FinanceService, Income } from '../services/finance.service';
import { extractErrorMessage } from '../services/http-error';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page-shell">
      <header class="page-header">
        <h1>Personal Finance Dashboard</h1>
      </header>

      <section class="summary-row">
        <article class="summary-card">
          <div class="summary-label">Total Income</div>
          <div class="summary-value income">{{ totalIncome() | number:'1.2-2' }}</div>
        </article>
        <article class="summary-card">
          <div class="summary-label">Total Expense</div>
          <div class="summary-value expense">{{ totalExpense() | number:'1.2-2' }}</div>
        </article>
        <article class="summary-card">
          <div class="summary-label">Balance</div>
          <div class="summary-value">{{ balance() | number:'1.2-2' }}</div>
        </article>
      </section>

      <section class="section-card">
        <h2>Add Transaction</h2>
        <form (ngSubmit)="submitTransaction()">
          <div class="form-row">
            <select name="type" [(ngModel)]="transaction.type" required>
              <option value="expense">Expense</option>
              <option value="income">Income</option>
            </select>
            <input type="number" name="amount" step="0.01" placeholder="Amount" [(ngModel)]="transaction.amount" required />
            <input type="date" name="date" [(ngModel)]="transaction.date" required />
          </div>
          <div class="form-row">
            <input type="text" name="description" placeholder="Description / Source" [(ngModel)]="transaction.description" />
            <select *ngIf="transaction.type === 'expense'" name="categoryId" [(ngModel)]="transaction.categoryId">
              <option [ngValue]="null">Select category</option>
              <option *ngFor="let category of categories" [ngValue]="category.id">{{ category.name }}</option>
            </select>
          </div>
          <div class="form-actions">
            <button type="submit">Add Transaction</button>
            <span class="status-text" *ngIf="loading">Saving...</span>
          </div>
          <div class="error-text" *ngIf="error">{{ error }}</div>
        </form>
      </section>

      <section class="section-card">
        <h2>Transaction History</h2>
        <table class="history-table">
          <thead>
            <tr>
              <th>Date</th>
              <th>Type</th>
              <th>Category / Source</th>
              <th>Description</th>
              <th class="amount-col">Amount</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            <tr *ngFor="let item of transactions">
              <td>{{ item.date | date:'mediumDate' }}</td>
              <td>{{ item.type }}</td>
              <td>{{ item.category || item.source || '-' }}</td>
              <td>{{ item.description || '-' }}</td>
              <td [class.expense-value]="item.type === 'expense'" [class.income-value]="item.type === 'income'">
                {{ item.amount | number:'1.2-2' }}
              </td>
              <td><button (click)="deleteTransaction(item)">Delete</button></td>
            </tr>
          </tbody>
        </table>
      </section>
    </div>
  `,
  styles: [
    `
    :host { display: block; min-height: 100vh; background: #f3f4f6; color: #1f2937; font-family: Arial, sans-serif; }
    .page-shell { max-width: 980px; margin: 0 auto; padding: 24px; }
    .page-header h1 { margin: 0 0 20px; font-size: 32px; }
    .summary-row { display: flex; gap: 16px; flex-wrap: wrap; margin-bottom: 24px; }
    .summary-card { flex: 1 1 220px; background: #fff; border-radius: 14px; box-shadow: 0 8px 30px rgba(15, 23, 42, 0.08); padding: 22px; }
    .summary-label { color: #6b7280; font-size: 14px; margin-bottom: 8px; }
    .summary-value { font-size: 26px; font-weight: 700; }
    .income { color: #047857; }
    .expense { color: #b91c1c; }
    .section-card { background: #fff; border-radius: 14px; box-shadow: 0 8px 30px rgba(15, 23, 42, 0.08); padding: 22px; margin-bottom: 20px; }
    .section-card h2 { margin-top: 0; font-size: 20px; }
    .form-row { display: flex; gap: 12px; flex-wrap: wrap; margin-bottom: 14px; }
    input, select { flex: 1 1 180px; min-width: 150px; padding: 10px 14px; border: 1px solid #d1d5db; border-radius: 10px; font-size: 14px; }
    .form-actions { display: flex; align-items: center; gap: 12px; }
    button { background: #2563eb; color: #fff; border: none; border-radius: 10px; padding: 10px 18px; cursor: pointer; }
    button:hover { background: #1d4ed8; }
    .status-text { color: #6b7280; font-size: 13px; }
    .error-text { color: #b91c1c; margin-top: 10px; font-size: 13px; }
    .history-table { width: 100%; border-collapse: collapse; margin-top: 14px; }
    .history-table th, .history-table td { padding: 12px 10px; border-bottom: 1px solid #e5e7eb; text-align: left; }
    .history-table th { color: #374151; font-weight: 600; }
    .amount-col { text-align: right; }
    .expense-value { color: #b91c1c; font-weight: 600; }
    .income-value { color: #047857; font-weight: 600; }
    @media (max-width: 760px) {
      .form-row { flex-direction: column; }
      .summary-row { flex-direction: column; }
    }
  `]
})
export class DashboardComponent implements OnInit {
  categories: Category[] = [];
  expenses: Expense[] = [];
  incomes: Income[] = [];
  transaction: {
    type: 'expense' | 'income';
    amount: number | null;
    description: string;
    categoryId: number | null;
    date: string;
  } = {
    type: 'expense',
    amount: null,
    description: '',
    categoryId: null,
    date: new Date().toISOString().slice(0, 10),
  };
  loading = false;
  error: string | null = null;

  constructor(private finance: FinanceService) {}

  ngOnInit(): void {
    this.loadData();
  }

  loadData() {
    this.loading = true;
    this.error = null;

    forkJoin({
      categories: this.finance.listCategories(),
      expenses: this.finance.listExpenses(),
      incomes: this.finance.listIncomes(),
    })
      .pipe(finalize(() => (this.loading = false)))
      .subscribe({
        next: result => {
          this.categories = result.categories.data || [];
          this.expenses = result.expenses.data || [];
          this.incomes = result.incomes.data || [];
        },
        error: () => (this.error = 'Unable to load your finance data'),
      });
  }

  get transactions() {
    const expenseRows = this.expenses.map(expense => ({
      id: expense.id,
      type: 'expense',
      amount: expense.amount,
      category: expense.categoryName || this.findCategoryName(expense.categoryId),
      source: undefined as string | undefined,
      description: expense.description,
      date: new Date(expense.date),
    }));

    const incomeRows = this.incomes.map(income => ({
      id: income.id,
      type: 'income',
      amount: income.amount,
      source: income.source,
      description: income.description,
      date: new Date(income.date),
    }));

    return [...expenseRows, ...incomeRows].sort((a, b) => +b.date - +a.date);
  }

  findCategoryName(id: number | null | undefined) {
    const category = this.categories.find(c => c.id === id);
    return category ? category.name : '';
  }

  totalIncome() {
    return this.incomes.reduce((sum, income) => sum + (income.amount || 0), 0);
  }

  totalExpense() {
    return this.expenses.reduce((sum, expense) => sum + (expense.amount || 0), 0);
  }

  balance() {
    return this.totalIncome() - this.totalExpense();
  }

  submitTransaction() {
    this.error = null;
    const t = this.transaction;
    if (!t.amount || t.amount <= 0 || !t.date) {
      this.error = 'A positive amount and a date are required';
      return;
    }
    if (t.type === 'expense' && !t.categoryId) {
      this.error = 'Please select a category for the expense';
      return;
    }

    this.loading = true;
    if (t.type === 'expense') {
      this.finance.createExpense({
        amount: +t.amount,
        description: t.description,
        categoryId: t.categoryId,
        date: t.date,
      })
        .pipe(finalize(() => (this.loading = false)))
        .subscribe({
          next: res => {
            this.expenses.unshift(res.data);
            this.resetForm();
          },
          error: err => (this.error = extractErrorMessage(err, 'Unable to save expense')),
        });
    } else {
      this.finance.createIncome({
        amount: +t.amount,
        source: t.description || 'Income',
        description: t.description,
        date: t.date,
      })
        .pipe(finalize(() => (this.loading = false)))
        .subscribe({
          next: res => {
            this.incomes.unshift(res.data);
            this.resetForm();
          },
          error: err => (this.error = extractErrorMessage(err, 'Unable to save income')),
        });
    }
  }

  deleteTransaction(item: { id?: number; type: string }) {
    if (!item.id || !confirm('Delete this item?')) {
      return;
    }
    const id = item.id;
    this.loading = true;

    if (item.type === 'expense') {
      this.finance.deleteExpense(id)
        .pipe(finalize(() => (this.loading = false)))
        .subscribe({
          next: () => (this.expenses = this.expenses.filter(e => e.id !== id)),
          error: () => (this.error = 'Unable to delete expense'),
        });
    } else {
      this.finance.deleteIncome(id)
        .pipe(finalize(() => (this.loading = false)))
        .subscribe({
          next: () => (this.incomes = this.incomes.filter(i => i.id !== id)),
          error: () => (this.error = 'Unable to delete income'),
        });
    }
  }

  resetForm() {
    this.transaction = { type: 'expense', amount: null, description: '', categoryId: null, date: new Date().toISOString().slice(0, 10) };
  }
}
