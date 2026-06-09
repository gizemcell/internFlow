package tr.edu.hacettepe.internflow.dto;

import lombok.*;
import tr.edu.hacettepe.internflow.entity.enums.InternshipStatus;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InternshipResponseDTO {
    private UUID id;
    private LocalDate startDate;
    private LocalDate endDate;
    private String status;
    private String companyName;
    private String studentName;
    private String courseCode;
}