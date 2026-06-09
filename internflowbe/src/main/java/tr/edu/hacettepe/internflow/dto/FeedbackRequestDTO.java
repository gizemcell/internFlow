package tr.edu.hacettepe.internflow.dto;

import lombok.*;
import tr.edu.hacettepe.internflow.entity.enums.ReportStatus;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeedbackRequestDTO {
    private String message;
    ReportStatus status;
    private String reviewerId;
}
