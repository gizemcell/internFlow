package tr.edu.hacettepe.internflow.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tr.edu.hacettepe.internflow.entity.Internship;
import tr.edu.hacettepe.internflow.entity.Supervisor;
import tr.edu.hacettepe.internflow.service.SupervisorService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/supervisors")
@RequiredArgsConstructor
public class SupervisorController {

    private final SupervisorService supervisorService;

    // Yeni Danışman Ekleme (Hangi şirkete ekleneceği query parametresi ile alınır)
    @PostMapping
    public ResponseEntity<Supervisor> createSupervisor(
            @RequestBody Supervisor supervisor,
            @RequestParam Long companyId) {
        return ResponseEntity.ok(supervisorService.createSupervisor(supervisor, companyId));
    }

    // Danışman Profili Getirme
    @GetMapping("/{supervisorId}")
    public ResponseEntity<Supervisor> getSupervisorProfile(@PathVariable UUID supervisorId) {
        return ResponseEntity.ok(supervisorService.getSupervisorProfile(supervisorId));
    }

    // Profil Güncelleme
    @PutMapping("/{supervisorId}")
    public ResponseEntity<Supervisor> updateSupervisorProfile(
            @PathVariable UUID supervisorId,
            @RequestBody Supervisor supervisor) {
        return ResponseEntity.ok(supervisorService.updateSupervisorProfile(supervisorId, supervisor));
    }

    // Belirli bir şirketteki danışmanları listeleme
    @GetMapping("/company/{companyId}")
    public ResponseEntity<List<Supervisor>> getSupervisorsByCompany(@PathVariable Long companyId) {
        return ResponseEntity.ok(supervisorService.getSupervisorsByCompany(companyId));
    }

    // Danışmanın sorumlu olduğu stajları (öğrencileri) listeleme
    @GetMapping("/{supervisorId}/internships")
    public ResponseEntity<List<Internship>> getSupervisorInternships(@PathVariable UUID supervisorId) {
        return ResponseEntity.ok(supervisorService.getSupervisorInternships(supervisorId));
    }
}