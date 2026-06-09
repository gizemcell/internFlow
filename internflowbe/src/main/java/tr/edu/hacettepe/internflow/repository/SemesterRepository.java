package tr.edu.hacettepe.internflow.repository;


import tr.edu.hacettepe.internflow.entity.Semester;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SemesterRepository extends JpaRepository<Semester, UUID> {
    // Spring automatically generates the SQL for this custom method!
    List<Semester> findByIsActiveTrue();

    long countByIsActiveTrue();
}