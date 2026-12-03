package com.cedric.shoppingrecipes.exception;

import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.cedric.shoppingrecipes.ingredient.controller.IngredientController;
import com.cedric.shoppingrecipes.ingredient.service.IngredientService;
import org.springframework.web.servlet.resource.NoResourceFoundException;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        IngredientController controller = new IngredientController(mock(IngredientService.class));
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldReturnErrorResponseWhenJsonIsMalformed() throws Exception {
        mockMvc.perform(post("/ingredients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Le corps de la requête est invalide ou illisible"))
                .andExpect(jsonPath("$.resourceId").doesNotExist());
    }

    @Test
    void shouldReturnErrorResponseWhenEnumValueIsUnknown() throws Exception {
        mockMvc.perform(post("/ingredients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"unit\":\"banane\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Le corps de la requête est invalide ou illisible"));
    }

    @Test
    void shouldReturnErrorResponseWhenValidationFails() throws Exception {
        mockMvc.perform(post("/ingredients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"unit\":\"g\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void shouldReturnErrorResponseWhenPathVariableHasWrongType() throws Exception {
        mockMvc.perform(get("/ingredients/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("La valeur du paramètre « id » est invalide"));
    }

    @Test
    void shouldReturnErrorResponseWhenMethodIsNotAllowed() throws Exception {
        mockMvc.perform(patch("/ingredients/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.message").value("Méthode HTTP non autorisée pour cette route"));
    }

    @Test
    void shouldReturnErrorResponseWhenContentTypeIsNotSupported() throws Exception {
        mockMvc.perform(post("/ingredients")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("x"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415))
                .andExpect(jsonPath("$.message").value("Type de contenu non supporté : application/json attendu"));
    }

    @Test
    void shouldReturnErrorResponseWhenResourceIsNotFound() {
        ResponseEntity<ErrorResponse> response = new GlobalExceptionHandler()
                .handleNoResourceFound(new NoResourceFoundException(HttpMethod.GET, "route-inconnue"));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(404, response.getBody().status());
    }






}