package tr.edu.hacettepe.internflow.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.edu.hacettepe.internflow.dto.SemesterResponseDTO;
import tr.edu.hacettepe.internflow.entity.Semester;
import tr.edu.hacettepe.internflow.entity.base.User;
import tr.edu.hacettepe.internflow.repository.SemesterRepository;
import tr.edu.hacettepe.internflow.repository.UserRepository;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class SemesterService {

    private final SemesterRepository semesterRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public SemesterService(
            SemesterRepository semesterRepository,
            UserRepository userRepository,
            NotificationService notificationService) {
        this.semesterRepository = semesterRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    // --- DTO MAPPER ---
    // Veritabanı objesini, Frontend'in beklediği güvenli formata çevirir
    private SemesterResponseDTO mapToDTO(Semester semester) {
        return new SemesterResponseDTO(
                semester.getId(),
                semester.getAcademicYearFrom(),
                semester.getAcademicYearTo(),
                semester.getTerm(),
                semester.getStartDate(),
                semester.getEndDate(),
                semester.getIsActive()
        );
    }

    // --- INTERNAL HELPER ---
    // Service içinde entity'e ihtiyaç duyduğumuzda kullanırız (Dışarıya açılmaz)
    private Semester getSemesterEntityById(UUID id) {
        return semesterRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Semester not found with ID: " + id));
    }

    @Transactional
    public SemesterResponseDTO createSemester(Semester semester, UUID authorId) {
        // 1. Tarih Validasyonu
        if (semester.getEndDate().isBefore(semester.getStartDate())) {
            throw new IllegalArgumentException("End date cannot be earlier than start date!");
        }

        User author = userRepository.findById(authorId)
                .orElseThrow(() -> new IllegalArgumentException("Author (User) not found with ID: " + authorId));

        semester.setAuthor(author);

        // Eğer yeni dönem aktif olarak oluşturuluyorsa, diğerlerini pasif yap
        if (semester.getIsActive()) {
            deactivateAllOtherSemesters();
        }

        Semester savedSemester = semesterRepository.save(semester);
        notificationService.notifyStudentsActiveSemesterDates(savedSemester);
        return mapToDTO(savedSemester);
    }

    public SemesterResponseDTO getSemesterById(UUID id) {
        return mapToDTO(getSemesterEntityById(id));
    }

    public List<SemesterResponseDTO> getAllSemesters() {
        return semesterRepository.findAll()
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public List<SemesterResponseDTO> getActiveSemesters() {
        return semesterRepository.findByIsActiveTrue()
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public SemesterResponseDTO updateSemester(UUID id, Semester updatedData) {
        // Tarih Validasyonu
        if (updatedData.getEndDate().isBefore(updatedData.getStartDate())) {
            throw new IllegalArgumentException("End date cannot be earlier than start date!");
        }

        Semester existingSemester = getSemesterEntityById(id);

        existingSemester.setAcademicYearFrom(updatedData.getAcademicYearFrom());
        existingSemester.setAcademicYearTo(updatedData.getAcademicYearTo());
        existingSemester.setTerm(updatedData.getTerm());
        existingSemester.setStartDate(updatedData.getStartDate());
        existingSemester.setEndDate(updatedData.getEndDate());

        Semester savedSemester = semesterRepository.save(existingSemester);
        notificationService.notifyStudentsActiveSemesterDates(savedSemester);
        return mapToDTO(savedSemester);
    }

    @Transactional
    public SemesterResponseDTO toggleActiveStatus(UUID id) {
        Semester semester = getSemesterEntityById(id);

        // Eğer bu dönem aktif hale getiriliyorsa, diğer tüm dönemleri pasif yap
        if (!semester.getIsActive()) {
            deactivateAllOtherSemesters();
        }

        semester.setIsActive(!semester.getIsActive());
        Semester savedSemester = semesterRepository.save(semester);
        notificationService.notifyStudentsActiveSemesterDates(savedSemester);
        return mapToDTO(savedSemester);
    }

    @Transactional
    public void deleteSemester(UUID id) {
        if (!semesterRepository.existsById(id)) {
            throw new IllegalArgumentException("Semester not found with ID: " + id);
        }
        semesterRepository.deleteById(id);
    }

    // --- YARDIMCI METOD ---
    private void deactivateAllOtherSemesters() {
        List<Semester> allSemesters = semesterRepository.findAll();
        for (Semester s : allSemesters) {
            s.setIsActive(false);
        }
        semesterRepository.saveAll(allSemesters);
    }
}