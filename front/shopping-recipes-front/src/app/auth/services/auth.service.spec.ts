import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';

import { AuthService } from './auth.service';
import { LoginRequest } from '../models/login-request';
import { RegisterRequest } from '../models/register-request';
import { UserResponse } from '../models/user-response';

import { environment } from '../../../environments/environment';

describe('AuthService', () => {
  const apiUrl = `${environment.apiUrl}/auth`;
  const user: UserResponse = { id: 1, username: 'cedric', email: 'cedric@test.com' };

  let service: AuthService;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    service = TestBed.inject(AuthService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('should send a POST request with the registration data', () => {
    // Arrange
    const payload: RegisterRequest = {
      username: 'cedric',
      email: 'cedric@test.com',
      password: 'MotDePasse123!',
    };
    let completed = false;

    // Act
    service.register(payload).subscribe({ complete: () => (completed = true) });

    // Assert
    const request = httpTesting.expectOne(`${apiUrl}/register`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(payload);

    request.flush(null);

    expect(completed).toBe(true);
  });

  it('should send a POST request with the credentials and return the user', () => {
    // Arrange
    const payload: LoginRequest = { email: 'cedric@test.com', password: 'MotDePasse123!' };
    let response: UserResponse | undefined;

    // Act
    service.login(payload).subscribe((res) => (response = res));

    // Assert
    const request = httpTesting.expectOne(`${apiUrl}/login`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(payload);

    request.flush(user);

    expect(response).toEqual(user);
  });

  it('should send a POST request to log out', () => {
    // Arrange
    let completed = false;

    // Act
    service.logout().subscribe({ complete: () => (completed = true) });

    // Assert
    const request = httpTesting.expectOne(`${apiUrl}/logout`);
    expect(request.request.method).toBe('POST');

    request.flush(null);

    expect(completed).toBe(true);
  });

  it('should send a GET request to retrieve the current user', () => {
    // Arrange
    let response: UserResponse | undefined;

    // Act
    service.getCurrentUser().subscribe((res) => (response = res));

    // Assert
    const request = httpTesting.expectOne(`${apiUrl}/me`);
    expect(request.request.method).toBe('GET');

    request.flush(user);

    expect(response).toEqual(user);
  });
});