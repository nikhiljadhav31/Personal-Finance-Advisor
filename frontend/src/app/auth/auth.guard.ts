import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { FinanceService } from '../services/finance.service';

export const authGuard: CanActivateFn = () => {
  const finance = inject(FinanceService);
  const router = inject(Router);

  if (finance.hasValidToken()) {
    return true;
  }
  finance.logout();
  return router.parseUrl('/login');
};
