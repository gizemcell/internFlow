package tr.edu.hacettepe.internflow.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tr.edu.hacettepe.internflow.dto.SemesterResponseDTO;
import tr.edu.hacettepe.internflow.entity.Semester;
import tr.edu.hacettepe.internflow.service.SemesterService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/semesters")
public class SemesterController {

    private final SemesterService semesterService;

    public SemesterController(SemesterService semesterService) {
        this.semesterService = semesterService;
    }

    // CREATE a new semester
    @PostMapping
    public ResponseEntity<SemesterResponseDTO> createSemester(
            @RequestBody Semester semester,
            @RequestParam UUID authorId) {
        SemesterResponseDTO newSemester = semesterService.createSemester(semester, authorId);
        return new ResponseEntity<>(newSemester, HttpStatus.CREATED);
    }

    // GET a specific semester
    @GetMapping("/{id}")
    public ResponseEntity<SemesterResponseDTO> getSemesterById(@PathVariable UUID id) {
        SemesterResponseDTO semester = semesterService.getSemesterById(id);
        return ResponseEntity.ok(semester);
    }

    // GET all semesters
    @GetMapping
    public ResponseEntity<List<SemesterResponseDTO>> getAllSemesters() {
        return ResponseEntity.ok(semesterService.getAllSemesters());
    }

    // GET active semester(s)
    @GetMapping("/active")
    public ResponseEntity<List<SemesterResponseDTO>> getActiveSemesters() {
        return ResponseEntity.ok(semesterService.getActiveSemesters());
    }

    // UPDATE semester details
    @PutMapping("/{id}")
    public ResponseEntity<SemesterResponseDTO> updateSemester(
            @PathVariable UUID id,
            @RequestBody Semester semester) {
        SemesterResponseDTO updatedSemester = semesterService.updateSemester(id, semester);
        return ResponseEntity.ok(updatedSemester);
    }

    // TOGGLE active status
    @PatchMapping("/{id}/toggle-status")
    public ResponseEntity<SemesterResponseDTO> toggleStatus(@PathVariable UUID id) {
        SemesterResponseDTO updatedSemester = semesterService.toggleActiveStatus(id);
        return ResponseEntity.ok(updatedSemester);
    }

    // DELETE a semester
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSemester(@PathVariable UUID id) {
        semesterService.deleteSemester(id);
        return ResponseEntity.noContent().build();
    }
}