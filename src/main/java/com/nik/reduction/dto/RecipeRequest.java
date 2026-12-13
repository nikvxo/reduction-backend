package com.nik.reduction.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.List;

public class RecipeRequest {
    @NotBlank(message = "Name is required")
    @Size(max = 160, message = "Name must be at most 160 characters")
    private String name;

    @Size(max = 5000, message = "Description must be at most 5000 characters")
    private String description;

    @NotBlank(message = "Instructions are required")
    @Size(max = 10000, message = "Instructions must be at most 10000 characters")
    private String instructions;

    @PositiveOrZero(message = "Prep time must be zero or greater")
    private Integer prepTime;

    @PositiveOrZero(message = "Cook time must be zero or greater")
    private Integer cookTime;

    @NotNull(message = "Servings are required")
    @Min(value = 1, message = "Servings must be at least 1")
    private Integer servings;

    @NotEmpty(message = "At least one ingredient is required")
    private List<@NotNull(message = "Ingredient is required") @Valid IngredientRequest> ingredients;

    // Getters and setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }

    public Integer getPrepTime() { return prepTime; }
    public void setPrepTime(Integer prepTime) { this.prepTime = prepTime; }

    public Integer getCookTime() { return cookTime; }
    public void setCookTime(Integer cookTime) { this.cookTime = cookTime; }

    public Integer getServings() { return servings; }
    public void setServings(Integer servings) { this.servings = servings; }

    public List<IngredientRequest> getIngredients() { return ingredients; }
    public void setIngredients(List<IngredientRequest> ingredients) { this.ingredients = ingredients; }

    public static class IngredientRequest {
        @NotBlank(message = "Ingredient name is required")
        @Size(max = 120, message = "Ingredient name must be at most 120 characters")
        private String name;

        @NotBlank(message = "Ingredient quantity is required")
        @Size(max = 80, message = "Ingredient quantity must be at most 80 characters")
        private String quantity;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getQuantity() { return quantity; }
        public void setQuantity(String quantity) { this.quantity = quantity; }
    }
}
