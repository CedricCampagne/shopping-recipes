import { inject } from '@angular/core';
import { AuthService } from './services/auth.service';
import { AuthStateService } from './services/auth-state.service';
import { catchError, of, retry, tap, throwError, timeout, timer } from 'rxjs';

const SERVER_STARTING_STATUSES = [0, 502, 503, 504];
const RETRY_DELAY_MS = 3000;
const AUTH_CHECK_TIMEOUT_MS = 180_000;

export function initializeAuth() {
  const authService = inject(AuthService);
  const authState = inject(AuthStateService);

  return authService.getCurrentUser().pipe(
    retry({
      delay: (err) =>
        SERVER_STARTING_STATUSES.includes(err.status)
          ? timer(RETRY_DELAY_MS)
          : throwError(() => err),
    }),
    timeout(AUTH_CHECK_TIMEOUT_MS),
    tap((user) => authState.currentUser.set(user)),
    catchError(() => of(null)),
  );
}