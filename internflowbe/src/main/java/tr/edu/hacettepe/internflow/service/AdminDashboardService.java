package tr.edu.hacettepe.internflow.service;

import org.springframework.stereotype.Service;
import tr.edu.hacettepe.internflow.dto.AdminDashboardStatsDTO;
import tr.edu.hacettepe.internflow.repository.FreqAskedQuestionRepository;
import tr.edu.hacettepe.internflow.repository.SemesterRepository;
import tr.edu.hacettepe.internflow.repository.UserRepository;

@Service
public class AdminDashboardService {

    private final UserRepository userRepository;
    private final SemesterRepository semesterRepository;
    private final FreqAskedQuestionRepository faqRepository;

    public AdminDashboardService(
            UserRepository userRepository,
            SemesterRepository semesterRepository,
            FreqAskedQuestionRepository faqRepository) {
        this.userRepository = userRepository;
        this.semesterRepository = semesterRepository;
        this.faqRepository = faqRepository;
    }

    public AdminDashboardStatsDTO getStats() {
        long totalUsers = userRepository.count();
        long activeSemesters = semesterRepository.countByIsActiveTrue();
        long faqEntries = faqRepository.count();
        long auditActions = 342; // Placeholder – audit logging not yet implemented

        return new AdminDashboardStatsDTO(totalUsers, activeSemesters, faqEntries, auditActions);
    }
}
