import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { FinanceService } from '../services/finance.service';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const finance = inject(FinanceService);
  const router = inject(Router);
  const token = finance.getToken();

  const authorized = token
    ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : request;

  return next(authorized).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status === 401 && !request.url.includes('/auth/')) {
        finance.logout();
        router.navigate(['/login']);
      }
      return throwError(() => error);
    })
  );
};
