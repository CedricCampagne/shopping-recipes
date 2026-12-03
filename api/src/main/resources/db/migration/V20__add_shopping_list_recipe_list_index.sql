-- V20__add_shopping_list_recipe_list_index.sql
CREATE INDEX idx_shopping_list_recipe_shopping_list_id
    ON shopping_list_recipe (shopping_list_id);