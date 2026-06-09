package tr.edu.hacettepe.internflow.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserDTO {
    private UUID id;
    private String name;
    private String email;
    private String role;
    private String studentNumber;
    private String companyName;
    private String advisorName;
}
