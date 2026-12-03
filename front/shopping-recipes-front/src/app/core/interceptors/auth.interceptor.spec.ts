import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { authInterceptor } from './auth.interceptor';
import { AuthStateService } from '../../auth/services/auth-state.service';

import { environment } from '../../../environments/environment';

const url = `${environment.apiUrl}/recipes`;
const meUrl = `${environment.apiUrl}/auth/me`;
describe('authInterceptor', () => {

  let http: HttpClient;
  let httpTesting: HttpTestingController;
  let authState: AuthStateService;
  let router: Router;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });

    http = TestBed.inject(HttpClient);
    httpTesting = TestBed.inject(HttpTestingController);
    authState = TestBed.inject(AuthStateService);
    router = TestBed.inject(Router);

    // Fausse navigation et console silencieuse (l'intercepteur écrit un console.error sur 401)
    vi.spyOn(router, 'navigate').mockResolvedValue(true);
    vi.spyOn(console, 'error').mockImplementation(() => {});
  });

  afterEach(() => {
    httpTesting.verify();
    vi.restoreAllMocks();
  });

  it('should send every request with credentials so the cookie is included', () => {
    // Act
    http.get(url).subscribe();

    // Assert
    const request = httpTesting.expectOne(url);
    expect(request.request.withCredentials).toBe(true);

    request.flush([]);
  });

  it('should log out, redirect to /login and propagate the error on a 401', () => {
    // Arrange
    authState.currentUser.set({ id: 1, username: 'cedric', email: 'cedric@test.com' });
    let error: unknown;

    // Act
    http.get(url).subscribe({ error: (err) => (error = err) });

    httpTesting.expectOne(url).flush('Non authentifié', {
      status: 401,
      statusText: 'Unauthorized',
    });

    // Assert
    expect(authState.currentUser()).toBeNull();
    expect(router.navigate).toHaveBeenCalledWith(['/login']);
    expect((error as { status: number }).status).toBe(401);
  });

  it('should keep the session and not redirect on other errors', () => {
    // Arrange
    authState.currentUser.set({ id: 1, username: 'cedric', email: 'cedric@test.com' });
    let error: unknown;

    // Act
    http.get(url).subscribe({ error: (err) => (error = err) });

    httpTesting.expectOne(url).flush('Erreur serveur', {
      status: 500,
      statusText: 'Internal Server Error',
    });

    // Assert
    expect(authState.currentUser()).not.toBeNull();
    expect(router.navigate).not.toHaveBeenCalled();
    expect((error as { status: number }).status).toBe(500);
  });

  it('should not redirect on a 401 when nobody is logged in', () => {
    // Arrange : personne n'est connecté (démarrage de l'app ou mauvais mot de passe)
    let error: unknown;

    // Act
    http.get(meUrl).subscribe({ error: (err) => (error = err) });

    httpTesting.expectOne(meUrl).flush('Non authentifié', {
      status: 401,
      statusText: 'Unauthorized',
    });

    // Assert
    expect(router.navigate).not.toHaveBeenCalled();
    expect(console.error).not.toHaveBeenCalled();
    expect((error as { status: number }).status).toBe(401);
  });
});