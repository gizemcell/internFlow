package tr.edu.hacettepe.internflow.dto;

import lombok.Data;
import tr.edu.hacettepe.internflow.entity.enums.InternshipField;
import java.time.LocalDate;
import java.util.UUID;

@Data
public class InternshipStartRequestDTO {
    private UUID studentId;
    private String courseCode;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer workingDayCount;
    private String companyName;
    private String supervisorEmail;
    private String supervisorFirstName;
    private String supervisorLastName;
    private InternshipField field;
}
