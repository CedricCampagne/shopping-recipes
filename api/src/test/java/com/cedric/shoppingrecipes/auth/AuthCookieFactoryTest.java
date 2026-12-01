package com.cedric.shoppingrecipes.auth;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class AuthCookieFactoryTest {

    private final AuthCookieFactory factory = new AuthCookieFactory();

    @Test
    void shouldCreateAnHttpOnlyAccessTokenCookie() {
        ResponseCookie cookie = factory.create("jwt-token");

        assertThat(cookie.getName()).isEqualTo("access_token");
        assertThat(cookie.getValue()).isEqualTo("jwt-token");
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getPath()).isEqualTo("/");
    }

    @Test
    void shouldClearTheSameCookieItCreated() {
        ResponseCookie created = factory.create("jwt-token");
        ResponseCookie cleared = factory.clear();

        assertThat(cleared.getName()).isEqualTo(created.getName());
        assertThat(cleared.getPath()).isEqualTo(created.getPath());
        assertThat(cleared.isHttpOnly()).isEqualTo(created.isHttpOnly());
        assertThat(cleared.getValue()).isEmpty();
        assertThat(cleared.getMaxAge()).isEqualTo(Duration.ZERO);
    }
}