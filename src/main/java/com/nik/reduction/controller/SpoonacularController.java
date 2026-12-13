package com.nik.reduction.controller;
import com.nik.reduction.dto.SpoonacularRecipe;
import com.nik.reduction.service.SpoonacularService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
@RestController
@RequestMapping("/api/spoonacular")
@Tag(name = "Recipe search", description = "Search recipes from Spoonacular")
public class SpoonacularController {
    private final SpoonacularService spoonacularService;
    public SpoonacularController(SpoonacularService spoonacularService) {
        this.spoonacularService = spoonacularService;
    }
    @GetMapping("/search")
    @Operation(summary = "Search recipes by ingredients")
    public List<SpoonacularRecipe> searchByIngredients(
            @RequestParam String ingredients,
            @RequestParam(defaultValue = "5") int number) {
        if (!StringUtils.hasText(ingredients)) {
            throw new IllegalArgumentException("Ingredients are required");
        }
        if (number < 1 || number > 100) {
            throw new IllegalArgumentException("Number must be between 1 and 100");
        }
        return spoonacularService.searchRecipesByIngredients(ingredients, number);
    }
}
