import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute, provideRouter } from '@angular/router';
import { describe, expect, it } from 'vitest';

import { RecipeUpdate } from './recipe-update';
import { environment } from '../../../environments/environment';

describe('RecipeUpdate - imageUrl', () => {
  let component: RecipeUpdate;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [RecipeUpdate],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        // Le composant lit l'id de la recette dans l'URL : on joue le rôle du routeur
        { provide: ActivatedRoute, useValue: { snapshot: { params: { id: '1' } } } },
      ],
    });

    component = TestBed.createComponent(RecipeUpdate).componentInstance;
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  // Simule le chargement de la page : le composant fait 3 appels GET dans ngOnInit
  function loadRecipe(imageUrl: string | null) {
    component.ngOnInit();

    httpTesting.expectOne(`${environment.apiUrl}/recipes/1`).flush({
      id: 1,
      name: 'Tarte aux pommes',
      description: 'Une tarte simple et rapide',
      servings: 4,
      imageUrl,
    });
    httpTesting.expectOne(`${environment.apiUrl}/recipe-ingredients/recipe/1`).flush([
      {
        id: 10,
        ingredient: { id: 1, name: 'Pomme', unit: 'piece' },
        quantityPerPerson: 1,
        unit: 'piece',
      },
    ]);
    httpTesting.expectOne(`${environment.apiUrl}/ingredients`).flush([]);
  }

  function submittedBody() {
    component.onSubmit();
    return httpTesting.expectOne({ method: 'PUT', url: `${environment.apiUrl}/recipes/1` }).request
      .body;
  }

  it('fills the field with the current image of the recipe', () => {
    loadRecipe('/images/recipes/tarte.webp');

    expect(component.form.controls.imageUrl.value).toBe('/images/recipes/tarte.webp');
  });

  it('leaves the field empty when the recipe has no image', () => {
    loadRecipe(null);

    expect(component.form.controls.imageUrl.value).toBe('');
  });

  it('keeps the current image when the recipe is saved without touching the field', () => {
    loadRecipe('/images/recipes/tarte.webp');

    expect(submittedBody().imageUrl).toBe('/images/recipes/tarte.webp');
  });

  it('sends the new image url', () => {
    loadRecipe(null);
    component.form.patchValue({ imageUrl: ' https://exemple.com/tarte.jpg ' });

    expect(submittedBody().imageUrl).toBe('https://exemple.com/tarte.jpg');
  });

  it('sends null when the image field is cleared', () => {
    loadRecipe('/images/recipes/tarte.webp');
    component.form.patchValue({ imageUrl: '' });

    expect(submittedBody().imageUrl).toBeNull();
  });

  it('rejects an unsafe image url', () => {
    loadRecipe(null);
    component.form.controls.imageUrl.setValue('javascript:alert(1)');

    expect(component.form.controls.imageUrl.hasError('pattern')).toBe(true);
  });

  it('rejects an image url longer than 500 characters', () => {
    loadRecipe(null);
    component.form.controls.imageUrl.setValue('https://' + 'a'.repeat(493));

    expect(component.form.controls.imageUrl.hasError('maxlength')).toBe(true);
  });
});