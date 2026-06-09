package tr.edu.hacettepe.internflow.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tr.edu.hacettepe.internflow.dto.InternshipResponseDTO;
import tr.edu.hacettepe.internflow.entity.Internship;
import tr.edu.hacettepe.internflow.entity.enums.InternshipStatus;
import tr.edu.hacettepe.internflow.service.InternshipService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/internships")
public class InternshipController {

    private final InternshipService internshipService;

    public InternshipController(InternshipService internshipService) {
        this.internshipService = internshipService;
    }

    // CREATE a new internship
    @PostMapping
    public ResponseEntity<Internship> createInternship(@RequestBody Internship internship) {
        Internship createdInternship = internshipService.createInternship(internship);
        return new ResponseEntity<>(createdInternship, HttpStatus.CREATED);
    }

    // START a new internship application
    @PostMapping("/start")
    public ResponseEntity<?> startInternship(@RequestBody tr.edu.hacettepe.internflow.dto.InternshipStartRequestDTO requestDTO) {
        try {
            Internship internship = internshipService.startInternship(requestDTO);
            InternshipResponseDTO dto = new InternshipResponseDTO();
            dto.setId(internship.getId());
            dto.setStartDate(internship.getStartDate());
            dto.setEndDate(internship.getEndDate());
            dto.setStatus(internship.getStatus().toString());
            dto.setCompanyName(internship.getSupervisor().getCompany().getCompanyName());
            dto.setStudentName(internship.getStudent().getFirstName() + " " + internship.getStudent().getLastName());
            dto.setCourseCode(internship.getCourse() != null ? internship.getCourse().getCourseCode() : "N/A");
            return new ResponseEntity<>(dto, HttpStatus.CREATED);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(java.util.Map.of("message", e.getMessage() != null ? e.getMessage() : e.toString()));
        }
    }

    // GET a specific internship by ID
    @GetMapping("/{id}")
    public ResponseEntity<InternshipResponseDTO> getInternshipById(@PathVariable UUID id) {
        Internship internship = internshipService.getInternshipById(id);
        InternshipResponseDTO dto = new InternshipResponseDTO();
        dto.setId(internship.getId());
        dto.setStartDate(internship.getStartDate());
        dto.setEndDate(internship.getEndDate());
        dto.setStatus(internship.getStatus().toString());
        dto.setCompanyName(internship.getSupervisor().getCompany().getCompanyName());
        dto.setStudentName(internship.getStudent().getFirstName() + " " + internship.getStudent().getLastName());
        return ResponseEntity.ok(dto);
    }

    // GET all internships
    @GetMapping
    public ResponseEntity<List<Internship>> getAllInternships() {
        return ResponseEntity.ok(internshipService.getAllInternships());
    }

    // GET all internships for a specific student
    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<InternshipResponseDTO>> getInternshipsByStudent(@PathVariable UUID studentId) {
        return ResponseEntity.ok(internshipService.getInternshipsByStudentId(studentId));
    }

    // GET all internships for a specific supervisor
    @GetMapping("/supervisor/{supervisorId}")
    public ResponseEntity<List<InternshipResponseDTO>> getInternshipsBySupervisor(@PathVariable UUID supervisorId) {
        return ResponseEntity.ok(internshipService.getInternshipsBySupervisorId(supervisorId));
    }

    // GET all student records for coordinator
    @GetMapping("/coordinator/students")
    public ResponseEntity<List<tr.edu.hacettepe.internflow.dto.CoordinatorStudentRecordDTO>> getCoordinatorStudentRecords() {
        return ResponseEntity.ok(internshipService.getCoordinatorStudentRecords());
    }

    // GET paginated/filtered student records for coordinator
    @GetMapping("/coordinator/students/paged")
    public ResponseEntity<tr.edu.hacettepe.internflow.dto.CoordinatorStudentPageDTO> getCoordinatorStudentRecordsPaged(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) List<String> courseCodes) {
        return ResponseEntity.ok(internshipService.getCoordinatorStudentRecordsPaged(page, size, search, courseCodes));
    }

    // UPDATE the status of an internship
    @PatchMapping("/{id}/status")
    public ResponseEntity<Internship> updateStatus(
            @PathVariable UUID id,
            @RequestParam InternshipStatus status) {
        Internship updatedInternship = internshipService.updateInternshipStatus(id, status);
        return ResponseEntity.ok(updatedInternship);
    }

    // DELETE an internship
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInternship(@PathVariable UUID id) {
        internshipService.deleteInternship(id);
        return ResponseEntity.noContent().build();
    }
}