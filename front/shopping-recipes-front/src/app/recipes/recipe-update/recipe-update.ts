import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { RecipesServices } from '../services/recipes.service';
import { RecipeIgredientService } from '../services/recipe-ingredient.service';
import { Recipe } from '../models/recipe';
import { RecipeIngredient } from '../models/recipe-ingredient';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule } from '@angular/forms';
import { FormGroup, FormControl } from '@angular/forms';
import { UpdateRecipeIngredientRequest } from '../models/update-recipe-ingredient-request';
import { Validators } from '@angular/forms';
import { UpdateRecipeRequest } from '../models/update-recipe-request';
import { Ingredient } from '../models/ingredient';
import { IngredientsService } from '../../ingredient/services/ingredients.service';
import { UIStore } from '../../shared/ui.store';
import { UiButton } from '../../shared/ui/ui-button/ui-button';
import {
  IMAGE_URL_MAX_LENGTH,
  IMAGE_URL_PATTERN,
  normalizeImageUrl,
} from '../../shared/utils/normalize-image-url.utils';

@Component({
  selector: 'app-recipe-update',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, UiButton],
  templateUrl: './recipe-update.html',
  styleUrl: './recipe-update.css',
})
export class RecipeUpdate {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private recipesService = inject(RecipesServices);
  private recipeIngredientService = inject(RecipeIgredientService);
  private ingredientsService = inject(IngredientsService);

  ui = inject(UIStore);

  recipeToUpdate = signal<Recipe | null>(null);
  recipeIngredients = signal<RecipeIngredient[]>([]);
  updateIngredients = signal<UpdateRecipeIngredientRequest[]>([]);

  allIngredients = signal<Ingredient[]>([]);
  selectedIngredient = signal<number | null>(null);

  id = 0;

  form = new FormGroup({
    name: new FormControl('', [
      Validators.required,
      Validators.minLength(5),
      Validators.maxLength(255),
      Validators.pattern(/^\S.*$/),
    ]),
    description: new FormControl('', [
      Validators.required,
      Validators.minLength(15),
      Validators.pattern(/^\S.*$/),
    ]),
    imageUrl: new FormControl('', [
      Validators.maxLength(IMAGE_URL_MAX_LENGTH),
      Validators.pattern(IMAGE_URL_PATTERN),
    ]),
    servings: new FormControl(4, [Validators.required, Validators.min(1)]),
  });

  ngOnInit(): void {
    this.id = Number(this.route.snapshot.params['id']);

    // Charge la recette (sans les ingrédients)
    this.recipesService.getById(this.id).subscribe((res) => {
      this.recipeToUpdate.set(res);
      this.patchFormRecipe(res);
    });

    //Charge les ingrédients de la recette
    this.recipeIngredientService.getByRecipeId(this.id).subscribe((res) => {
      this.recipeIngredients.set(res);
      this.patchFormIngredients(res);
    });

    //Charge tousles ingrédients dela bdd (pour pouvoir les ajouter)
    this.ingredientsService.getAllIngredients().subscribe((res) => {
      this.allIngredients.set(res);
    });
  }

  // Remplit les champs simples du formulaire
  patchFormRecipe(recipe: Recipe) {
    this.form.patchValue({
      name: recipe.name,
      description: recipe.description,
      servings: recipe.servings,
      imageUrl: recipe.imageUrl ?? '',
    });
  }

  // Convertit les RecipeIngredient → UpdateRecipeIngredientRequest
  patchFormIngredients(ingredients: RecipeIngredient[]) {
    this.updateIngredients.set(
      ingredients.map((ing) => ({
        id: ing.id,
        ingredientId: ing.ingredient.id,
        ingredientName: ing.ingredient.name,
        quantityPerPerson: ing.quantityPerPerson,
        unit: ing.unit,
      })),
    );
  }

  onQuantityChange(index: number, event: Event) {
    const value = Number((event.target as HTMLInputElement).value);

    this.updateIngredients.update((list) =>
      list.map((ing, i) => (i === index ? { ...ing, quantityPerPerson: value } : ing)),
    );
  }

  // Envoi du PUT au backend
  onSubmit() {
    this.ui.clearMessage();

    // Validation du form
    if (this.form.invalid) {
      this.ui.showError('Le formulaire est incomplet ou invalide.');
      this.form.markAllAsTouched();
      return;
    }

    // Validation liste de RI non vide et quantités valides
    const emptyList = this.updateIngredients().length === 0;
    const invalidQuantity = this.updateIngredients().some(
      (ing) => ing.quantityPerPerson === null || ing.quantityPerPerson < 0.01,
    );

    if (emptyList || invalidQuantity) {
      this.ui.showError(
        'Veuillez remplir une quantité valide (> 0.01) et ajouter au moins un ingrédient.',
      );
      return;
    }

    this.ui.startLoading();

    const request: UpdateRecipeRequest = {
      name: this.form.value.name!,
      description: this.form.value.description!,
      servings: Number(this.form.value.servings),
      imageUrl: normalizeImageUrl(this.form.controls.imageUrl.value),
      ingredients: this.updateIngredients().map(({ id, ingredientId, quantityPerPerson }) => ({
        id,
        ingredientId,
        quantityPerPerson,
      })),
    };

    this.recipesService.updateRecipe(this.id, request).subscribe({
      next: () => {
        setTimeout(() => {
          this.ui.stopLoading();
          this.ui.showSuccess('Recette mise a jour avec succès !');
        }, 800);

        setTimeout(() => {
          this.router.navigate(['/app/recipes']);
        }, 1400);
      },
      error: (err) => {
        this.ui.stopLoading();

        setTimeout(() => {
          if (err.status === 400) {
            this.ui.showError(err.error?.message ?? 'Erreur lors de la mise à jour.');
          } else {
            this.ui.showError('Erreur lors de la mise à jour.');
          }
        }, 800);
      },
    });
  }

  onSelectIngredient(event: Event) {
    const value = Number((event.target as HTMLSelectElement).value);
    this.selectedIngredient.set(value);
  }

  addIngredientFromDb() {
    const id = this.selectedIngredient();
    if (!id) return;

    const ing = this.allIngredients().find((i) => i.id === id);
    if (!ing) return;
    if (this.updateIngredients().some((i) => i.ingredientId === ing.id)) {
      this.ui.showError('Cet ingrédient est déjà ajouté.');
      return;
    }

    this.updateIngredients.update((list) => [
      ...list,
      {
        id: null,
        ingredientId: ing.id,
        ingredientName: ing.name,
        quantityPerPerson: null,
        unit: ing.unit,
      },
    ]);

    this.selectedIngredient.set(null);
  }

  removeIngredient(index: number) {
    this.updateIngredients.update((list) => list.filter((_,i) => i !== index));
  }

  goToRecipe() {
    this.router.navigateByUrl('/app/recipes');
  }
}
