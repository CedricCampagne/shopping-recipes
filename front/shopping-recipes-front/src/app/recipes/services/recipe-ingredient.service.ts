import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { RecipeIngredient } from '../models/recipe-ingredient';
import { environment } from '../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class RecipeIgredientService {

  private http = inject(HttpClient);
  private apiUrl = `${environment.apiUrl}/recipe-ingredients/recipe`;

  getByRecipeId(recipeId: number): Observable<RecipeIngredient[]> {
    return this.http.get<RecipeIngredient[]>(`${this.apiUrl}/${recipeId}`);
  }
}
