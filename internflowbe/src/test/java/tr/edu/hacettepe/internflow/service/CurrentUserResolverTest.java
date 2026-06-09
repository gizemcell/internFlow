package tr.edu.hacettepe.internflow.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import tr.edu.hacettepe.internflow.entity.Student;
import tr.edu.hacettepe.internflow.entity.enums.UserRole;
import tr.edu.hacettepe.internflow.repository.UserRepository;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CurrentUserResolverTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CurrentUserResolver currentUserResolver;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void resolveFromSecurityContext_usesEmailPrincipalWhenNotUuid() {
        UUID studentId = UUID.randomUUID();
        Student student = new Student();
        student.setId(studentId);
        student.setEmail("student@hacettepe.edu.tr");
        student.setRole(UserRole.STUDENT);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(student.getEmail(), null)
        );

        when(userRepository.findByEmail(student.getEmail())).thenReturn(Optional.of(student));

        UUID resolved = currentUserResolver.resolveFromSecurityContext();

        assertEquals(studentId, resolved);
    }

    @Test
    void resolveFromSecurityContext_usesUuidPrincipalWhenValid() {
        UUID studentId = UUID.randomUUID();

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(studentId.toString(), null)
        );

        UUID resolved = currentUserResolver.resolveFromSecurityContext();

        assertEquals(studentId, resolved);
    }

    @Test
    void resolveFromSecurityContext_throwsWhenEmailNotFound() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("missing@hacettepe.edu.tr", null)
        );

        when(userRepository.findByEmail("missing@hacettepe.edu.tr")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> currentUserResolver.resolveFromSecurityContext());
    }
}
