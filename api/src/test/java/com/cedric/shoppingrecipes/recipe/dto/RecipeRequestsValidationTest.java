package com.cedric.shoppingrecipes.recipe.dto;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.annotation.Annotation;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import jakarta.validation.constraints.Pattern;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.assertFalse;

class RecipeRequestsValidationTest {

    private final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();

    private static final String VALID_DESCRIPTION = "Une description assez longue";

    private <T> boolean violates(T request, String property, Class<? extends Annotation> rule) {
        Set<ConstraintViolation<T>> violations = validator.validateProperty(request, property);
        return violations.stream()
                .anyMatch(v -> rule.isInstance(v.getConstraintDescriptor().getAnnotation()));
    }

    private <T> boolean isValid(T request, String property) {
        return validator.validateProperty(request, property).isEmpty();
    }

    private CreateRecipeRequest create(String name, String description, Integer servings) {
        return new CreateRecipeRequest(name, description, servings,null, List.of());
    }

    private UpdateRecipeRequest update(String name, String description, Integer servings) {
        return new UpdateRecipeRequest(name, description, servings,null, List.of());
    }

    private CreateRecipeRequest createWithImage(String imageUrl) {
        return new CreateRecipeRequest("Tarte", VALID_DESCRIPTION, 4, imageUrl, List.of());
    }

    private UpdateRecipeRequest updateWithImage(String imageUrl) {
        return new UpdateRecipeRequest("Tarte", VALID_DESCRIPTION, 4, imageUrl, List.of());
    }

    // --- CreateRecipeRequest ---

    @Test
    void create_shouldAcceptValidFields() {
        CreateRecipeRequest r = create("a".repeat(255), VALID_DESCRIPTION, 1);
        assertTrue(isValid(r, "name"));
        assertTrue(isValid(r, "description"));
        assertTrue(isValid(r, "servings"));
    }

    @Test
    void create_shouldRejectBlankName() {
        assertTrue(violates(create("", VALID_DESCRIPTION, 4), "name", NotBlank.class));
        assertTrue(violates(create(null, VALID_DESCRIPTION, 4), "name", NotBlank.class));
    }

    @Test
    void create_shouldRejectNameLongerThan255() {
        assertTrue(violates(create("a".repeat(256), VALID_DESCRIPTION, 4), "name", Size.class));
    }

    @Test
    void create_shouldRejectBlankDescription() {
        assertTrue(violates(create("Tarte", " ", 4), "description", NotBlank.class));
        assertTrue(violates(create("Tarte", null, 4), "description", NotBlank.class));
    }

    @Test
    void create_shouldRejectMissingServings() {
        assertTrue(violates(create("Tarte", VALID_DESCRIPTION, null), "servings", NotNull.class));
    }

    @Test
    void create_shouldRejectServingsBelowOne() {
        assertTrue(violates(create("Tarte", VALID_DESCRIPTION, 0), "servings", Min.class));
    }

    // --- UpdateRecipeRequest ---

    @Test
    void update_shouldRejectBlankNameAndTooLongName() {
        assertTrue(violates(update("", VALID_DESCRIPTION, 4), "name", NotBlank.class));
        assertTrue(violates(update("a".repeat(256), VALID_DESCRIPTION, 4), "name", Size.class));
    }

    @Test
    void update_shouldRejectBlankDescription() {
        assertTrue(violates(update("Tarte", "", 4), "description", NotBlank.class));
    }

    @Test
    void update_shouldRejectMissingOrInvalidServings() {
        assertTrue(violates(update("Tarte", VALID_DESCRIPTION, null), "servings", NotNull.class));
        assertTrue(violates(update("Tarte", VALID_DESCRIPTION, 0), "servings", Min.class));
    }

    @Test
    void update_shouldAcceptValidFields() {
        UpdateRecipeRequest r = update("Tarte", VALID_DESCRIPTION, 4);
        assertTrue(isValid(r, "name"));
        assertTrue(isValid(r, "description"));
        assertTrue(isValid(r, "servings"));
    }

    // --- imageUrl ---

    @Test
    void create_shouldAcceptNullOrHttpsImageUrl() {
        assertTrue(isValid(createWithImage(null), "imageUrl"));
        assertTrue(isValid(createWithImage("https://exemple.com/tarte.jpg"), "imageUrl"));
    }

    @Test
    void create_shouldAcceptImageUrlOfExactly500Characters() {
        String url = "https://" + "a".repeat(492);   // 8 + 492 = 500
        assertTrue(isValid(createWithImage(url), "imageUrl"));
    }

    @Test
    void create_shouldRejectImageUrlLongerThan500() {
        String url = "https://" + "a".repeat(493);   // 501
        assertTrue(violates(createWithImage(url), "imageUrl", Size.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://exemple.com/tarte.jpg",
            "javascript:alert(1)",
            "data:image/png;base64,AAAA",
            "ftp://exemple.com/tarte.jpg",
            "https://exemple.com/ma tarte.jpg",
            "",
            " "
    })
    void create_shouldRejectInvalidImageUrl(String imageUrl) {
        assertTrue(violates(createWithImage(imageUrl), "imageUrl", Pattern.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/images/tarte.webp",
            "/images/recipes/tarte-aux-pommes_2.webp"
    })
    void create_shouldAcceptImagePathFromPublicImages(String imageUrl) {
        assertTrue(isValid(createWithImage(imageUrl), "imageUrl"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/images/",
            "/images/../secret.txt",
            "/images/recipes/../../secret.txt",
            "/autre/tarte.webp",
            "images/tarte.webp",
            "//exemple.com/tarte.jpg",
            "/images/ma tarte.webp",
            "/images/tarte.webp?x=<script>"
    })
    void create_shouldRejectUnsafeImagePath(String imageUrl) {
        assertTrue(violates(createWithImage(imageUrl), "imageUrl", Pattern.class));
    }

    @Test
    void update_shouldApplySameImageUrlRules() {
        assertTrue(isValid(updateWithImage(null), "imageUrl"));
        assertTrue(isValid(updateWithImage("https://exemple.com/tarte.jpg"), "imageUrl"));
        assertTrue(violates(updateWithImage("javascript:alert(1)"), "imageUrl", Pattern.class));
        assertTrue(violates(updateWithImage("https://" + "a".repeat(493)), "imageUrl", Size.class));
        assertTrue(isValid(updateWithImage("/images/recipes/tarte.webp"), "imageUrl"));
    }
}