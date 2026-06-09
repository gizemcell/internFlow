package tr.edu.hacettepe.internflow.service;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tr.edu.hacettepe.internflow.entity.Student;
import tr.edu.hacettepe.internflow.entity.base.User;
import tr.edu.hacettepe.internflow.entity.enums.UserRole;

import java.lang.reflect.Field;
import java.util.Date;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link JwtService}.
 * These tests do NOT require a running Spring context or database.
 */
class JwtServiceTest {

    private JwtService jwtService;

    // Concrete User subclass for testing (Student is a concrete entity)
    private Student testUser;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();

        testUser = new Student();
        // Use reflection to set the fields defined on the abstract User
        setField(testUser, "id", UUID.randomUUID());
        setField(testUser, "email", "student@hacettepe.edu.tr");
        setField(testUser, "password", "secret");
        setField(testUser, "firstName", "Ali");
        setField(testUser, "lastName", "Yilmaz");
        setField(testUser, "role", UserRole.STUDENT);
        testUser.setStudentNumber(21011001L);
    }

    // ─── Token Generation ───────────────────────────────────────────────────────

    @Test
    @DisplayName("generateToken returns a non-null, non-blank JWT string")
    void generateToken_returnsNonBlankString() {
        String token = jwtService.generateToken(testUser);
        assertNotNull(token);
        assertFalse(token.isBlank());
    }

    @Test
    @DisplayName("generateToken produces a token with 3 JWT parts (header.payload.signature)")
    void generateToken_hasThreeJwtParts() {
        String token = jwtService.generateToken(testUser);
        String[] parts = token.split("\\.");
        assertEquals(3, parts.length, "JWT must have header.payload.signature format");
    }

    // ─── Claim Extraction ───────────────────────────────────────────────────────

    @Test
    @DisplayName("extractEmail returns the user's email")
    void extractEmail_returnsCorrectEmail() {
        String token = jwtService.generateToken(testUser);
        assertEquals("student@hacettepe.edu.tr", jwtService.extractEmail(token));
    }

    @Test
    @DisplayName("extractAllClaims contains correct role claim")
    void extractAllClaims_containsRoleClaim() {
        String token = jwtService.generateToken(testUser);
        Claims claims = jwtService.extractAllClaims(token);
        assertEquals("STUDENT", claims.get("role", String.class));
    }

    @Test
    @DisplayName("extractAllClaims contains userId claim")
    void extractAllClaims_containsUserIdClaim() {
        String token = jwtService.generateToken(testUser);
        Claims claims = jwtService.extractAllClaims(token);
        String userId = claims.get("userId", String.class);
        assertNotNull(userId);
        // Must be parseable as UUID
        assertDoesNotThrow(() -> UUID.fromString(userId));
    }

    @Test
    @DisplayName("extractAllClaims has a future expiration date")
    void extractAllClaims_hasValidExpiration() {
        String token = jwtService.generateToken(testUser);
        Claims claims = jwtService.extractAllClaims(token);
        assertTrue(claims.getExpiration().after(new Date()),
                "Token expiration should be in the future");
    }

    // ─── Token Validity ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("isTokenValid returns true for a freshly generated token")
    void isTokenValid_trueForFreshToken() {
        String token = jwtService.generateToken(testUser);
        assertTrue(jwtService.isTokenValid(token));
    }

    @Test
    @DisplayName("isTokenValid returns false for a completely garbage string")
    void isTokenValid_falseForGarbageToken() {
        assertFalse(jwtService.isTokenValid("this.is.not.a.jwt"));
    }

    @Test
    @DisplayName("isTokenValid returns false for an empty string")
    void isTokenValid_falseForEmptyString() {
        assertFalse(jwtService.isTokenValid(""));
    }

    @Test
    @DisplayName("isTokenValid returns false for a token with a tampered signature")
    void isTokenValid_falseForTamperedSignature() {
        String token = jwtService.generateToken(testUser);
        // Replace the last character of the signature to simulate tampering
        String tampered = token.substring(0, token.length() - 1)
                + (token.charAt(token.length() - 1) == 'A' ? 'B' : 'A');
        assertFalse(jwtService.isTokenValid(tampered));
    }

    @Test
    @DisplayName("isTokenValid returns false for a token with a tampered payload (manually modified claim)")
    void isTokenValid_falseForTamperedPayload() {
        String token = jwtService.generateToken(testUser);
        String[] parts = token.split("\\.");
        // Mangle the payload (middle part) by appending extra chars
        String mangledToken = parts[0] + "." + parts[1] + "X" + "." + parts[2];
        assertFalse(jwtService.isTokenValid(mangledToken));
    }

    // ─── Token Expiry ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("password is NOT included in token claims")
    void generateToken_doesNotExposePassword() {
        String token = jwtService.generateToken(testUser);
        Claims claims = jwtService.extractAllClaims(token);
        // The claims map must not contain a key named "password"
        assertFalse(claims.containsKey("password"),
                "JWT claims must not expose the user's password");
    }

    // ─── Role Isolation ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("Tokens for different roles carry the correct role claim")
    void generateToken_differentRolesHaveCorrectClaims() {
        // Build a Coordinator user
        Student coordinatorUser = new Student();
        setField(coordinatorUser, "id", UUID.randomUUID());
        setField(coordinatorUser, "email", "coord@hacettepe.edu.tr");
        setField(coordinatorUser, "password", "pass");
        setField(coordinatorUser, "firstName", "Mehmet");
        setField(coordinatorUser, "lastName", "Demir");
        setField(coordinatorUser, "role", UserRole.COORDINATOR);
        coordinatorUser.setStudentNumber(99999L);

        String studentToken = jwtService.generateToken(testUser);
        String coordToken   = jwtService.generateToken(coordinatorUser);

        assertEquals("STUDENT",     jwtService.extractAllClaims(studentToken).get("role"));
        assertEquals("COORDINATOR", jwtService.extractAllClaims(coordToken).get("role"));
    }

    // ─── Helpers ────────────────────────────────────────────────────────────────

    /**
     * Reflectively sets a field declared on a superclass.
     */
    private void setField(Object target, String fieldName, Object value) {
        Class<?> clazz = target.getClass();
        while (clazz != null) {
            try {
                Field f = clazz.getDeclaredField(fieldName);
                f.setAccessible(true);
                f.set(target, value);
                return;
            } catch (NoSuchFieldException e) {
                clazz = clazz.getSuperclass();
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }
        throw new RuntimeException("Field not found: " + fieldName);
    }
}
