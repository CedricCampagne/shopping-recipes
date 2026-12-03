package com.cedric.shoppingrecipes.shoppinglist.service;

import com.cedric.shoppingrecipes.recipe.exception.RecipeNotFoundException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;

import com.cedric.shoppingrecipes.shoppinglist.ShoppingListStatus;

import com.cedric.shoppingrecipes.shoppinglist.entity.ShoppingListRecipe;
import com.cedric.shoppingrecipes.ingredient.entity.Ingredient;
import com.cedric.shoppingrecipes.recipe.entity.Recipe;
import com.cedric.shoppingrecipes.recipeingredient.entity.RecipeIngredient;
import com.cedric.shoppingrecipes.shoppinglist.entity.ShoppingList;
import com.cedric.shoppingrecipes.shoppinglist.entity.ShoppingListItem;
import com.cedric.shoppingrecipes.user.entity.User;

import com.cedric.shoppingrecipes.recipe.repository.RecipeRepository;
import com.cedric.shoppingrecipes.recipeingredient.repository.RecipeIngredientRepository;
import com.cedric.shoppingrecipes.shoppinglist.repository.ShoppingListRepository;
import com.cedric.shoppingrecipes.user.repository.UserRepository;

import com.cedric.shoppingrecipes.shoppinglist.dto.CreateShoppingListRequest;
import com.cedric.shoppingrecipes.shoppinglist.dto.ShoppingListItemResponse;
import com.cedric.shoppingrecipes.shoppinglist.dto.ShoppingListResponse;

import com.cedric.shoppingrecipes.shoppinglist.mapper.ShoppingListMapper;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;

import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

@ExtendWith(MockitoExtension.class)
class ShoppingListServiceTest {

    @Mock private RecipeRepository recipeRepository;
    @Mock private RecipeIngredientRepository recipeIngredientRepository;
    @Mock private ShoppingListRepository shoppingListRepository;
    @Mock private UserRepository userRepository;
    @Spy private ShoppingListMapper shoppingListMapper = new ShoppingListMapper();

    @InjectMocks private ShoppingListService shoppingListService;

    private Ingredient butter;

    @BeforeEach
    void setUp() {
        // getCurrentUser() lit l'utilisateur dans le SecurityContext : on le simule
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("test@example.com", null, List.of()));

