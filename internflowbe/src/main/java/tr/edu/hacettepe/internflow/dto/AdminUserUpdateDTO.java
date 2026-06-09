package tr.edu.hacettepe.internflow.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserUpdateDTO {
    private String name;
    private String email;
    private String studentNumber;
    private String advisorName;
    private String companyName;
}
