package tr.edu.hacettepe.internflow.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tr.edu.hacettepe.internflow.dto.CoordinatorStatisticsDTO;
import tr.edu.hacettepe.internflow.service.CoordinatorStatisticsService;

@RestController
@RequestMapping("/api/v1/coordinator-statistics")
public class CoordinatorStatisticsController {

    private final CoordinatorStatisticsService statisticsService;

    public CoordinatorStatisticsController(CoordinatorStatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @GetMapping
    public ResponseEntity<CoordinatorStatisticsDTO> getStatistics() {
        CoordinatorStatisticsDTO dto = statisticsService.getStatistics();
        return ResponseEntity.ok(dto);
    }
}
