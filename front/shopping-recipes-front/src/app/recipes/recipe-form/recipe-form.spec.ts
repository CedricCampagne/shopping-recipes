import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { describe, expect, it } from 'vitest';

import { RecipeForm } from './recipe-form';
import { environment } from '../../../environments/environment';

describe('RecipeForm - imageUrl', () => {
  let component: RecipeForm;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [RecipeForm],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });

    component = TestBed.createComponent(RecipeForm).componentInstance;
    httpTesting = TestBed.inject(HttpTestingController);

    // Requêtes lancées dès la création du composant (unités + ingrédients)
    httpTesting.expectOne(`${environment.apiUrl}/ingredients/units`).flush([]);
    httpTesting.expectOne(`${environment.apiUrl}/ingredients`).flush([]);

    // Formulaire valide sauf pour l'image, que chaque test règle lui-même
    component.form.patchValue({
      name: 'Tarte aux pommes',
      description: 'Une tarte simple et rapide',
    });
    component.recipeIngredients.set([
      { index: 0, ingredientId: 1, name: 'Pomme', unit: 'piece', quantityPerPerson: 1 },
    ]);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  function submittedBody() {
    component.onSubmit();
    return httpTesting.expectOne({ method: 'POST', url: `${environment.apiUrl}/recipes` }).request
      .body;
  }

  it('sends null when the image field is empty', () => {
    component.form.patchValue({ imageUrl: '' });

    expect(submittedBody().imageUrl).toBeNull();
  });

  it('sends the image url without surrounding spaces', () => {
    component.form.patchValue({ imageUrl: '  https://exemple.com/tarte.jpg  ' });

    expect(submittedBody().imageUrl).toBe('https://exemple.com/tarte.jpg');
  });

  it('sends an image path from public/images without surrounding spaces', () => {
    component.form.patchValue({ imageUrl: ' /images/recipes/tarte.webp ' });

    expect(submittedBody().imageUrl).toBe('/images/recipes/tarte.webp');
  });

  it.each(['', 'https://exemple.com/tarte.jpg', '/images/recipes/tarte.webp'])(
    'accepts %j',
    (value) => {
      component.form.controls.imageUrl.setValue(value);

      expect(component.form.controls.imageUrl.valid).toBe(true);
    },
  );

  it.each([
    'http://exemple.com/tarte.jpg',
    'javascript:alert(1)',
    'https://exemple.com/ma tarte.jpg',
    '/images/',
    '/images/../secret.txt',
    '//exemple.com/tarte.jpg',
    '/autre/tarte.webp',
    'images/tarte.webp',
    '/images/ma tarte.webp',
  ])('rejects %j', (value) => {
    component.form.controls.imageUrl.setValue(value);

    expect(component.form.controls.imageUrl.hasError('pattern')).toBe(true);
  });

  it('rejects an image url longer than 500 characters', () => {
    component.form.controls.imageUrl.setValue('https://' + 'a'.repeat(493));

    expect(component.form.controls.imageUrl.hasError('maxlength')).toBe(true);
  });
});