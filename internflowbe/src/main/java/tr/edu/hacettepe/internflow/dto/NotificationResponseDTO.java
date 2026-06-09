package tr.edu.hacettepe.internflow.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import tr.edu.hacettepe.internflow.entity.enums.NotificationCategory;
import tr.edu.hacettepe.internflow.entity.enums.NotificationTargetType;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponseDTO {
    private Long id;
    private String title;
    private String content;
    private String actionUrl;
    private NotificationCategory category;
    private NotificationTargetType targetType;
    private LocalDateTime createdAt;
    private boolean read;
}
