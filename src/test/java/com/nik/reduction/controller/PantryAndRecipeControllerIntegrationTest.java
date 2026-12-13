package com.nik.reduction.controller;

import com.nik.reduction.repository.PantryRepository;
import com.nik.reduction.repository.RecipeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
class PantryAndRecipeControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private PantryRepository pantryRepository;
    @Autowired private RecipeRepository recipeRepository;

    @BeforeEach
    void cleanDatabase() {
        recipeRepository.deleteAll();
        pantryRepository.deleteAll();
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
}
