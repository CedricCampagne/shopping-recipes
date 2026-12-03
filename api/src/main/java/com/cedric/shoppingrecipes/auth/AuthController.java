package com.cedric.shoppingrecipes.auth;

import com.cedric.shoppingrecipes.auth.dto.LoginResult;

import com.cedric.shoppingrecipes.user.dto.UserResponse;
import com.cedric.shoppingrecipes.user.dto.UserLoginRequest;
import com.cedric.shoppingrecipes.user.dto.UserRegisterRequest;

import jakarta.servlet.http.HttpServletResponse;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;
    private final AuthCookieFactory authCookieFactory;

    @PostMapping("/register")
    public UserResponse register(@Valid @RequestBody UserRegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public ResponseEntity<UserResponse> login(
            @Valid @RequestBody UserLoginRequest request,
            HttpServletResponse response
    ) {
        LoginResult result = authService.login(request);

        response.addHeader(
                HttpHeaders.SET_COOKIE,
                authCookieFactory.create(result.token()).toString()
        );

        return  ResponseEntity.ok(result.user());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout (HttpServletResponse response){
        response.addHeader(
                HttpHeaders.SET_COOKIE,
                authCookieFactory.clear().toString()
        );

        return ResponseEntity.ok().build();
    }

    @GetMapping("/me")
    public UserResponse me (
            Authentication authentication
    ) {
        return authService.getCurrentUser(authentication);
    }
}