package tr.edu.hacettepe.internflow.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReportContentDTO {
    private Long id;
    private String sectionNumber;
    private String title;
    private String content;
}