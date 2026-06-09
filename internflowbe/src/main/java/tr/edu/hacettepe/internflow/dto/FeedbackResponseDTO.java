package tr.edu.hacettepe.internflow.dto;

import lombok.*;

@Data
@Builder
public class FeedbackResponseDTO {
    private Long id;
    private String message;
    private String coordinatorName;
    private String createdAt;
}
