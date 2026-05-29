import { inject, Injectable } from '@angular/core';
import { CanActivate, Router, UrlTree } from '@angular/router';
import { FinanceService } from '../services/finance.service';

@Injectable({ providedIn: 'root' })
export class AuthGuard implements CanActivate {
  private finance = inject(FinanceService);
  private router = inject(Router);

  canActivate(): boolean | UrlTree {
    const token = this.finance.getToken();
    if (token) {
      return true;
    }
    return this.router.parseUrl('/login');
  }
}
