package tr.edu.hacettepe.internflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import tr.edu.hacettepe.internflow.entity.enums.NotificationCategory;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateIndividualNotificationRequestDTO {

    @NotNull(message = "User id is required")
    private UUID userId;

    @NotBlank(message = "Title is required")
    private String title;

    @NotBlank(message = "Content is required")
    private String content;

    @NotNull(message = "Category is required")
    private NotificationCategory category;

    private String actionUrl;
}
