package tr.edu.hacettepe.internflow.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReportSectionUpdateDTO {
    private Long id;
    private String content;
}