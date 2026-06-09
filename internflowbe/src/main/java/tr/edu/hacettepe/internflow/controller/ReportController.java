package tr.edu.hacettepe.internflow.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tr.edu.hacettepe.internflow.dto.ReportResponseDTO;
import tr.edu.hacettepe.internflow.dto.ReportSectionUpdateDTO;
import tr.edu.hacettepe.internflow.dto.SectionDTO;
import tr.edu.hacettepe.internflow.dto.SectionResponseDTO;
import tr.edu.hacettepe.internflow.entity.Report;
import tr.edu.hacettepe.internflow.entity.Section;
import tr.edu.hacettepe.internflow.repository.SectionRepository;
import tr.edu.hacettepe.internflow.service.ReportService;
import tr.edu.hacettepe.internflow.entity.enums.ReportType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;
    private final SectionRepository sectionRepository;


    @GetMapping("/internship/{internshipId}")
    public ResponseEntity<ReportResponseDTO> getReport(
            @PathVariable UUID internshipId,
            @RequestParam ReportType type) { // ?type=INTERN veya ?type=EVALUATION

        return ResponseEntity.ok(reportService.getReportByInternshipAndType(internshipId, type));
    }

    @GetMapping("/sections/template/{type}")
    public ResponseEntity<List<SectionResponseDTO>> getTemplate(
            @PathVariable ReportType type) { // ?type=INTERN veya ?type=EVALUATION
        List<Section> sections = sectionRepository.findByReportType(type);
        List<SectionResponseDTO> dtos = sections.stream()
                .map(section -> SectionResponseDTO.builder()
                        .id(section.getId())
                        .title(section.getTitle())
                        .sectionNumber(section.getSectionNumber())
                        .question(section.getQuestion())
                        .questionType(section.getQuestionType())
                        .options(section.getOptions())
                        .targetType(section.getTargetType())
                        .reportType(section.getReportType())
                        .build())
                .toList();
        return ResponseEntity.ok(dtos);
    }


    // UPDATE the status of a report (e.g., from DRAFT to SUBMITTED)
    @PatchMapping("/{id}/status")
    public ResponseEntity<Report> updateReportStatus(@PathVariable UUID id, @RequestParam String status) {
        Report updatedReport = reportService.updateReportStatus(id, status);
        return ResponseEntity.ok(updatedReport);
    }

    // DELETE a report
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReport(@PathVariable UUID id) {
        reportService.deleteReport(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{reportId}/sections/{rsId}")
    public ResponseEntity<Void> updateReportSection(
            @PathVariable UUID reportId,
            @PathVariable Long rsId,
            @RequestBody java.util.Map<String, String> payload) {

        String content = payload.get("content");

        reportService.updateReportSection(reportId, rsId, content);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{reportId}/sections/bulk")
    public ResponseEntity<Void> updateReportSectionsBulk(
            @PathVariable UUID reportId,
            @RequestBody List<ReportSectionUpdateDTO> updates) {

        reportService.updateSectionsBulk(reportId, updates);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{reportId}/submit")
    public ResponseEntity<Void> submitReport(@PathVariable UUID reportId) {
        reportService.submitReport(reportId);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{reportId}/approve")
    public ResponseEntity<Void> approveReport(@PathVariable UUID reportId) {
        reportService.approveReportByCoordinator(reportId);
        return ResponseEntity.noContent().build();
    }
}