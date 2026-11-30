import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { NEVER } from 'rxjs';
import { beforeEach, describe, expect, it, vi } from 'vitest';

import { Login } from './login';
import { AuthService } from '../services/auth.service';

describe('Login', () => {
  let fixture: ComponentFixture<Login>;
  let element: HTMLElement;
  let loginMock: ReturnType<typeof vi.fn>;

  beforeEach(async () => {
    // Faux login : un Observable qui n'émet jamais, pour ne déclencher aucun setTimeout
    loginMock = vi.fn().mockReturnValue(NEVER);

    await TestBed.configureTestingModule({
      imports: [Login],
      providers: [provideRouter([]), { provide: AuthService, useValue: { login: loginMock } }],
    }).compileComponents();

    fixture = TestBed.createComponent(Login);
    element = fixture.nativeElement;
    await fixture.whenStable();
  });

  // Simule la saisie d'un utilisateur dans un champ
  function fill(selector: string, value: string) {
    const input = element.querySelector<HTMLInputElement>(selector)!;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  }

  // Simule un clic sur « Se connecter » (soumission du formulaire)
  function submit() {
    element.querySelector('form')!.dispatchEvent(new Event('submit'));
  }

  it('should not call the API when the form is empty', () => {
    submit();

    expect(loginMock).not.toHaveBeenCalled();
  });

  it('should not call the API when the email format is invalid', () => {
    fill('input[type="email"]', 'pas-un-email');
    fill('input[type="password"]', 'MotDePasse123!');

    submit();

    expect(loginMock).not.toHaveBeenCalled();
  });

  it('should call the API with the typed email and password when the form is valid', () => {
    fill('input[type="email"]', 'cedric@test.com');
    fill('input[type="password"]', 'MotDePasse123!');

    submit();

    expect(loginMock).toHaveBeenCalledTimes(1);
    expect(loginMock).toHaveBeenCalledWith({
      email: 'cedric@test.com',
      password: 'MotDePasse123!',
    });
  });

  it('should display the required error on the email field once it has been touched', async () => {
    const emailInput = element.querySelector<HTMLInputElement>('input[type="email"]')!;

    // « touched » = l'utilisateur a quitté le champ (événement blur)
    emailInput.dispatchEvent(new Event('blur'));
    await fixture.whenStable();

    expect(element.textContent).toContain("L'email est obligatoire");
  });
});