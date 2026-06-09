package tr.edu.hacettepe.internflow.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import tr.edu.hacettepe.internflow.entity.Internship;
import java.util.List;
import java.util.UUID;

@Repository
public interface InternshipRepository extends JpaRepository<Internship, UUID>, JpaSpecificationExecutor<Internship> {

    List<Internship> findByStudentId(UUID studentId);
    List<Internship> findBySupervisorId(UUID supervisorId);
    List<Internship> findBySemesterId(UUID semesterId);
}