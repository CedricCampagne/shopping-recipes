import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { describe, expect, it, vi } from 'vitest';

import { AuthGuard } from './auth.guard';
import { AuthStateService } from '../services/auth-state.service';

describe('AuthGuard', () => {
  let guard: AuthGuard;
  let authState: AuthStateService;
  let router: Router;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideRouter([])],
    });

    guard = TestBed.inject(AuthGuard);
    authState = TestBed.inject(AuthStateService);
    router = TestBed.inject(Router);

    // Fausse navigation : on observe l'appel sans naviguer réellement
    vi.spyOn(router, 'navigate').mockResolvedValue(true);
  });

  it('should allow access and not redirect when the user is logged in', () => {
    // Arrange
    vi.spyOn(authState, 'isLoggedIn').mockReturnValue(true);

    // Act
    const result = guard.canActivate();

    // Assert
    expect(result).toBe(true);
    expect(router.navigate).not.toHaveBeenCalled();
  });

  it('should block access and redirect to /login when the user is not logged in', () => {
    // Arrange
    vi.spyOn(authState, 'isLoggedIn').mockReturnValue(false);

    // Act
    const result = guard.canActivate();

    // Assert
    expect(result).toBe(false);
    expect(router.navigate).toHaveBeenCalledWith(['/login']);
  });
});