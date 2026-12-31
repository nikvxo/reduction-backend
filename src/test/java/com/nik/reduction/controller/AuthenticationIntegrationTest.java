package com.nik.reduction.controller;

import com.nik.reduction.model.PantryItem;
import com.nik.reduction.model.Recipe;
import com.nik.reduction.repository.PantryRepository;
import com.nik.reduction.repository.RecipeRepository;
import com.nik.reduction.repository.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthenticationIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private PantryRepository pantryRepository;
    @Autowired private RecipeRepository recipeRepository;
    @Autowired private UserAccountRepository userRepository;

    @BeforeEach
    void seedLegacyData() {
        recipeRepository.deleteAll();
        pantryRepository.deleteAll();
        userRepository.deleteAll();

        PantryItem item = new PantryItem();
        item.setName("Legacy beans");
        item.setQuantity(2);
        item.setUnit("cans");
        item.setExpirationDate(LocalDate.now().plusDays(5));
        pantryRepository.save(item);

        Recipe recipe = new Recipe();
        recipe.setName("Legacy soup");
        recipe.setInstructions("Cook the beans");
        recipe.setServings(2);
        recipeRepository.save(recipe);
    }

    @Test
    void requiresAuthenticationAndFirstAccountClaimsLegacyData() throws Exception {
        mockMvc.perform(get("/api/pantry")).andExpect(status().isUnauthorized());

        String firstToken = register("first@example.com");
        mockMvc.perform(get("/api/pantry").header("Authorization", bearer(firstToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Legacy beans"));
        mockMvc.perform(get("/api/recipes").header("Authorization", bearer(firstToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Legacy soup"));

        String secondToken = register("second@example.com");
        Long pantryId = pantryRepository.findAll().get(0).getId();
        Long recipeId = recipeRepository.findAll().get(0).getId();
        mockMvc.perform(get("/api/pantry").header("Authorization", bearer(secondToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(get("/api/recipes").header("Authorization", bearer(secondToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(get("/api/pantry/" + pantryId).header("Authorization", bearer(secondToken)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/recipes/" + recipeId).header("Authorization", bearer(secondToken)))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/recipes/" + recipeId)
                        .header("Authorization", bearer(secondToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Unauthorized update\",\"instructions\":\"Updated instructions\",\"servings\":2,\"ingredients\":[{\"name\":\"Water\",\"quantity\":\"1 cup\"}]}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void normalizesEmailAndRejectsDuplicateOrInvalidCredentials() throws Exception {
        String token = register("User@Example.com");
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@example.com\",\"password\":\"test-password\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"USER@example.com\",\"password\":\"test-password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"));

        mockMvc.perform(get("/api/pantry").header("Authorization", bearer(token)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@example.com\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
    }

    private String register(String email) throws Exception {
        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"test-password\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn().getResponse().getContentAsString();
        return com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
                .readTree(response).get("accessToken").asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
