import { bootstrapApplication } from '@angular/platform-browser';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideRouter, withEnabledBlockingInitialNavigation } from '@angular/router';
import { AppComponent } from './app/app.component';
import { routes } from './app/app.routes';
import { authErrorInterceptor } from './app/services/auth-error.interceptor';

console.log('Starting app bootstrap...');

bootstrapApplication(AppComponent, {
  providers: [
    provideHttpClient(withInterceptors([authErrorInterceptor])),
    provideRouter(routes, withEnabledBlockingInitialNavigation()),
  ],
}).then(() => {
  console.log('App bootstrapped successfully');
}).catch(err => {
  console.error('Bootstrap error:', err);
});
