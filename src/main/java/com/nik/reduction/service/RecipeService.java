package com.nik.reduction.service;

import com.nik.reduction.dto.RecipeRequest;
import com.nik.reduction.dto.RecipeRecommendation;
import com.nik.reduction.exception.ResourceNotFoundException;
import com.nik.reduction.model.Ingredient;
import com.nik.reduction.model.PantryItem;
import com.nik.reduction.model.Recipe;
import com.nik.reduction.model.UserAccount;
import com.nik.reduction.repository.PantryRepository;
import com.nik.reduction.repository.RecipeRepository;
import com.nik.reduction.repository.UserAccountRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class RecipeService {

    private final RecipeRepository recipeRepository;
    private final PantryRepository pantryRepository;
    private final UserAccountRepository userRepository;

    public RecipeService(
            RecipeRepository recipeRepository,
            PantryRepository pantryRepository,
            UserAccountRepository userRepository) {
        this.recipeRepository = recipeRepository;
        this.pantryRepository = pantryRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<RecipeRecommendation> getRecommendations(Long ownerId) {
        Set<String> pantryNames = pantryRepository.findAllOrderByExpiration(ownerId).stream()
                .map(PantryItem::getName)
                .map(this::normalizeIngredientName)
                .collect(Collectors.toSet());

        return recipeRepository.findAllByOwnerId(ownerId).stream()
                .map(recipe -> recommendationFor(recipe, pantryNames))
                .filter(recommendation -> recommendation.matchedIngredientCount() > 0)
                .sorted(java.util.Comparator
                        .comparingDouble(RecipeRecommendation::matchPercentage).reversed()
                        .thenComparing(java.util.Comparator.comparingInt(
                                RecipeRecommendation::matchedIngredientCount).reversed())
                        .thenComparingInt(recommendation -> recommendation.missingIngredients().size())
                        .thenComparing(RecipeRecommendation::name, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(RecipeRecommendation::recipeId))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Recipe> getAllRecipes(Long ownerId) {
        return recipeRepository.findAllByOwnerId(ownerId);
    }

    @Transactional(readOnly = true)
    public Page<Recipe> getRecipes(Long ownerId, Pageable pageable) {
        Page<Long> ids = recipeRepository.findPageIds(ownerId, pageable);
        if (ids.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, ids.getTotalElements());
        }

        Map<Long, Recipe> recipesById = recipeRepository.findByIdInAndOwnerId(ids.getContent(), ownerId).stream()
                .collect(Collectors.toMap(Recipe::getId, Function.identity()));
        List<Recipe> orderedRecipes = ids.getContent().stream()
                .map(recipesById::get)
                .filter(java.util.Objects::nonNull)
                .toList();
        return new PageImpl<>(orderedRecipes, pageable, ids.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Optional<Recipe> getRecipeById(Long id, Long ownerId) {
        return recipeRepository.findByIdAndOwnerId(id, ownerId);
    }

    @Transactional
    public Recipe createRecipe(RecipeRequest request, Long ownerId) {
        Recipe recipe = new Recipe();
        recipe.setOwner(userRepository.getReferenceById(ownerId));
        applyRequest(recipe, request);
        return recipeRepository.save(recipe);
    }

    @Transactional
    public Optional<Recipe> updateRecipe(Long id, RecipeRequest request, Long ownerId) {
        return recipeRepository.findByIdAndOwnerId(id, ownerId).map(recipe -> {
            recipe.getIngredients().clear();
            applyRequest(recipe, request);
            return recipeRepository.save(recipe);
        });
    }

    private void applyRequest(Recipe recipe, RecipeRequest request) {
        recipe.setName(request.getName());
        recipe.setDescription(request.getDescription());
        recipe.setPrepTime(request.getPrepTime());
        recipe.setCookTime(request.getCookTime());
        recipe.setServings(request.getServings());
        recipe.setInstructions(request.getInstructions());

        request.getIngredients().forEach(ingredientRequest -> {
            Ingredient ingredient = new Ingredient();
            ingredient.setName(ingredientRequest.getName());
            ingredient.setQuantity(ingredientRequest.getQuantity());
            recipe.addIngredient(ingredient);
        });
    }

    @Transactional
    public void deleteRecipe(Long id, Long ownerId) {
        if (!recipeRepository.existsByIdAndOwnerId(id, ownerId)) {
            throw new ResourceNotFoundException("Recipe not found: " + id);
        }
        recipeRepository.deleteById(id);
    }

    private RecipeRecommendation recommendationFor(Recipe recipe, Set<String> pantryNames) {
        List<String> matchedIngredients = recipe.getIngredients().stream()
                .map(Ingredient::getName)
                .filter(name -> pantryNames.contains(normalizeIngredientName(name)))
                .toList();
        List<String> missingIngredients = recipe.getIngredients().stream()
                .map(Ingredient::getName)
                .filter(name -> !pantryNames.contains(normalizeIngredientName(name)))
                .toList();
        int totalIngredients = recipe.getIngredients().size();
        double matchPercentage = totalIngredients == 0 ? 0
                : Math.round(matchedIngredients.size() * 1000.0 / totalIngredients) / 10.0;

        return new RecipeRecommendation(
                recipe.getId(),
                recipe.getName(),
                recipe.getDescription(),
                recipe.getServings(),
                totalIngredients,
                matchedIngredients.size(),
                matchPercentage,
                matchedIngredients,
                missingIngredients);
    }

    private String normalizeIngredientName(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }
}
