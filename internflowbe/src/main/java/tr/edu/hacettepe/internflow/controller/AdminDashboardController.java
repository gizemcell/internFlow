package tr.edu.hacettepe.internflow.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tr.edu.hacettepe.internflow.dto.AdminDashboardStatsDTO;
import tr.edu.hacettepe.internflow.dto.AdminUserStatsDTO;
import tr.edu.hacettepe.internflow.entity.enums.UserRole;
import tr.edu.hacettepe.internflow.repository.UserRepository;
import tr.edu.hacettepe.internflow.service.AdminDashboardService;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminDashboardController {

    private final AdminDashboardService adminDashboardService;
    private final UserRepository userRepository;

    public AdminDashboardController(AdminDashboardService adminDashboardService,
                                    UserRepository userRepository) {
        this.adminDashboardService = adminDashboardService;
        this.userRepository = userRepository;
    }

    // GET /api/v1/admin/dashboard/stats
    @GetMapping("/dashboard/stats")
    public ResponseEntity<AdminDashboardStatsDTO> getDashboardStats() {
        return ResponseEntity.ok(adminDashboardService.getStats());
    }

    // GET /api/v1/admin/users/stats
    @GetMapping("/users/stats")
    public ResponseEntity<AdminUserStatsDTO> getUserStats() {
        AdminUserStatsDTO stats = AdminUserStatsDTO.builder()
                .students(userRepository.countByRole(UserRole.STUDENT))
                .coordinators(userRepository.countByRole(UserRole.COORDINATOR))
                .supervisors(userRepository.countByRole(UserRole.SUPERVISOR))
                .admins(userRepository.countByRole(UserRole.ADMIN))
                .build();
        return ResponseEntity.ok(stats);
    }
}

