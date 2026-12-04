import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { describe, expect, it, vi } from 'vitest';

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
    vi.useRealTimers();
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

  it('should start as logged out on a server error that is not retried (500)', () => {
    // Arrange
    let result: unknown = 'not-emitted';
    let error: unknown;

    // Act
    TestBed.runInInjectionContext(() => initializeAuth()).subscribe({
      next: (value) => (result = value),
      error: (err) => (error = err),
    });

    httpTesting.expectOne(meUrl).flush('Erreur serveur', {
      status: 500,
      statusText: 'Internal Server Error',
    });

    // Assert
    expect(error).toBeUndefined();
    expect(result).toBeNull();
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

  it('should start as logged out after 3 minutes without any answer', () => {
    // Arrange
    vi.useFakeTimers();
    let result: unknown = 'not-emitted';
    let error: unknown;

    // Act
    TestBed.runInInjectionContext(() => initializeAuth()).subscribe({
      next: (value) => (result = value),
      error: (err) => (error = err),
    });

    const request = httpTesting.expectOne(meUrl); // la requête part, personne ne répond

    // Assert : on attend encore juste avant la limite
    vi.advanceTimersByTime(179_999);
    expect(result).toBe('not-emitted');

    // Assert : on abandonne à la limite
    vi.advanceTimersByTime(1);
    expect(error).toBeUndefined();
    expect(result).toBeNull();
    expect(authState.currentUser()).toBeNull();
    expect(request.cancelled).toBe(true);
  });

  it.each([502, 503, 504])(
    'should retry while the server is starting (%i) and restore the session',
    (status) => {
      // Arrange
      vi.useFakeTimers();
      const user: UserResponse = {
        id: 1,
        username: 'cedric',
        email: 'cedric@test.com',
      };

      // Act
      TestBed.runInInjectionContext(() => initializeAuth()).subscribe();

      httpTesting.expectOne(meUrl).flush('Serveur en démarrage', {
        status,
        statusText: 'Service unavailable',
      });
      vi.advanceTimersByTime(3000);
      httpTesting.expectOne(meUrl).flush(user);

      // Assert
      expect(authState.currentUser()).toEqual(user);
    },
  );
});