package com.cedric.shoppingrecipes.auth;

import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
public class AuthCookieFactory {

    public static final String ACCESS_TOKEN_COOKIE = "access_token";

    public ResponseCookie create(String token) {
        return ResponseCookie
                .from(ACCESS_TOKEN_COOKIE, token)
                .httpOnly(true)
                .path("/")
                .build();
    }

    public ResponseCookie clear() {
        return ResponseCookie
                .from(ACCESS_TOKEN_COOKIE, "")
                .httpOnly(true)
                .path("/")
                .maxAge(0)
                .build();
    }
}