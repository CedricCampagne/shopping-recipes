import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { describe, expect, it } from 'vitest';

import { initializeAuth } from './auth-initializer';
import { AuthStateService } from './services/auth-state.service';
import { UserResponse } from './models/user-response';

import { environment } from '../../environments/environment';

const meUrl = `${environment.apiUrl}/auth/me`;

describe('initializeAuth', () => {
  let httpTesting: HttpTestingController;
  let authState: AuthStateService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    httpTesting = TestBed.inject(HttpTestingController);
    authState = TestBed.inject(AuthStateService);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('should treat a 401 as "not logged in" without failing', () => {
    // Arrange
    let result: unknown = 'not-emitted';
    let error: unknown;

    // Act
    TestBed.runInInjectionContext(() => initializeAuth()).subscribe({
      next: (value) => (result = value),
      error: (err) => (error = err),
    });

    httpTesting.expectOne(meUrl).flush('Non authentifié', {
      status: 401,
      statusText: 'Unauthorized',
    });

    // Assert
    expect(error).toBeUndefined();
    expect(result).toBeNull();
    expect(authState.currentUser()).toBeNull();
  });

  it('should propagate other errors and keep the user logged out', () => {
    // Arrange
    let error: unknown;

    // Act
    TestBed.runInInjectionContext(() => initializeAuth()).subscribe({
      error: (err) => (error = err),
    });

    httpTesting.expectOne(meUrl).flush('Erreur serveur', {
      status: 500,
      statusText: 'Internal Server Error',
    });

    // Assert
    expect((error as { status: number }).status).toBe(500);
    expect(authState.currentUser()).toBeNull();
  });

  it('should restore the session when /auth/me returns the current user', () => {
    // Arrange
    const user: UserResponse = {
      id: 1,
      username: 'cedric',
      email: 'cedric@test.com',
    };

    // Act
    TestBed.runInInjectionContext(() => initializeAuth()).subscribe();

    httpTesting.expectOne(meUrl).flush(user);

    // Assert
    expect(authState.currentUser()).toEqual(user);
    expect(authState.isLoggedIn()).toBe(true);
  });
});