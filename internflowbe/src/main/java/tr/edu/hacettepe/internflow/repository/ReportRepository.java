package tr.edu.hacettepe.internflow.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tr.edu.hacettepe.internflow.entity.Report;
import tr.edu.hacettepe.internflow.entity.enums.ReportType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReportRepository extends JpaRepository<Report, UUID> {

    List<Report> findByInternshipId(UUID internshipId);
    Optional<Report> findByInternshipIdAndReportType(UUID internshipId, ReportType reportType);

    boolean existsByInternshipId(UUID internshipId);
}