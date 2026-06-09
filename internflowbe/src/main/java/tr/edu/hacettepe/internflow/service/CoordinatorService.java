package tr.edu.hacettepe.internflow.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.edu.hacettepe.internflow.entity.Coordinator;
import tr.edu.hacettepe.internflow.repository.CoordinatorRepository;

import java.util.List;
import java.util.UUID;

@Service
public class CoordinatorService {

    private final CoordinatorRepository coordinatorRepository;

    public CoordinatorService(CoordinatorRepository coordinatorRepository) {
        this.coordinatorRepository = coordinatorRepository;
    }

    @Transactional
    public Coordinator createCoordinator(Coordinator coordinator) {
        // Architect's note: If you are creating a coordinator here instead of an Auth service,
        // make sure you hash their password before saving!
        return coordinatorRepository.save(coordinator);
    }

    public Coordinator getCoordinatorById(UUID id) {
        return coordinatorRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Coordinator not found with ID: " + id));
    }

    public List<Coordinator> getAllCoordinators() {
        return coordinatorRepository.findAll();
    }

    @Transactional
    public Coordinator updateCoordinator(UUID id, Coordinator updatedData) {
        Coordinator existingCoordinator = getCoordinatorById(id);

        // Update fields inherited from the User class
        existingCoordinator.setFirstName(updatedData.getFirstName());
        existingCoordinator.setLastName(updatedData.getLastName());
        existingCoordinator.setEmail(updatedData.getEmail());

        return coordinatorRepository.save(existingCoordinator);
    }

    @Transactional
    public void deleteCoordinator(UUID id) {
        if (!coordinatorRepository.existsById(id)) {
            throw new IllegalArgumentException("Coordinator not found with ID: " + id);
        }
        coordinatorRepository.deleteById(id);
    }
}