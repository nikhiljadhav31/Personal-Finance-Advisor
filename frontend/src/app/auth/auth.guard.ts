import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { map, of } from 'rxjs';
import { FinanceService } from '../services/finance.service';

export const authGuard: CanActivateFn = () => {
  const finance = inject(FinanceService);
  const router = inject(Router);

  if (finance.user) {
    return of(true);
  }
  return finance.loadSession().pipe(map(active => active || router.parseUrl('/login')));
};
