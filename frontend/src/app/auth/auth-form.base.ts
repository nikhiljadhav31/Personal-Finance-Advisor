import { Router } from '@angular/router';
import { Observable } from 'rxjs';
import { ApiResponse } from '../core/api.config';
import { FinanceService } from '../services/finance.service';

export abstract class AuthFormBase {
  loading = false;
  error: string | null = null;

  protected constructor(protected finance: FinanceService, protected router: Router) {}

  // Submits an auth request, stores the returned token and navigates to the dashboard
  protected submitAuthRequest(request: Observable<ApiResponse<any>>, action: string) {
    this.loading = true;
    request.subscribe({
      next: (res) => {
        const token = res.data?.token || res.data?.accessToken || null;
        if (token) {
          this.finance.setToken(token);
          this.router.navigate(['/dashboard']);
        } else {
          this.error = res.message || `${action} failed`;
        }
      },
      error: () => (this.error = `${action} request failed`),
      complete: () => (this.loading = false),
    });
  }
}
