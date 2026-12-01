package com.cedric.shoppingrecipes.auth.service;

import com.cedric.shoppingrecipes.auth.JwtAuthFilter;
import com.cedric.shoppingrecipes.auth.JwtService;
import com.cedric.shoppingrecipes.user.entity.User;
import com.cedric.shoppingrecipes.user.service.UserDetailsServiceImpl;
import io.jsonwebtoken.MalformedJwtException;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthFilterTest {

    // Clés factices, réservées aux tests (HS256 exige au moins 32 octets)
    private static final String SECRET = "cle-de-test-uniquement-0123456789-abcdefghij";
    private static final String OTHER_SECRET = "autre-cle-de-test-0123456789-zyxwvutsrq";
    private static final long ONE_HOUR = 3_600_000L;

    @Mock private JwtService mockedJwtService;
    @Mock private UserDetailsServiceImpl userDetailsService;

    private JwtService realJwtService;
    private JwtAuthFilter filterWithMockedJwt;
    private JwtAuthFilter filterWithRealJwt;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();

        realJwtService = serviceWith(SECRET, ONE_HOUR);
        filterWithMockedJwt = new JwtAuthFilter(mockedJwtService, userDetailsService);
        filterWithRealJwt = new JwtAuthFilter(realJwtService, userDetailsService);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // ---------- JwtService simulé : réaction du filtre aux exceptions ----------

    @Test
    void shouldContinueWithoutAuthenticationWhenTokenIsMalformed() throws Exception {
        when(mockedJwtService.extractUsername("bidon"))
                .thenThrow(new MalformedJwtException("token invalide"));

        MockFilterChain chain = runFilter(filterWithMockedJwt, requestWithToken("access_token", "bidon"));

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void shouldContinueWithoutAuthenticationWhenUserNoLongerExists() throws Exception {
        when(mockedJwtService.extractUsername("token-valide"))
                .thenReturn("supprime@example.com");
        when(userDetailsService.loadUserByUsername("supprime@example.com"))
                .thenThrow(new UsernameNotFoundException("supprime@example.com"));

        MockFilterChain chain = runFilter(filterWithMockedJwt, requestWithToken("access_token", "token-valide"));

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(chain.getRequest()).isNotNull();
    }

    // ---------- Vrai JwtService : de vrais jetons dans de vrais cookies ----------

    @Test
    void shouldAuthenticateTheUserWhenTheCookieHoldsAValidToken() throws Exception {
        String token = realJwtService.generateToken(user());
        when(userDetailsService.loadUserByUsername("cedric@test.com"))
                .thenReturn(userDetails("cedric@test.com"));

        MockFilterChain chain = runFilter(filterWithRealJwt, requestWithToken("access_token", token));

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotNull();
        assertThat(authentication.getName()).isEqualTo("cedric@test.com");
        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void shouldStayAnonymousWhenThereIsNoCookie() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServletPath("/auth/me");

        MockFilterChain chain = runFilter(filterWithRealJwt, request);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(chain.getRequest()).isNotNull();
        verifyNoInteractions(userDetailsService);
    }

    @Test
    void shouldIgnoreAValidTokenStoredUnderAnotherCookieName() throws Exception {
        String token = realJwtService.generateToken(user());

        MockFilterChain chain = runFilter(filterWithRealJwt, requestWithToken("token", token));

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(chain.getRequest()).isNotNull();
        verifyNoInteractions(userDetailsService);
    }

    @Test
    void shouldStayAnonymousWhenTheTokenIsExpired() throws Exception {
        String expired = serviceWith(SECRET, -1000L).generateToken(user());

        MockFilterChain chain = runFilter(filterWithRealJwt, requestWithToken("access_token", expired));

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(chain.getRequest()).isNotNull();
        verifyNoInteractions(userDetailsService);
    }

    @Test
    void shouldStayAnonymousWhenTheTokenIsSignedWithAnotherKey() throws Exception {
        String forged = serviceWith(OTHER_SECRET, ONE_HOUR).generateToken(user());

        MockFilterChain chain = runFilter(filterWithRealJwt, requestWithToken("access_token", forged));

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(chain.getRequest()).isNotNull();
        verifyNoInteractions(userDetailsService);
    }

    @Test
    void shouldSkipTheFilterOnTheLoginRoute() throws Exception {
        String token = realJwtService.generateToken(user());
        MockHttpServletRequest request = requestWithToken("access_token", token);
        request.setServletPath("/auth/login");

        MockFilterChain chain = runFilter(filterWithRealJwt, request);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(chain.getRequest()).isNotNull();
        verifyNoInteractions(userDetailsService);
    }

    // ---------- outils du test ----------

    private MockFilterChain runFilter(JwtAuthFilter filter, MockHttpServletRequest request) throws Exception {
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request, new MockHttpServletResponse(), chain);
        return chain;
    }

    private MockHttpServletRequest requestWithToken(String cookieName, String token) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServletPath("/auth/me");
        request.setCookies(new Cookie(cookieName, token));
        return request;
    }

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