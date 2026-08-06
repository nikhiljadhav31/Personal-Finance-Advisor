import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { FinanceService } from '../services/finance.service';
import { extractErrorMessage } from '../services/http-error';

@Component({
  selector: 'app-signup',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
  <div class="p-6 max-w-md mx-auto">
    <h2 class="text-xl font-semibold mb-4">Sign Up</h2>
    <form (ngSubmit)="submit()" #f="ngForm">
      <div class="mb-3">
        <input name="name" [(ngModel)]="model.name" required placeholder="Full name"
               class="w-full px-3 py-2 border rounded" />
      </div>
      <div class="mb-3">
        <input name="email" [(ngModel)]="model.email" type="email" required placeholder="Email"
               class="w-full px-3 py-2 border rounded" />
      </div>
      <div class="mb-3">
        <input name="password" [(ngModel)]="model.password" type="password" required minlength="6"
               placeholder="Password (min 6 characters)" class="w-full px-3 py-2 border rounded" />
      </div>
      <div class="flex items-center gap-3">
        <button class="px-4 py-2 bg-green-600 text-white rounded" type="submit" [disabled]="loading">Create Account</button>
        <div *ngIf="loading" class="text-sm text-gray-500">Processing...</div>
      </div>
      <div *ngIf="error" class="text-sm text-red-600 mt-2">{{ error }}</div>
    </form>
    <p class="mt-4 text-sm">Already have an account? <a routerLink="/login" class="text-blue-600">Login</a></p>
  </div>
  `,
  styles: [``]
})
export class SignupComponent {
  model = { name: '', email: '', password: '' };
  loading = false;
  error: string | null = null;

  constructor(private finance: FinanceService, private router: Router) {}

  submit() {
    this.error = null;
    if (!this.model.name || !this.model.email || !this.model.password) {
      this.error = 'All fields are required';
      return;
    }
    if (this.model.password.length < 6) {
      this.error = 'Password must be at least 6 characters';
      return;
    }
    this.loading = true;
    this.finance.register(this.model.name, this.model.email, this.model.password)
      .pipe(finalize(() => (this.loading = false)))
      .subscribe({
        next: res => {
          const token = res.data?.token;
          if (token) {
            this.finance.setToken(token);
            this.router.navigate(['/dashboard']);
          } else {
            this.error = res.message || 'Registration failed';
          }
        },
        error: err => (this.error = extractErrorMessage(err, 'Registration request failed')),
      });
  }
}
