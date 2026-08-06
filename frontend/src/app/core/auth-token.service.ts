import { Injectable, signal } from '@angular/core';
import { HttpHeaders } from '@angular/common/http';

const TOKEN_KEY = 'token';

@Injectable({ providedIn: 'root' })
export class AuthTokenService {
  private token = signal<string | null>(readStoredToken());

  getToken(): string | null {
    return this.token();
  }

  setToken(token: string | null) {
    this.token.set(token);
    if (token === null) {
      removeStoredItem(TOKEN_KEY);
    } else {
      writeStoredItem(TOKEN_KEY, token);
    }
  }

  clear() {
    this.setToken(null);
  }

  authHeaders(): HttpHeaders {
    const headers = new HttpHeaders({ 'Content-Type': 'application/json' });
    const token = this.token();
    return token ? headers.set('Authorization', `Bearer ${token}`) : headers;
  }
}

function readStoredToken(): string | null {
  try {
    return localStorage.getItem(TOKEN_KEY);
  } catch (e) {
    console.warn('Failed to load token from localStorage:', e);
    return null;
  }
}

function writeStoredItem(key: string, value: string) {
  try {
    localStorage.setItem(key, value);
  } catch (e) {
    console.warn('Failed to save token to localStorage:', e);
  }
}

function removeStoredItem(key: string) {
  try {
    localStorage.removeItem(key);
  } catch (e) {
    console.warn('Failed to remove token from localStorage:', e);
  }
}
