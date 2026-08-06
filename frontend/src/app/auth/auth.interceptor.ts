import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { FinanceService } from '../services/finance.service';

/**
 * Sends the httpOnly session cookie with every API call (and lets Angular attach the
 * XSRF header), and drops the session when the server rejects it.
 */
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const finance = inject(FinanceService);
  const router = inject(Router);

  return next(request.clone({ withCredentials: true })).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status === 401 && !request.url.includes('/auth/')) {
        finance.clearSession();
        router.navigate(['/login']);
      }
      return throwError(() => error);
    })
  );
};
