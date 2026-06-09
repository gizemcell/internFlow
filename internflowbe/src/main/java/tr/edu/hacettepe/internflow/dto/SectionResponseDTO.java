package tr.edu.hacettepe.internflow.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import tr.edu.hacettepe.internflow.entity.enums.QuestionType;
import tr.edu.hacettepe.internflow.entity.enums.ReportType;
import tr.edu.hacettepe.internflow.entity.enums.UserRole;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SectionResponseDTO {
    private Long id;
    private String title;
    private String sectionNumber;
    private String question;
    private QuestionType questionType;
    private List<SectionOption> options;
    private UserRole targetType;
    private ReportType reportType;
}