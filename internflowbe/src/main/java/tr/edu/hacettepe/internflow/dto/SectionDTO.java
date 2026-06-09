package tr.edu.hacettepe.internflow.dto;

import lombok.*;
import tr.edu.hacettepe.internflow.entity.enums.QuestionType;
import tr.edu.hacettepe.internflow.entity.enums.ReportStatus;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SectionDTO {
    private Long id;
    private String title;
    private String sectionNumber;
    private String question;
    private QuestionType questionType;
}