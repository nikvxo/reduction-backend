package com.nik.reduction.dto;

import java.util.List;

public record RecipeRecommendation(
        Long recipeId,
        String name,
        String description,
        Integer servings,
        int totalIngredients,
        int matchedIngredientCount,
        double matchPercentage,
        List<String> matchedIngredients,
        List<String> missingIngredients
) {
}
