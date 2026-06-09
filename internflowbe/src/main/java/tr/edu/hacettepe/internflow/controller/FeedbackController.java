package tr.edu.hacettepe.internflow.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import tr.edu.hacettepe.internflow.dto.FeedbackRequestDTO;
import tr.edu.hacettepe.internflow.entity.Feedback;
import tr.edu.hacettepe.internflow.entity.base.User;
import tr.edu.hacettepe.internflow.service.FeedbackService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/feedbacks")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @PostMapping("/reports/{reportId}/review")
    public ResponseEntity<Feedback> evaluateReport(
            @PathVariable UUID reportId,
            @RequestBody FeedbackRequestDTO requestDTO) {

        Feedback feedback = feedbackService.processReportReview(reportId, requestDTO);
        return new ResponseEntity<>(feedback, HttpStatus.CREATED);
    }

    // GET a specific feedback by its ID
    @GetMapping("/{id}")
    public ResponseEntity<Feedback> getFeedbackById(@PathVariable Long id) {
        Feedback feedback = feedbackService.getFeedbackById(id);
        return ResponseEntity.ok(feedback);
    }

    // GET all feedback attached to a specific report
    @GetMapping("/report/{reportId}")
    public ResponseEntity<List<Feedback>> getFeedbacksByReport(@PathVariable Long reportId) {
        List<Feedback> feedbacks = feedbackService.getFeedbacksByReportId(reportId);
        return ResponseEntity.ok(feedbacks);
    }

    // UPDATE existing feedback content
    @PutMapping("/{id}")
    public ResponseEntity<Feedback> updateFeedback(
            @PathVariable Long id,
            @RequestBody String newContent) {

        Feedback updatedFeedback = feedbackService.updateFeedback(id, newContent);
        return ResponseEntity.ok(updatedFeedback);
    }

    // DELETE a feedback entry
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFeedback(@PathVariable Long id) {
        feedbackService.deleteFeedback(id);
        return ResponseEntity.noContent().build();
    }
}