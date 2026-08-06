import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE, ApiResponse } from './api.config';
import { AuthTokenService } from './auth-token.service';

@Injectable({ providedIn: 'root' })
export class HttpApiClient {
  constructor(private http: HttpClient, private authToken: AuthTokenService) {}

  get<T>(path: string): Observable<ApiResponse<T>> {
    return this.http.get<ApiResponse<T>>(this.url(path), this.options());
  }

  post<T>(path: string, body: unknown): Observable<ApiResponse<T>> {
    return this.http.post<ApiResponse<T>>(this.url(path), body, this.options());
  }

  put<T>(path: string, body: unknown): Observable<ApiResponse<T>> {
    return this.http.put<ApiResponse<T>>(this.url(path), body, this.options());
  }

  delete<T>(path: string): Observable<ApiResponse<T>> {
    return this.http.delete<ApiResponse<T>>(this.url(path), this.options());
  }

  private url(path: string) {
    return `${API_BASE}${path}`;
  }

  private options() {
    return { headers: this.authToken.authHeaders() };
  }
}
