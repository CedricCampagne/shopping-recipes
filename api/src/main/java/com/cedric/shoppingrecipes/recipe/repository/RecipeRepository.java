package com.cedric.shoppingrecipes.recipe.repository;

import com.cedric.shoppingrecipes.recipe.entity.Recipe;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RecipeRepository extends JpaRepository<Recipe, Long> {

    @Query("""
        select r
        from Recipe r
        left join fetch r.ingredients ri
        left join fetch ri.ingredient ing
        where r.id = :id
        """
    )
    Optional<Recipe> findByIdWithIngredients(Long id);
}