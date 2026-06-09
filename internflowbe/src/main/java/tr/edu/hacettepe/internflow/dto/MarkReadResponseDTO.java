package tr.edu.hacettepe.internflow.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MarkReadResponseDTO {
    private Long id;
    private boolean read;
}
