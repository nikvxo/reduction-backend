package com.nik.reduction.controller;

import com.nik.reduction.repository.PantryRepository;
import com.nik.reduction.repository.RecipeRepository;
import com.nik.reduction.repository.UserAccountRepository;
import com.nik.reduction.model.UserAccount;
import com.nik.reduction.service.AuthService;
import com.nik.reduction.dto.AuthResponse;
import com.nik.reduction.model.Ingredient;
import com.nik.reduction.model.PantryItem;
import com.nik.reduction.model.Recipe;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
class PantryAndRecipeControllerIntegrationTest {

    private MockMvc mockMvc;
    @Autowired private WebApplicationContext context;
    @Autowired private PantryRepository pantryRepository;
    @Autowired private RecipeRepository recipeRepository;
    @Autowired private UserAccountRepository userRepository;
    @Autowired private AuthService authService;
    private UserAccount owner;

    @BeforeEach
    void cleanDatabase() {
        recipeRepository.deleteAll();
        pantryRepository.deleteAll();
        userRepository.deleteAll();
        AuthResponse auth = authService.register("test@example.com", "test-password");
        owner = userRepository.findByEmail(auth.email()).orElseThrow();
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .defaultRequest(get("/").header("Authorization", "Bearer " + auth.accessToken()))
                .apply(springSecurity())
                .build();
    }

