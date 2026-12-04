import { inject } from "@angular/core";
import { AuthService } from "./services/auth.service";
import { AuthStateService } from "./services/auth-state.service";
import { catchError, of, tap, timeout } from "rxjs";

export function initializeAuth(){
    
    const authService = inject(AuthService);
    const authState = inject(AuthStateService);

    const AUTH_CHECK_TIMEOUT_MS = 5000;

    return authService.getCurrentUser().pipe(
        timeout(AUTH_CHECK_TIMEOUT_MS),
        tap((user) => authState.currentUser.set(user)),
        catchError(() => of(null)),
        );

}