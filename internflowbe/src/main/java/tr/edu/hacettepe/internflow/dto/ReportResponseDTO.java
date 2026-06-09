package tr.edu.hacettepe.internflow.dto;

import lombok.*;
import tr.edu.hacettepe.internflow.entity.enums.ReportStatus;
import tr.edu.hacettepe.internflow.entity.enums.ReportType;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReportResponseDTO {
    private UUID id;
    private UUID internshipId;
    private String status;
    private ReportType reportType;
    private List<ReportSectionDTO> reportSections;
}