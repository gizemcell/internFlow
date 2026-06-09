package tr.edu.hacettepe.internflow.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CoordinatorStatisticsDTO {
    private UUID semesterId;
    private KpiDTO kpis;
    private Map<String, Long> internshipStatusDistribution;
    private Map<String, Long> reportStatusDistribution;
    private Map<String, Long> courseDistribution;
    private Map<String, Long> fieldDistribution;
    private List<CompanyStatsDTO> topCompanies;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class KpiDTO {
        private long totalEnrollments;
        private long totalInternships;
        private long missingInternships;
        private long reportsWaitingReview;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CompanyStatsDTO {
        private String companyName;
        private long count;
    }
}
