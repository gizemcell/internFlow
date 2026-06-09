package tr.edu.hacettepe.internflow.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tr.edu.hacettepe.internflow.dto.FaqRequestDTO;
import tr.edu.hacettepe.internflow.dto.FaqResponseDTO;
import tr.edu.hacettepe.internflow.service.FaqService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/faqs")
public class FaqController {

    private final FaqService faqService;

    public FaqController(FaqService faqService) {
        this.faqService = faqService;
    }

    @GetMapping
    public ResponseEntity<List<FaqResponseDTO>> getAllFaqs() {
        return ResponseEntity.ok(faqService.getAllFaqs());
    }

    @PostMapping
    public ResponseEntity<FaqResponseDTO> createFaq(
            @RequestParam UUID authorId,
            @Valid @RequestBody FaqRequestDTO request) {
        FaqResponseDTO createdFaq = faqService.createFaq(authorId, request);
        return new ResponseEntity<>(createdFaq, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<FaqResponseDTO> updateFaq(
            @PathVariable Long id,
            @RequestParam UUID authorId,
            @Valid @RequestBody FaqRequestDTO request) {
        return ResponseEntity.ok(faqService.updateFaq(id, authorId, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFaq(
            @PathVariable Long id,
            @RequestParam UUID authorId) {
        faqService.deleteFaq(id, authorId);
        return ResponseEntity.noContent().build();
    }
}
