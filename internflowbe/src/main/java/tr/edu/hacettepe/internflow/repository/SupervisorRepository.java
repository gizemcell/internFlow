package tr.edu.hacettepe.internflow.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tr.edu.hacettepe.internflow.entity.Supervisor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SupervisorRepository extends JpaRepository<Supervisor, UUID> {
    // Belirli bir şirkete bağlı tüm danışmanları getirmek için
    List<Supervisor> findByCompanyId(Long companyId);
    Optional<Supervisor> findByMagicToken(String token);
}