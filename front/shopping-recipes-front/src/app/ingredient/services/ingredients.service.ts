import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { IngredientResponse } from '../models/ingredient-response';
import { CreateIngredientRequest } from '../models/create-ingredient-request';
import { UpdateIngredientRequest } from '../models/update-ingredient.request';
import { environment } from '../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class IngredientsService {
  
  private http = inject(HttpClient)
  private apiUrl = `${environment.apiUrl}/ingredients`;

  getAllIngredients() {
    return this.http.get<IngredientResponse[]>(`${this.apiUrl}`);
  }

  getUnits() {
    return this.http.get<string[]>(`${this.apiUrl}/units`);
  }

  createIngredient(request: CreateIngredientRequest) {
    return this.http.post(`${this.apiUrl}`, request);
  }

  updateIngredient(id: number, request: UpdateIngredientRequest) {
    return this.http.put(`${this.apiUrl}/${id}`, request);
  }

  deleteIngredient(id: number) {
    return this.http.delete(`${this.apiUrl}/${id}`);
  }
}
