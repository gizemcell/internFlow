package tr.edu.hacettepe.internflow.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import tr.edu.hacettepe.internflow.entity.enums.ReportType;
import tr.edu.hacettepe.internflow.entity.Section;

public interface SectionRepository extends JpaRepository<Section, Long> {

    List<Section> findByReportType(ReportType reportType);
}