        User user = new User();
        user.setId(1L);
        user.setEmail("test@example.com");
        lenient().when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));

        lenient().when(shoppingListRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        //when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        //when(shoppingListRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        butter = new Ingredient();
        butter.setId(1L);
        butter.setName("Beurre");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldNotMergeSameIngredientWithDifferentUnits() {
        stubRecipe(1L, "Recette g", 50.0, "g");
        stubRecipe(2L, "Recette kg", 0.1, "kg");

        ShoppingListResponse response = shoppingListService.createShoppingList(
                request(selection(1L, 4), selection(2L, 4)));

        assertThat(response.items()).hasSize(2);
        assertThat(quantityOf(response, "g")).isCloseTo(200.0, within(0.0001));
        assertThat(quantityOf(response, "kg")).isCloseTo(0.4, within(0.0001));
    }

    @Test
    void shouldMergeSameIngredientWithSameUnit() {
        stubRecipe(1L, "Recette 1", 50.0, "g");
        stubRecipe(2L, "Recette 2", 25.0, "g");

        ShoppingListResponse response = shoppingListService.createShoppingList(
                request(selection(1L, 4), selection(2L, 2)));

        assertThat(response.items()).hasSize(1);
        assertThat(quantityOf(response, "g")).isCloseTo(250.0, within(0.0001));
    }

    // ---- outils du test ----

    private void stubRecipe(Long recipeId, String name, double quantityPerPerson, String unit) {
        Recipe recipe = new Recipe();
        recipe.setId(recipeId);
        recipe.setName(name);

        RecipeIngredient ri = new RecipeIngredient();
        ri.setRecipe(recipe);
        ri.setIngredient(butter);
        ri.setQuantityPerPerson(quantityPerPerson);
        ri.setUnit(unit);

        when(recipeRepository.findById(recipeId)).thenReturn(Optional.of(recipe));
        when(recipeIngredientRepository.findByRecipeId(recipeId)).thenReturn(List.of(ri));
    }

    @Test
    void shouldMergeOnlyMatchingLinesWhenRecipesHaveSeveralIngredients() {
        Ingredient flour = ingredient(2L, "Farine");
        Ingredient sugar = ingredient(3L, "Sucre");

        stubRecipeLines(1L, line(butter, 50.0, "g"), line(flour, 100.0, "g"));
        stubRecipeLines(2L, line(butter, 25.0, "g"), line(sugar, 30.0, "g"));

        shoppingListService.createShoppingList(request(selection(1L, 4), selection(2L, 2)));

        ShoppingList saved = savedList();

        assertThat(saved.getItems()).hasSize(3);
        assertThat(quantityOf(saved, butter, "g")).isCloseTo(250.0, within(0.0001)); // 50x4 + 25x2
        assertThat(quantityOf(saved, flour, "g")).isCloseTo(400.0, within(0.0001));  // 100x4
        assertThat(quantityOf(saved, sugar, "g")).isCloseTo(60.0, within(0.0001));   // 30x2
    }

    @Test
    void shouldRejectEmptyRecipeList() {
        assertThatThrownBy(() -> shoppingListService.createShoppingList(request()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("La liste des recettes ne peut pas être vide.");

        verify(shoppingListRepository, never()).save(any());
    }

    @Test
    void shouldRejectNullRecipeList() {
        assertThatThrownBy(() -> shoppingListService.createShoppingList(new CreateShoppingListRequest(null)))
                .isInstanceOf(IllegalArgumentException.class);

        verify(shoppingListRepository, never()).save(any());
    }

    @Test
    void shouldNotSaveAnythingWhenARecipeIsNotFound() {
        stubRecipe(1L, "Recette 1", 50.0, "g");
        when(recipeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> shoppingListService.createShoppingList(
                request(selection(1L, 4), selection(99L, 2))))
                .isInstanceOf(RecipeNotFoundException.class);

        verify(shoppingListRepository, never()).save(any());
    }

    @Test
    void shouldAttachTheListToTheCurrentUserWithStatusEnCours() {
        stubRecipe(1L, "Recette 1", 50.0, "g");

        shoppingListService.createShoppingList(request(selection(1L, 4)));

        ShoppingList saved = savedList();

        assertThat(saved.getUser().getEmail()).isEqualTo("test@example.com");
        assertThat(saved.getStatus()).isEqualTo(ShoppingListStatus.EN_COURS);
        assertThat(saved.getRecipes())
                .extracting(ShoppingListRecipe::getServings)
                .containsExactly(4);
    }

    @Test
    void shouldAddUpQuantitiesWhenTheSameRecipeIsSelectedTwice() {
        stubRecipe(1L, "Recette 1", 50.0, "g");

        shoppingListService.createShoppingList(request(selection(1L, 4), selection(1L, 2)));

        ShoppingList saved = savedList();

        assertThat(saved.getItems()).hasSize(1);
        assertThat(quantityOf(saved, butter, "g")).isCloseTo(300.0, within(0.0001)); // 50x4 + 50x2
        assertThat(saved.getRecipes()).hasSize(2);
    }



    private CreateShoppingListRequest.RecipeSelection selection(Long recipeId, int servings) {
        return new CreateShoppingListRequest.RecipeSelection(recipeId, servings);
    }

    private CreateShoppingListRequest request(CreateShoppingListRequest.RecipeSelection... selections) {
        return new CreateShoppingListRequest(List.of(selections));
    }

    private double quantityOf(ShoppingListResponse response, String unit) {
        return response.items().stream()
                .filter(i -> i.unit().equals(unit))
                .map(ShoppingListItemResponse::totalQuantity)
                .findFirst()
                .orElseThrow();
    }

    private Ingredient ingredient(Long id, String name) {
        Ingredient ingredient = new Ingredient();
        ingredient.setId(id);
        ingredient.setName(name);
        return ingredient;
    }

    private RecipeIngredient line(Ingredient ingredient, double quantityPerPerson, String unit) {
        RecipeIngredient ri = new RecipeIngredient();
        ri.setIngredient(ingredient);
        ri.setQuantityPerPerson(quantityPerPerson);
        ri.setUnit(unit);
        return ri;
    }

    private void stubRecipeLines(Long recipeId, RecipeIngredient... lines) {
        Recipe recipe = new Recipe();
        recipe.setId(recipeId);
        recipe.setName("Recette " + recipeId);

        when(recipeRepository.findById(recipeId)).thenReturn(Optional.of(recipe));
        when(recipeIngredientRepository.findByRecipeId(recipeId)).thenReturn(List.of(lines));
    }

    // Récupère la liste réellement passée à save() : on teste le calcul, pas le mapper
    private ShoppingList savedList() {
        ArgumentCaptor<ShoppingList> captor = ArgumentCaptor.forClass(ShoppingList.class);
        verify(shoppingListRepository).save(captor.capture());
        return captor.getValue();
    }

    private double quantityOf(ShoppingList list, Ingredient ingredient, String unit) {
        return list.getItems().stream()
                .filter(i -> i.getIngredient().getId().equals(ingredient.getId()) && i.getUnit().equals(unit))
                .map(ShoppingListItem::getTotalQuantity)
                .findFirst()
                .orElseThrow();
    }
}
