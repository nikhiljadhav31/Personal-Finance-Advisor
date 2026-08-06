import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, RouterOutlet, Router } from '@angular/router';
import { FinanceService } from './services/finance.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, RouterLink, RouterOutlet],
  template: `
    <div style="padding: 20px; background: #f3f4f6; min-height: 100vh;">
      <div style="background: white; padding: 20px; border-radius: 8px; box-shadow: 0 2px 8px rgba(0,0,0,0.1); margin-bottom: 20px;">
        <h1 style="margin: 0 0 10px 0; font-size: 24px; font-weight: bold;">Finance Advisor</h1>
        <div style="display: flex; gap: 20px; align-items: center;">
          <a routerLink="/dashboard" style="color: #2563eb; text-decoration: none; font-size: 14px;">Dashboard</a>
          <div *ngIf="!isLoggedIn()" style="display: flex; gap: 20px;">
            <a routerLink="/login" style="color: #4b5563; text-decoration: none; font-size: 14px;">Login</a>
            <a routerLink="/signup" style="color: #4b5563; text-decoration: none; font-size: 14px;">Sign up</a>
          </div>
          <button *ngIf="isLoggedIn()" (click)="logout()" style="color: #dc2626; background: transparent; border: none; font-size: 14px; cursor: pointer;">Logout</button>
        </div>
      </div>
      <main style="max-width: 1200px; margin: 0 auto;">
        <router-outlet></router-outlet>
      </main>
    </div>
  `,
  styles: []
})
export class AppComponent {
  constructor(private finance: FinanceService, private router: Router) {}

  isLoggedIn() {
    return this.finance.hasValidToken();
  }

  logout() {
    this.finance.logout();
    this.router.navigate(['/login']);
  }
}