    @Test
    void createsAndListsPantryItem() throws Exception {
        mockMvc.perform(post("/api/pantry")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Tomatoes\",\"quantity\":4,\"unit\":\"count\",\"expirationDate\":\"" + LocalDate.now().plusDays(5) + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Tomatoes"))
                .andExpect(jsonPath("$.quantity").value(4));

        mockMvc.perform(get("/api/pantry"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Tomatoes"));
    }

    @Test
    void paginatesPantryItemsInRequestedSortOrder() throws Exception {
        pantryRepository.saveAllAndFlush(List.of(
                pantryItem("Carrots", 3),
                pantryItem("Apples", 1),
                pantryItem("Beans", 2)
        ));

        mockMvc.perform(get("/api/pantry/page")
                        .param("page", "0")
                        .param("size", "2")
                        .param("sort", "name"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false))
                .andExpect(jsonPath("$.content[0].name").value("Apples"))
                .andExpect(jsonPath("$.content[1].name").value("Beans"));

        mockMvc.perform(get("/api/pantry/page")
                        .param("page", "1")
                        .param("size", "2")
                        .param("sort", "name"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Carrots"))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void rejectsInvalidPaginationParameters() throws Exception {
        mockMvc.perform(get("/api/pantry/page").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.page").value("Page must be zero or greater"));

        mockMvc.perform(get("/api/recipes/page").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.size").value("Size must be at most 100"));

        mockMvc.perform(get("/api/recipes/page").param("sort", "password"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Sort must be one of: createdAt, name"));

        mockMvc.perform(get("/api/pantry/page").param("page", "first"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.page").value("Invalid value"));
    }

    @Test
    void rejectsInvalidPantryItem() throws Exception {
        mockMvc.perform(post("/api/pantry")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\",\"quantity\":-1,\"unit\":\"\",\"expirationDate\":\"" + LocalDate.now().minusDays(1) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(jsonPath("$.fieldErrors.name").value("Name is required"))
                .andExpect(jsonPath("$.fieldErrors.quantity").value("Quantity must be zero or greater"))
                .andExpect(jsonPath("$.fieldErrors.expirationDate").value("Expiration date must be today or in the future"));
    }

    @Test
    void rejectsMalformedPantryRequestBody() throws Exception {
        mockMvc.perform(post("/api/pantry")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request body is invalid"))
                .andExpect(jsonPath("$.fieldErrors").isEmpty());
    }

    @Test
    void returnsNotFoundForUnknownPantryItem() throws Exception {
        mockMvc.perform(get("/api/pantry/999999")).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/pantry/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Pantry item not found: 999999"));
    }

    @Test
    void createsAndGetsRecipe() throws Exception {
        mockMvc.perform(post("/api/recipes")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Tomato Pasta\",\"description\":\"Quick pasta\",\"instructions\":\"Boil pasta and add tomatoes\",\"prepTime\":10,\"cookTime\":20,\"servings\":2,\"ingredients\":[{\"name\":\"Tomatoes\",\"quantity\":\"2 cups\"},{\"name\":\"Pasta\",\"quantity\":\"200 grams\"}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Tomato Pasta"))
                .andExpect(jsonPath("$.ingredients.length()").value(2));

        mockMvc.perform(get("/api/recipes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Tomato Pasta"));
    }

    @Test
    void updatesRecipeFieldsAndReplacesIngredients() throws Exception {
        Recipe original = recipe("Old Soup", "Water");
        original.getIngredients().get(0).setQuantity("1 liter");
        Recipe saved = recipeRepository.saveAndFlush(original);

        mockMvc.perform(put("/api/recipes/" + saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Updated Soup\",\"description\":\"A new description\",\"instructions\":\"Simmer slowly\",\"prepTime\":5,\"cookTime\":30,\"servings\":4,\"ingredients\":[{\"name\":\"Tomatoes\",\"quantity\":\"2 cups\"},{\"name\":\"Basil\",\"quantity\":\"1 bunch\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Soup"))
                .andExpect(jsonPath("$.description").value("A new description"))
                .andExpect(jsonPath("$.instructions").value("Simmer slowly"))
                .andExpect(jsonPath("$.servings").value(4))
                .andExpect(jsonPath("$.ingredients.length()").value(2))
                .andExpect(jsonPath("$.ingredients[0].name").value("Tomatoes"))
                .andExpect(jsonPath("$.ingredients[1].name").value("Basil"));

        mockMvc.perform(get("/api/recipes/" + saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ingredients.length()").value(2))
                .andExpect(jsonPath("$.ingredients[0].quantity").value("2 cups"));

        mockMvc.perform(put("/api/recipes/999999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Updated Soup\",\"instructions\":\"Simmer\",\"servings\":2,\"ingredients\":[{\"name\":\"Water\",\"quantity\":\"1 cup\"}]}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void paginatesRecipesAndIncludesIngredients() throws Exception {
        recipeRepository.saveAllAndFlush(List.of(
                recipe("Zucchini Soup", "Zucchini"),
                recipe("Apple Pie", "Apples"),
                recipe("Bean Salad", "Beans")
        ));

        mockMvc.perform(get("/api/recipes/page")
                        .param("page", "0")
                        .param("size", "2")
                        .param("sort", "name"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].name").value("Apple Pie"))
                .andExpect(jsonPath("$.content[0].ingredients[0].name").value("Apples"))
                .andExpect(jsonPath("$.content[1].name").value("Bean Salad"));
    }

    @Test
    void recommendsRecipesByPantryIngredientCoverage() throws Exception {
        pantryRepository.saveAllAndFlush(List.of(
                pantryItem("  TOMATOES ", 3),
                pantryItem("Pasta", 5)
        ));
        recipeRepository.saveAllAndFlush(List.of(
                recipeWithIngredients("Tomato Pasta", "Tomatoes", "Pasta", "Basil"),
                recipeWithIngredients("Tomato Toast", "Tomatoes", "Bread"),
                recipeWithIngredients("Bean Soup", "Beans", "Water"),
                recipeWithIngredients("Empty Recipe")
        ));

        mockMvc.perform(get("/api/recipes/recommendations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Tomato Pasta"))
                .andExpect(jsonPath("$[0].totalIngredients").value(3))
                .andExpect(jsonPath("$[0].matchedIngredientCount").value(2))
                .andExpect(jsonPath("$[0].matchPercentage").value(66.7))
                .andExpect(jsonPath("$[0].matchedIngredients[0]").value("Tomatoes"))
                .andExpect(jsonPath("$[0].matchedIngredients[1]").value("Pasta"))
                .andExpect(jsonPath("$[0].missingIngredients[0]").value("Basil"))
                .andExpect(jsonPath("$[1].name").value("Tomato Toast"))
                .andExpect(jsonPath("$[1].matchPercentage").value(50.0));
    }

    @Test
    void rejectsInvalidRecipe() throws Exception {
        mockMvc.perform(post("/api/recipes")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\",\"instructions\":\"\",\"servings\":0,\"ingredients\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").value("Name is required"))
                .andExpect(jsonPath("$.fieldErrors.instructions").value("Instructions are required"))
                .andExpect(jsonPath("$.fieldErrors.servings").value("Servings must be at least 1"))
                .andExpect(jsonPath("$.fieldErrors.ingredients").value("At least one ingredient is required"));
    }

    @Test
    void reportsNestedIngredientValidationErrors() throws Exception {
        mockMvc.perform(post("/api/recipes")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Soup\",\"instructions\":\"Simmer\",\"servings\":2,\"ingredients\":[{\"name\":\" \",\"quantity\":\"\"}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors['ingredients[0].name']").value("Ingredient name is required"))
                .andExpect(jsonPath("$.fieldErrors['ingredients[0].quantity']").value("Ingredient quantity is required"));
    }

    @Test
    void deletesRecipeAndReturnsNotFoundForMissingRecipe() throws Exception {
        mockMvc.perform(post("/api/recipes")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Soup\",\"instructions\":\"Simmer ingredients\",\"servings\":4,\"ingredients\":[{\"name\":\"Water\",\"quantity\":\"1 liter\"}]}"))
                .andExpect(status().isCreated());

        Long recipeId = recipeRepository.findAll().get(0).getId();
        mockMvc.perform(delete("/api/recipes/" + recipeId)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/recipes/999999")).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/recipes/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Recipe not found: 999999"));
    }

    private PantryItem pantryItem(String name, int daysUntilExpiration) {
        PantryItem item = new PantryItem();
        item.setOwner(owner);
        item.setName(name);
        item.setQuantity(1);
        item.setUnit("count");
        item.setExpirationDate(LocalDate.now().plusDays(daysUntilExpiration));
        return item;
    }

    private Recipe recipe(String name, String ingredientName) {
        return recipeWithIngredients(name, ingredientName);
    }

    private Recipe recipeWithIngredients(String name, String... ingredientNames) {
        Recipe recipe = new Recipe();
        recipe.setOwner(owner);
        recipe.setName(name);
        recipe.setInstructions("Prepare " + name);
        recipe.setServings(2);
        for (String ingredientName : ingredientNames) {
            Ingredient ingredient = new Ingredient();
            ingredient.setName(ingredientName);
            ingredient.setQuantity("1 cup");
            recipe.addIngredient(ingredient);
        }
        return recipe;
    }
}
