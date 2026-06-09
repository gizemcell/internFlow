package tr.edu.hacettepe.internflow.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PasswordResetRequestDTO {
    private String token;
    private String newPassword;
    private String confirmPassword;
}
