package tr.edu.hacettepe.internflow.dto;

import lombok.*;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CoordinatorStudentPageDTO {
    private List<CoordinatorStudentRecordDTO> content;
    private int currentPage;
    private int pageSize;
    private long totalElements;
    private int totalPages;
}
