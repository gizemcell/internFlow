package tr.edu.hacettepe.internflow.dto;

import lombok.*;

import java.time.LocalDateTime;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CoordinatorStudentRecordDTO {
    private UUID studentId;
    private UUID internshipId;
    private String studentName;
    private Long studentNumber;
    private String companyName;
    private String course;
    private String status;
    private String reportStatus;
    private LocalDateTime reportSubmittedAt;
}
