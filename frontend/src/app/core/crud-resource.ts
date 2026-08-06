import { Observable } from 'rxjs';
import { ApiResponse } from './api.config';
import { HttpApiClient } from './http-api.client';

export class CrudResource<TRequest, TResponse> {
  constructor(private api: HttpApiClient, private path: string) {}

  list(): Observable<ApiResponse<TResponse[]>> {
    return this.api.get<TResponse[]>(this.path);
  }

  create(request: TRequest): Observable<ApiResponse<TResponse>> {
    return this.api.post<TResponse>(this.path, request);
  }

  update(id: number, request: TRequest): Observable<ApiResponse<TResponse>> {
    return this.api.put<TResponse>(`${this.path}/${id}`, request);
  }

  remove(id: number): Observable<ApiResponse<void>> {
    return this.api.delete<void>(`${this.path}/${id}`);
  }
}
