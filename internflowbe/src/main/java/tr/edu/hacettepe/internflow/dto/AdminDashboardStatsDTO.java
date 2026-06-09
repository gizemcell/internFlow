package tr.edu.hacettepe.internflow.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminDashboardStatsDTO {

    private long totalUsers;
    private long activeSemesters;
    private long faqEntries;
    private long auditActions;
}
