import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { RecipeIgredientService } from './recipe-ingredient.service';
import { environment } from '../../../environments/environment';

describe('RecipeIgredientService', () => {
  let service: RecipeIgredientService;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(RecipeIgredientService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpTesting.verify());

  it('should get the ingredients of a recipe from /recipe-ingredients/recipe/{id}', () => {
    let result: unknown;
    service.getByRecipeId(1).subscribe((r) => (result = r));

    const req = httpTesting.expectOne(`${environment.apiUrl}/recipe-ingredients/recipe/1`);
    expect(req.request.method).toBe('GET');
    req.flush([]);

    expect(result).toEqual([]);
  });
});