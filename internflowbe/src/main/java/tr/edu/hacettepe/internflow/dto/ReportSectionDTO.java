package tr.edu.hacettepe.internflow.dto;

import lombok.*;
import tr.edu.hacettepe.internflow.entity.enums.ReportStatus;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReportSectionDTO {
    private Long id;
    private SectionDTO section;
    private String content;
    private Integer score;
}