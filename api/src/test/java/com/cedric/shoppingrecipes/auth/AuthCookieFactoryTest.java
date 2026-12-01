package com.cedric.shoppingrecipes.auth;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class AuthCookieFactoryTest {

    private static final long ONE_HOUR_MS = 3_600_000L;

    private final AuthCookieFactory factory = new AuthCookieFactory(true, "Lax", ONE_HOUR_MS);

    @Test
    void shouldCreateAHardenedAccessTokenCookie() {
        ResponseCookie cookie = factory.create("jwt-token");

        assertThat(cookie.getName()).isEqualTo("access_token");
        assertThat(cookie.getValue()).isEqualTo("jwt-token");
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.isSecure()).isTrue();
        assertThat(cookie.getSameSite()).isEqualTo("Lax");
        assertThat(cookie.getPath()).isEqualTo("/");
        assertThat(cookie.getMaxAge()).isEqualTo(Duration.ofHours(1));
    }

    @Test
    void shouldNotMarkTheCookieSecureWhenConfiguredSo() {
        AuthCookieFactory localFactory = new AuthCookieFactory(false, "Lax", ONE_HOUR_MS);

        assertThat(localFactory.create("jwt-token").isSecure()).isFalse();
        assertThat(localFactory.clear().isSecure()).isFalse();
    }

    @Test
    void shouldClearTheCookieWithTheSameAttributesItWasCreatedWith() {
        ResponseCookie created = factory.create("jwt-token");
        ResponseCookie cleared = factory.clear();

        assertThat(cleared.getName()).isEqualTo(created.getName());
        assertThat(cleared.getPath()).isEqualTo(created.getPath());
        assertThat(cleared.isHttpOnly()).isEqualTo(created.isHttpOnly());
        assertThat(cleared.isSecure()).isEqualTo(created.isSecure());
        assertThat(cleared.getSameSite()).isEqualTo(created.getSameSite());
        assertThat(cleared.getValue()).isEmpty();
        assertThat(cleared.getMaxAge()).isEqualTo(Duration.ZERO);
    }
}