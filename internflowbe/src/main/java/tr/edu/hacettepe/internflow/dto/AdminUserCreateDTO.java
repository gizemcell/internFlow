package tr.edu.hacettepe.internflow.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import tr.edu.hacettepe.internflow.entity.enums.UserRole;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserCreateDTO {
    private UserRole role;
    private String firstName;
    private String lastName;
    private String email;
    private String password;
    private String studentNumber;
    private String advisorName;
    private String companyName;
}
