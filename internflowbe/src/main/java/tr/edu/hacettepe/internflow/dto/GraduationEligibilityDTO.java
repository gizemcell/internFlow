package tr.edu.hacettepe.internflow.dto;

import lombok.*;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GraduationEligibilityDTO {

    private boolean eligibleForGraduation;
    private List<EligibilityRuleResult> rules;

    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class EligibilityRuleResult {
        private String name;
        private boolean passed;
        private String message;
    }
}