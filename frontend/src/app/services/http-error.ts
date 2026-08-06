import { HttpErrorResponse } from '@angular/common/http';

/**
 * Extracts the most specific message available for a failed request: the backend `ApiResponse.message`
 * when present, otherwise a description of the transport/status failure.
 */
export function extractErrorMessage(error: unknown, fallback: string): string {
  if (error instanceof HttpErrorResponse) {
    const body = error.error;
    if (typeof body === 'string' && body.trim()) {
      return body;
    }
    if (body && typeof body === 'object' && typeof (body as { message?: unknown }).message === 'string') {
      const message = (body as { message: string }).message;
      if (message.trim()) {
        return message;
      }
    }
    if (error.status === 0) {
      return 'Cannot reach the server. Please check your connection and try again.';
    }
    return `${fallback} (HTTP ${error.status})`;
  }
  if (error instanceof Error && error.message) {
    return error.message;
  }
  return fallback;
}
