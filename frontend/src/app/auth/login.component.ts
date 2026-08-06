import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { FinanceService } from '../services/finance.service';
import { extractErrorMessage } from '../services/http-error';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
  <div class="p-6 max-w-md mx-auto">
    <h2 class="text-xl font-semibold mb-4">Login</h2>
    <form (ngSubmit)="submit()" #f="ngForm">
      <div class="mb-3">
        <input name="email" [(ngModel)]="model.email" required placeholder="Email"
               class="w-full px-3 py-2 border rounded" />
      </div>
      <div class="mb-3">
        <input name="password" [(ngModel)]="model.password" type="password" required placeholder="Password"
               class="w-full px-3 py-2 border rounded" />
      </div>
      <div class="flex items-center gap-3">
        <button class="px-4 py-2 bg-blue-600 text-white rounded" type="submit">Login</button>
        <div *ngIf="loading" class="text-sm text-gray-500">Logging in...</div>
      </div>
      <div *ngIf="error" class="text-sm text-red-600 mt-2">{{ error }}</div>
    </form>
    <p class="mt-4 text-sm">Don't have an account? <a routerLink="/signup" class="text-blue-600">Sign up</a></p>
  </div>
  `,
  styles: [``]
})
export class LoginComponent {
  model = { email: '', password: '' };
  loading = false;
  error: string | null = null;

  constructor(private finance: FinanceService, private router: Router) {}

  // Calls backend login, stores token on success, and navigates to dashboard
  submit() {
    this.error = null;
    if (!this.model.email || !this.model.password) {
      this.error = 'Email and password are required';
      return;
    }
    this.loading = true;
    this.finance.login(this.model.email, this.model.password).subscribe({
      next: (res: any) => {
        const token = res.data?.token || res.data?.accessToken || null;
        if (token) {
          this.finance.setToken(token);
          this.router.navigate(['/dashboard']);
        } else {
          this.error = res.message || 'Login failed';
        }
      },
      error: (err: unknown) => {
        this.error = extractErrorMessage(err, 'Login failed');
        this.loading = false;
      },
      complete: () => this.loading = false,
    });
  }
}
