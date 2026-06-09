package tr.edu.hacettepe.internflow.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PasswordRecoverRequestDTO {
    private String email;
}
