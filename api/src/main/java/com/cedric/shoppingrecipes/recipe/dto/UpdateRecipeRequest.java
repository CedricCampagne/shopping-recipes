package com.cedric.shoppingrecipes.recipe.dto;

import com.cedric.shoppingrecipes.recipeingredient.dto.UpdateRecipeIngredientRequest;

import jakarta.validation.constraints.*;
import jakarta.validation.Valid;

import java.util.List;

public record UpdateRecipeRequest(
        @NotBlank(message = "Le nom de la recette est obligatoire")
        @Size(max = 255, message = "Le nom de la recette ne doit pas dépasser 255 caractères")
        String name,

        @NotBlank(message = "La description est obligatoire")
        String description,

        @NotNull(message = "Le nombre de portions est obligatoire")
        @Min(value = 1, message = "Le nombre de portions doit être au moins 1")
        Integer servings,

        @Size(max = 500, message = "Le lien de l'image ne doit pas dépasser 500 caractères")
        @Pattern(
                regexp = "^(https://\\S+|/images/(?!.*\\.\\.)[A-Za-z0-9_./-]+)$",
                message = "L'image doit être un lien https:// ou un chemin /images/..., sans espace ni caractère spécial"
        )
        String imageUrl,

        @NotEmpty(message = "La recette doit contenir au moins un ingrédient")
        @Valid
        List<UpdateRecipeIngredientRequest> ingredients
) {
}