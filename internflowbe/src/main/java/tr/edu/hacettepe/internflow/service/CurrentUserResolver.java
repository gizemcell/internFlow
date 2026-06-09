package tr.edu.hacettepe.internflow.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import tr.edu.hacettepe.internflow.entity.base.User;
import tr.edu.hacettepe.internflow.repository.UserRepository;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CurrentUserResolver {

    private final UserRepository userRepository;

    public UUID resolve(UUID requestParamUserId, String userIdHeader) {
        if (requestParamUserId != null) {
            return requestParamUserId;
        }

        if (userIdHeader != null && !userIdHeader.isBlank()) {
            return parseUuid(userIdHeader.trim(), "X-User-Id header");
        }

        return resolveFromSecurityContext();
    }

    public Optional<User> resolveCurrentUser() {
        try {
            return userRepository.findById(resolveFromSecurityContext());
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public UUID resolveFromSecurityContext() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null) {
            throw missingUserException();
        }

        String principalName = authentication.getName();
        if ("anonymousUser".equals(principalName)) {
            throw missingUserException();
        }

        return resolvePrincipal(principalName);
    }

    private UUID resolvePrincipal(String principal) {
        try {
            return UUID.fromString(principal);
        } catch (IllegalArgumentException ignored) {
            return userRepository.findByEmail(principal)
                    .map(User::getId)
                    .orElseThrow(() -> new IllegalArgumentException("User not found for authenticated principal."));
        }
    }

    private UUID parseUuid(String value, String source) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid UUID in " + source + ": " + value);
        }
    }

    private IllegalArgumentException missingUserException() {
        return new IllegalArgumentException(
                "Current user id is required. Provide userId request parameter, X-User-Id header, or authenticate with JWT."
        );
    }
}
