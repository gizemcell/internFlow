package tr.edu.hacettepe.internflow.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tr.edu.hacettepe.internflow.entity.Coordinator;
import tr.edu.hacettepe.internflow.service.CoordinatorService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/coordinators")
public class CoordinatorController {

    private final CoordinatorService coordinatorService;

    public CoordinatorController(CoordinatorService coordinatorService) {
        this.coordinatorService = coordinatorService;
    }

    // CREATE a new coordinator
    @PostMapping
    public ResponseEntity<Coordinator> createCoordinator(@RequestBody Coordinator coordinator) {
        Coordinator newCoordinator = coordinatorService.createCoordinator(coordinator);
        return new ResponseEntity<>(newCoordinator, HttpStatus.CREATED);
    }

    // GET a specific coordinator by ID
    @GetMapping("/{id}")
    public ResponseEntity<Coordinator> getCoordinatorById(@PathVariable UUID id) {
        Coordinator coordinator = coordinatorService.getCoordinatorById(id);
        return ResponseEntity.ok(coordinator);
    }

    // GET all coordinators
    @GetMapping
    public ResponseEntity<List<Coordinator>> getAllCoordinators() {
        return ResponseEntity.ok(coordinatorService.getAllCoordinators());
    }

    // UPDATE a coordinator
    @PutMapping("/{id}")
    public ResponseEntity<Coordinator> updateCoordinator(
            @PathVariable UUID id,
            @RequestBody Coordinator coordinator) {
        Coordinator updatedCoordinator = coordinatorService.updateCoordinator(id, coordinator);
        return ResponseEntity.ok(updatedCoordinator);
    }

    // DELETE a coordinator
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCoordinator(@PathVariable UUID id) {
        coordinatorService.deleteCoordinator(id);
        return ResponseEntity.noContent().build();
    }
}