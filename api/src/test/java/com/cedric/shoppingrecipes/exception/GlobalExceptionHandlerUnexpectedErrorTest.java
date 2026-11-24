package com.cedric.shoppingrecipes.exception;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerUnexpectedErrorTest {

    @RestController
    static class TestController {

        @GetMapping("/boom")
        String boom() {
            throw new IllegalStateException("détail interne secret");
        }

        @GetMapping("/param")
        String param(@RequestParam String q) {
            return q;
        }

        @GetMapping("/conflict")
        String conflict() {
            throw new DataIntegrityViolationException("ERREUR: contrainte uq_users_email_lower");
        }
    }

    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new TestController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void shouldReturn500WithoutLeakingDetails_whenUnexpectedExceptionOccurs() throws Exception {
        mockMvc.perform(get("/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Une erreur interne est survenue"))
                .andExpect(content().string(not(containsString("secret"))));
    }

    @Test
    void shouldKeepClientErrorStatus_whenSpringRaisesAClientError() throws Exception {
        mockMvc.perform(get("/param"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Requête invalide"));
    }

    @Test
    void shouldReturn409WithoutLeakingDetails_whenDatabaseConstraintIsViolated() throws Exception {
        mockMvc.perform(get("/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Cette opération entre en conflit avec des données existantes"))
                .andExpect(content().string(not(containsString("uq_users"))));
    }
}