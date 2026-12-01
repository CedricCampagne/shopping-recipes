package com.cedric.shoppingrecipes.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class AuthCookieFactory {

    public static final String ACCESS_TOKEN_COOKIE = "access_token";

    private final boolean secure;
    private final String sameSite;
    private final Duration maxAge;

    public AuthCookieFactory(
            @Value("${app.auth.cookie.secure}") boolean secure,
            @Value("${app.auth.cookie.same-site}") String sameSite,
            @Value("${spring.security.jwt.expiration}") long jwtExpirationMs
    ) {
        this.secure = secure;
        this.sameSite = sameSite;
        this.maxAge = Duration.ofMillis(jwtExpirationMs);
    }

    public ResponseCookie create(String token) {
        return baseCookie(token).maxAge(maxAge).build();
    }

    public ResponseCookie clear() {
        return baseCookie("").maxAge(Duration.ZERO).build();
    }

    // Les deux cookies partagent exactement les mêmes attributs :
    // sinon le navigateur ne reconnaît pas le cookie d'expiration et ne supprime rien
    private ResponseCookie.ResponseCookieBuilder baseCookie(String value) {
        return ResponseCookie
                .from(ACCESS_TOKEN_COOKIE, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite(sameSite)
                .path("/");
    }
}