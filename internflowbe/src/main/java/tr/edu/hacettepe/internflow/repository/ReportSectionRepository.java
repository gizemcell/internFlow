package tr.edu.hacettepe.internflow.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tr.edu.hacettepe.internflow.entity.ReportSection;

import java.util.List;
import java.util.UUID;

@Repository
public interface ReportSectionRepository extends JpaRepository<ReportSection, Long> {
    List<ReportSection> findByReportId(UUID reportId);
}