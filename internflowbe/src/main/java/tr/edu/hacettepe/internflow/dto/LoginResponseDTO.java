package tr.edu.hacettepe.internflow.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponseDTO {
    private UUID userId;
    private String email;
    private String fullName;
    private String role; // STUDENT, COORDINATOR, ADMIN
    private Long studentId;
    private String token;

    public LoginResponseDTO(UUID userId, String email, String fullName, String role) {
        this.userId = userId;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
    }
}