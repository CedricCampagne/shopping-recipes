package com.cedric.shoppingrecipes.auth.service;

import com.cedric.shoppingrecipes.auth.JwtService;
import com.cedric.shoppingrecipes.user.entity.User;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.security.WeakKeyException;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    // Clés factices, réservées aux tests (HS256 exige au moins 32 octets)
    private static final String SECRET = "cle-de-test-uniquement-0123456789-abcdefghij";
    private static final String OTHER_SECRET = "autre-cle-de-test-0123456789-zyxwvutsrq";
    private static final long ONE_HOUR = 3_600_000L;

    @Test
    void shouldGenerateATokenThatCarriesTheUserIdentity() {
        JwtService service = serviceWith(SECRET, ONE_HOUR);

        String token = service.generateToken(user());

        assertThat(service.extractUsername(token)).isEqualTo("cedric@test.com");
        assertThat(service.extractUserId(token)).isEqualTo(42L);
        assertThat(service.extractUserPseudo(token)).isEqualTo("cedric");
    }

    @Test
    void shouldAcceptATokenForTheSameUser() {
        JwtService service = serviceWith(SECRET, ONE_HOUR);
        String token = service.generateToken(user());

        assertThat(service.isTokenValid(token, userDetails("cedric@test.com"))).isTrue();
    }

    @Test
    void shouldRejectATokenPresentedForAnotherUser() {
        JwtService service = serviceWith(SECRET, ONE_HOUR);
        String token = service.generateToken(user());

        assertThat(service.isTokenValid(token, userDetails("autre@test.com"))).isFalse();
    }

    @Test
    void shouldRefuseAnExpiredToken() {
        // Durée négative : le jeton est déjà expiré au moment où il est créé
        JwtService service = serviceWith(SECRET, -1000L);
        String token = service.generateToken(user());

        assertThatThrownBy(() -> service.extractUsername(token))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void shouldRefuseATokenSignedWithAnotherKey() {
        String forged = serviceWith(OTHER_SECRET, ONE_HOUR).generateToken(user());
        JwtService verifier = serviceWith(SECRET, ONE_HOUR);

        assertThatThrownBy(() -> verifier.extractUsername(forged))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void shouldRefuseAMalformedToken() {
        JwtService service = serviceWith(SECRET, ONE_HOUR);

        assertThatThrownBy(() -> service.extractUsername("ceci-n-est-pas-un-jwt"))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void shouldRefuseASecretTooShortForHs256() {
        JwtService service = serviceWith("trop-court", ONE_HOUR);

        assertThatThrownBy(() -> service.generateToken(user()))
                .isInstanceOf(WeakKeyException.class);
    }

    // ---- outils du test ----

    private JwtService serviceWith(String secret, long expirationMs) {
        JwtService service = new JwtService();
        ReflectionTestUtils.setField(service, "secretKey", secret);
        ReflectionTestUtils.setField(service, "jwtExpiration", expirationMs);
        return service;
    }

    private User user() {
        User user = new User();
        user.setId(42L);
        user.setUsername("cedric");
        user.setEmail("cedric@test.com");
        return user;
    }

    private UserDetails userDetails(String email) {
        return org.springframework.security.core.userdetails.User
                .withUsername(email)
                .password("inutilisé")
                .authorities(List.of())
                .build();
    }
}