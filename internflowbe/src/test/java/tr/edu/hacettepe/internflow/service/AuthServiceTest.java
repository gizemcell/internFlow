package tr.edu.hacettepe.internflow.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tr.edu.hacettepe.internflow.dto.LoginRequestDTO;
import tr.edu.hacettepe.internflow.dto.LoginResponseDTO;
import tr.edu.hacettepe.internflow.entity.Student;
import tr.edu.hacettepe.internflow.entity.Supervisor;
import tr.edu.hacettepe.internflow.entity.base.User;
import tr.edu.hacettepe.internflow.entity.enums.UserRole;
import tr.edu.hacettepe.internflow.repository.SupervisorRepository;
import tr.edu.hacettepe.internflow.repository.UserRepository;

import java.lang.reflect.Field;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link AuthService}.
 *
 * ⚠️  KNOWN ISSUE documented here:
 *  Passwords are stored and compared in plain-text (user.getPassword().equals(request.getPassword())).
 *  The code itself has a comment noting this must be replaced with PasswordEncoder.
 *  Until then, the tests verify the CURRENT behaviour.
 *
 * ⚠️  KNOWN ISSUE documented here (Secret Key):
 *  JwtService uses Keys.secretKeyFor(SignatureAlgorithm.HS256) which generates a new
 *  random key on every JVM start.  This means tokens issued before a restart are
 *  immediately invalid after restart.  A fixed secret from application.properties
 *  should be used in production.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private SupervisorRepository supervisorRepository;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private Student validStudent;
    private final String STUDENT_EMAIL    = "student@hacettepe.edu.tr";
    private final String STUDENT_PASSWORD = "correctPassword";
    private final String FAKE_JWT         = "header.payload.signature";

    @BeforeEach
    void setUp() {
        validStudent = new Student();
        setField(validStudent, "id",        UUID.randomUUID());
        setField(validStudent, "email",     STUDENT_EMAIL);
        setField(validStudent, "password",  STUDENT_PASSWORD);
        setField(validStudent, "firstName", "Ali");
        setField(validStudent, "lastName",  "Yilmaz");
        setField(validStudent, "role",      UserRole.STUDENT);
        validStudent.setStudentNumber(21011001L);
    }

    // ─── Happy-path login ────────────────────────────────────────────────────────

    @Test
    @DisplayName("Successful login returns non-null response with token")
    void login_validCredentials_returnsResponseWithToken() {
        when(userRepository.findByEmail(STUDENT_EMAIL)).thenReturn(Optional.of(validStudent));
        when(jwtService.generateToken(validStudent)).thenReturn(FAKE_JWT);

        LoginResponseDTO response = authService.login(new LoginRequestDTO(STUDENT_EMAIL, STUDENT_PASSWORD));

        assertNotNull(response);
        assertEquals(FAKE_JWT, response.getToken());
        assertEquals(STUDENT_EMAIL, response.getEmail());
        assertEquals("Ali Yilmaz", response.getFullName());
        assertEquals("STUDENT", response.getRole());
        assertEquals(21011001L, response.getStudentId());
    }

    @Test
    @DisplayName("Successful login does NOT expose the password in the response")
    void login_validCredentials_doesNotExposePassword() {
        when(userRepository.findByEmail(STUDENT_EMAIL)).thenReturn(Optional.of(validStudent));
        when(jwtService.generateToken(any())).thenReturn(FAKE_JWT);

        LoginResponseDTO response = authService.login(new LoginRequestDTO(STUDENT_EMAIL, STUDENT_PASSWORD));

        // LoginResponseDTO must not have a "password" field at all, or it must be null/absent
        // We verify via reflection that the DTO does not contain any field named "password"
        boolean hasPasswordField = false;
        for (Field f : response.getClass().getDeclaredFields()) {
            if (f.getName().equalsIgnoreCase("password")) {
                hasPasswordField = true;
                f.setAccessible(true);
                try {
                    assertNull(f.get(response), "password field in LoginResponseDTO must be null");
                } catch (IllegalAccessException e) {
                    fail("Could not access password field: " + e.getMessage());
                }
            }
        }
        // If there IS no password field at all, the test passes trivially (which is good)
        if (hasPasswordField) {
            // already verified above it is null
        }
    }

    // ─── Wrong password ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("Wrong password throws RuntimeException with generic message")
    void login_wrongPassword_throwsRuntimeException() {
        when(userRepository.findByEmail(STUDENT_EMAIL)).thenReturn(Optional.of(validStudent));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> authService.login(new LoginRequestDTO(STUDENT_EMAIL, "wrongPassword")));

        assertNotNull(ex.getMessage());
        // The error message must NOT expose the real password or the stored hash
        assertFalse(ex.getMessage().contains(STUDENT_PASSWORD),
                "Error message must not reveal the real password");
    }

    @Test
    @DisplayName("Wrong password error message is generic (does not distinguish 'bad email' from 'bad password')")
    void login_wrongPassword_genericErrorMessage() {
        when(userRepository.findByEmail(STUDENT_EMAIL)).thenReturn(Optional.of(validStudent));
        RuntimeException wrongPass = assertThrows(RuntimeException.class,
                () -> authService.login(new LoginRequestDTO(STUDENT_EMAIL, "wrongPassword")));

        when(userRepository.findByEmail("nobody@x.com")).thenReturn(Optional.empty());
        RuntimeException notFound = assertThrows(RuntimeException.class,
                () -> authService.login(new LoginRequestDTO("nobody@x.com", "anyPass")));

        // Both messages should be the same generic text (prevents user enumeration)
        assertEquals(wrongPass.getMessage(), notFound.getMessage(),
                "Error messages for wrong-password vs non-existing user should be identical to prevent user enumeration");
    }

    // ─── Non-existing user ───────────────────────────────────────────────────────

    @Test
    @DisplayName("Non-existing email throws RuntimeException")
    void login_nonExistingEmail_throwsRuntimeException() {
        when(userRepository.findByEmail("ghost@hacettepe.edu.tr")).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class,
                () -> authService.login(new LoginRequestDTO("ghost@hacettepe.edu.tr", "pass")));
    }

    @Test
    @DisplayName("Non-existing user: jwtService.generateToken is never called")
    void login_nonExistingEmail_tokenNeverGenerated() {
        when(userRepository.findByEmail("ghost@hacettepe.edu.tr")).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class,
                () -> authService.login(new LoginRequestDTO("ghost@hacettepe.edu.tr", "pass")));

        verify(jwtService, never()).generateToken(any());
    }

    // ─── Supervisor login rejection ──────────────────────────────────────────────

    @Test
    @DisplayName("Supervisor login via /login endpoint is rejected with meaningful message")
    void login_supervisorUser_throwsRuntimeException() {
        Supervisor supervisor = new Supervisor();
        setField(supervisor, "id",        UUID.randomUUID());
        setField(supervisor, "email",     "sup@company.com");
        setField(supervisor, "password",  "pass");
        setField(supervisor, "firstName", "Jane");
        setField(supervisor, "lastName",  "Doe");
        setField(supervisor, "role",      UserRole.SUPERVISOR);

        when(userRepository.findByEmail("sup@company.com")).thenReturn(Optional.of(supervisor));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> authService.login(new LoginRequestDTO("sup@company.com", "pass")));

        assertTrue(ex.getMessage().toLowerCase().contains("magic"),
                "Supervisor rejection message should guide them to use the Magic Link flow");
    }

    // ─── jwtService.generateToken is called exactly once on success ──────────────

    @Test
    @DisplayName("generateToken is called exactly once on successful login")
    void login_success_generateTokenCalledOnce() {
        when(userRepository.findByEmail(STUDENT_EMAIL)).thenReturn(Optional.of(validStudent));
        when(jwtService.generateToken(validStudent)).thenReturn(FAKE_JWT);

        authService.login(new LoginRequestDTO(STUDENT_EMAIL, STUDENT_PASSWORD));

        verify(jwtService, times(1)).generateToken(validStudent);
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────────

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
