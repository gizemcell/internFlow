package tr.edu.hacettepe.internflow.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import tr.edu.hacettepe.internflow.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.impl.DefaultClaims;

import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link JwtAuthenticationFilter}.
 *
 * Tests that the filter correctly reads the Authorization header,
 * validates tokens, and sets / clears the SecurityContext.
 *
 * NOTE: These tests use Spring's MockHttpServletRequest/Response so they
 * do not require a running web server or database.
 */
@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private JwtAuthenticationFilter filter;

    // ─── No Authorization header ─────────────────────────────────────────────────

    @Test
    @DisplayName("Request with no Authorization header passes through (no auth set)")
    void noAuthHeader_passesThrough_noAuthSet() throws Exception {
        SecurityContextHolder.clearContext();

        MockHttpServletRequest request  = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain           = new MockFilterChain();

        filter.doFilterInternal(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication(),
                "No authentication should be set when Authorization header is absent");
        verifyNoInteractions(jwtService);
    }

    @Test
    @DisplayName("Request with Authorization header that does not start with 'Bearer ' passes through")
    void nonBearerAuthHeader_passesThrough() throws Exception {
        SecurityContextHolder.clearContext();

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Basic dXNlcjpwYXNz"); // Basic auth
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain           = new MockFilterChain();

        filter.doFilterInternal(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(jwtService);
    }

    // ─── Valid token ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Valid Bearer token sets authentication in SecurityContext")
    void validToken_setsAuthenticationInContext() throws Exception {
        SecurityContextHolder.clearContext();

        String fakeToken  = "valid.jwt.token";
        String userEmail  = "student@hacettepe.edu.tr";
        String role       = "STUDENT";

        // Build a minimal Claims object
        HashMap<String, Object> claimsMap = new HashMap<>();
        claimsMap.put("role", role);
        claimsMap.put("sub", userEmail);
        Claims claims = new DefaultClaims(claimsMap);

        when(jwtService.extractEmail(fakeToken)).thenReturn(userEmail);
        when(jwtService.isTokenValid(fakeToken)).thenReturn(true);
        when(jwtService.extractAllClaims(fakeToken)).thenReturn(claims);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + fakeToken);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain           = new MockFilterChain();

        filter.doFilterInternal(request, response, chain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth, "Authentication must be set for a valid token");
        assertEquals(userEmail, auth.getPrincipal());
        assertTrue(auth.getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("ROLE_STUDENT")),
                "Authority should be ROLE_STUDENT");
        SecurityContextHolder.clearContext();
    }

    // ─── Invalid / malformed token ────────────────────────────────────────────────

    @Test
    @DisplayName("Malformed token does not set authentication and clears context")
    void malformedToken_doesNotSetAuthentication() throws Exception {
        SecurityContextHolder.clearContext();

        String badToken = "not.a.valid.jwt";

        // Simulate JJWT throwing on parse
        when(jwtService.extractEmail(badToken)).thenThrow(new RuntimeException("Malformed JWT"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + badToken);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain           = new MockFilterChain();

        filter.doFilterInternal(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication(),
                "No authentication should be set for a malformed token");
    }

    @Test
    @DisplayName("Expired token (isTokenValid=false) does not set authentication")
    void expiredToken_doesNotSetAuthentication() throws Exception {
        SecurityContextHolder.clearContext();

        String expiredToken = "expired.jwt.token";
        String userEmail    = "student@hacettepe.edu.tr";

        when(jwtService.extractEmail(expiredToken)).thenReturn(userEmail);
        when(jwtService.isTokenValid(expiredToken)).thenReturn(false);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + expiredToken);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain           = new MockFilterChain();

        filter.doFilterInternal(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication(),
                "No authentication should be set for an expired token");
    }

    // ─── Filter always calls chain.doFilter ──────────────────────────────────────

    @Test
    @DisplayName("Filter always passes the request down the chain, even for bad tokens")
    void filter_alwaysCallsChain() throws Exception {
        SecurityContextHolder.clearContext();

        when(jwtService.extractEmail(anyString())).thenThrow(new RuntimeException("bad token"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer garbage");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain           = new MockFilterChain();

        // Must not throw, and chain must have been invoked
        assertDoesNotThrow(() -> filter.doFilterInternal(request, response, chain));
        assertNotNull(chain.getRequest(), "Filter chain must forward the request");
    }

    // ─── Role prefix ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Filter prefixes role with ROLE_ (Spring Security convention)")
    void validToken_roleIsPrefixedWithROLE_() throws Exception {
        SecurityContextHolder.clearContext();

        String fakeToken = "valid.jwt.token";
        HashMap<String, Object> claimsMap = new HashMap<>();
        claimsMap.put("role", "COORDINATOR");
        claimsMap.put("sub", "coord@hacettepe.edu.tr");
        Claims claims = new DefaultClaims(claimsMap);

        when(jwtService.extractEmail(fakeToken)).thenReturn("coord@hacettepe.edu.tr");
        when(jwtService.isTokenValid(fakeToken)).thenReturn(true);
        when(jwtService.extractAllClaims(fakeToken)).thenReturn(claims);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + fakeToken);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain           = new MockFilterChain();

        filter.doFilterInternal(request, response, chain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertTrue(
                auth.getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("ROLE_COORDINATOR")),
                "Role must be prefixed with ROLE_ for Spring Security to work correctly"
        );
        SecurityContextHolder.clearContext();
    }
}
