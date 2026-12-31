package com.nik.reduction.controller;

import com.nik.reduction.dto.PageResponse;
import com.nik.reduction.dto.RecipeRecommendation;
import com.nik.reduction.dto.RecipeRequest;
import com.nik.reduction.model.Recipe;
import com.nik.reduction.service.RecipeService;
import com.nik.reduction.util.PaginationSupport;
import com.nik.reduction.util.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/recipes")
@Tag(name = "Recipes", description = "Create and browse recipes")
@Validated
public class RecipeController {

    private final RecipeService recipeService;

    public RecipeController(RecipeService recipeService) {
        this.recipeService = recipeService;
    }

    @GetMapping
    @Operation(summary = "List recipes", description = "Returns recipes with their ingredients.")
    public List<Recipe> getAllRecipes(@AuthenticationPrincipal Jwt jwt) {
        return recipeService.getAllRecipes(AuthenticatedUser.id(jwt));
    }

    @GetMapping("/recommendations")
    @Operation(summary = "Recommend saved recipes using pantry ingredients")
    public List<RecipeRecommendation> getRecommendations(@AuthenticationPrincipal Jwt jwt) {
        return recipeService.getRecommendations(AuthenticatedUser.id(jwt));
    }

    @GetMapping("/page")
    @Operation(summary = "List a page of recipes")
    public PageResponse<Recipe> getRecipesPage(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Page must be zero or greater") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "Size must be at least 1")
            @Max(value = 100, message = "Size must be at most 100") int size,
            @RequestParam(defaultValue = "name") String sort,
            @RequestParam(defaultValue = "asc") String direction,
            @AuthenticationPrincipal Jwt jwt) {
        Pageable pageable = PaginationSupport.create(
                page, size, sort, direction, Set.of("name", "createdAt"));
        return PageResponse.from(recipeService.getRecipes(AuthenticatedUser.id(jwt), pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Recipe> getRecipeById(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return recipeService.getRecipeById(id, AuthenticatedUser.id(jwt))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @Operation(summary = "Create a recipe")
    public ResponseEntity<Recipe> createRecipe(
            @Valid @RequestBody RecipeRequest request, @AuthenticationPrincipal Jwt jwt) {
        Recipe created = recipeService.createRecipe(request, AuthenticatedUser.id(jwt));
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a saved recipe")
    public ResponseEntity<Recipe> updateRecipe(
            @PathVariable Long id,
            @Valid @RequestBody RecipeRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return recipeService.updateRecipe(id, request, AuthenticatedUser.id(jwt))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRecipe(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        recipeService.deleteRecipe(id, AuthenticatedUser.id(jwt));
        return ResponseEntity.noContent().build();
    }
}
