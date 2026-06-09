package tr.edu.hacettepe.internflow.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserStatsDTO {

    private long students;
    private long coordinators;
    private long supervisors;
    private long admins;
}
