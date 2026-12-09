import { HttpErrorResponse } from '@angular/common/http';

/** Base URL of the Spring Boot backend. */
export const API_URL = 'http://localhost:8080/api';

/** Turns an HTTP error into a message that can be shown to the user. */
export function errorMessage(err: unknown): string {
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0) {
      return 'The server is not reachable. Is the backend running on port 8080?';
    }
    if (err.status === 401) {
      return 'Wrong e-mail or password.';
    }
    if (err.error && typeof err.error === 'object' && 'message' in err.error) {
      return (err.error as { message: string }).message;
    }
    return `Request failed (${err.status})`;
  }
  return 'Unexpected error';
}

/** Saves a downloaded Blob (CSV, .ics) as a file in the browser. */
export function saveFile(blob: Blob, fileName: string): void {
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = fileName;
  link.click();
  URL.revokeObjectURL(url);
}
