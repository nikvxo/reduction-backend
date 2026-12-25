package com.nik.reduction.service;

import com.nik.reduction.dto.RecipeRequest;
import com.nik.reduction.exception.ResourceNotFoundException;
import com.nik.reduction.model.Ingredient;
import com.nik.reduction.model.Recipe;
import com.nik.reduction.model.UserAccount;
import com.nik.reduction.repository.RecipeRepository;
import com.nik.reduction.repository.UserAccountRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class RecipeService {

    private final RecipeRepository recipeRepository;
    private final UserAccountRepository userRepository;

    public RecipeService(RecipeRepository recipeRepository, UserAccountRepository userRepository) {
        this.recipeRepository = recipeRepository;
        this.userRepository = userRepository;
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
        recipe.setName(request.getName());
        recipe.setDescription(request.getDescription());
        recipe.setPrepTime(request.getPrepTime());
        recipe.setCookTime(request.getCookTime());
        recipe.setServings(request.getServings());
        recipe.setInstructions(request.getInstructions());

        // Add ingredients using helper method
        if (request.getIngredients() != null) {
            request.getIngredients().forEach(ingredientReq -> {
                Ingredient ingredient = new Ingredient();
                ingredient.setName(ingredientReq.getName());
                ingredient.setQuantity(ingredientReq.getQuantity());
                recipe.addIngredient(ingredient);
            });
        }

        return recipeRepository.save(recipe);
    }

    @Transactional
    public void deleteRecipe(Long id, Long ownerId) {
        if (!recipeRepository.existsByIdAndOwnerId(id, ownerId)) {
            throw new ResourceNotFoundException("Recipe not found: " + id);
        }
        recipeRepository.deleteById(id);
    }

}
