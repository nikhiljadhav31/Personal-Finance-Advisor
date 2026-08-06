import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { FinanceService } from './finance.service';

/**
 * Turns an expired or rejected session into an explicit logout + redirect instead of leaving the
 * app showing stale data with an unexplained failure. Auth endpoints keep their own error handling.
 */
export const authErrorInterceptor: HttpInterceptorFn = (request, next) => {
  const finance = inject(FinanceService);
  const router = inject(Router);

  return next(request).pipe(
    catchError((error: unknown) => {
      const isAuthRequest = request.url.includes('/auth/');
      if (error instanceof HttpErrorResponse && error.status === 401 && !isAuthRequest) {
        finance.logout();
        void router.navigate(['/login']);
      }
      return throwError(() => error);
    })
  );
};
