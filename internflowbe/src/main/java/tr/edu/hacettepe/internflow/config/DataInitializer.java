package tr.edu.hacettepe.internflow.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import tr.edu.hacettepe.internflow.entity.*;
import tr.edu.hacettepe.internflow.dto.SectionOption;
import tr.edu.hacettepe.internflow.entity.enums.*;
import tr.edu.hacettepe.internflow.repository.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final SectionRepository sectionRepository;
    private final InternshipRepository internshipRepository;
    private final CompanyRepository companyRepository;
    private final CourseRepository courseRepository;
    private final SemesterRepository semesterRepository;

    @Override
    public void run(String... args) {
        List<String> courseCodes = Arrays.asList("BBM325", "AIN325", "BBM425", "AIN425");
        Map<String, Course> courseMap = new HashMap<>();

        for (String code : courseCodes) {
            // Eğer ders veritabanında yoksa oluştur
            Course c = courseRepository.findByCourseCode(code)
                    .orElseGet(() -> {
                        Course newCourse = new Course();
                        newCourse.setCourseCode(code);
                        return courseRepository.save(newCourse);
                    });
            courseMap.put(code, c);
        }
        // Zaten veri varsa tekrar ekleme
        if (userRepository.count() > 0) return;

        if (sectionRepository.count() == 0) {
            initializeSections();
        }

        // --- Coordinator ---
        Coordinator coordinator1 = new Coordinator();
        coordinator1.setEmail("coordinator@hacettepe.edu.tr");
        coordinator1.setPassword("hoca123");
        coordinator1.setFirstName("Test");
        coordinator1.setLastName("Hoca");
        coordinator1.setRole(UserRole.COORDINATOR);
        userRepository.save(coordinator1);

        Coordinator coordinator2 = new Coordinator();
        coordinator2.setEmail("ayse.kaya@hacettepe.edu.tr");
        coordinator2.setPassword("123456");
        coordinator2.setFirstName("Dr. Ayse");
        coordinator2.setLastName("Kaya");
        coordinator2.setRole(UserRole.COORDINATOR);
        userRepository.save(coordinator2);

        // --- Students ---
        createStudent("elifyilmaz@hacettepe.edu.tr",   "sifre123", "Elif",   "Yılmaz", 22000011L);
        createStudent("mehmetdemir@hacettepe.edu.tr",  "sifre123", "Mehmet", "Demir",  22000012L);
        createStudent("zeynepkaya@hacettepe.edu.tr",   "sifre123", "Zeynep", "Kaya",   22000013L);
        createStudent("aliveli@hacettepe.edu.tr",      "sifre123", "Ali",    "Veli",   22000014L);
        createStudent("aysekara@hacettepe.edu.tr",     "sifre123", "Ayşe",   "Kara",   22000015L);

        Semester semester = new Semester();
        semester.setAuthor(coordinator1); // Author zorunlu
        semester.setAcademicYearFrom(2025);
        semester.setAcademicYearTo(2026);
        semester.setTerm(AcademicTerm.SPRING); // Enum ismine göre güncelle (SPRING/FALL vb.)
        semester.setStartDate(LocalDate.of(2026, 2, 1));
        semester.setEndDate(LocalDate.of(2026, 6, 15));
        semester.setIsActive(true);
        semesterRepository.save(semester);

        Company company = new Company();
        company.setCompanyName("Hacettepe Teknokent A.Ş.");
        companyRepository.save(company); // Repository'sini eklemeyi unutma

        // 2. Bir Supervisor oluştur (Mevcut sisteminde Supervisor User'dan türemişti)
        Supervisor supervisor = new Supervisor();
        supervisor.setEmail("supervisor@teknokent.com");
        supervisor.setPassword("password123");
        supervisor.setFirstName("Ahmet");
        supervisor.setLastName("Yılmaz");
        supervisor.setRole(UserRole.SUPERVISOR);
        supervisor.setCompany(company);
        supervisor.setMagicToken("test-token-123");
        supervisor.setMagicTokenExpiry(LocalDateTime.now().plusDays(7));
        userRepository.save(supervisor);

        Student elif = studentRepository.findByEmail("elifyilmaz@hacettepe.edu.tr")
                .orElseThrow(() -> new RuntimeException("Öğrenci bulunamadı"));

        Internship internship = new Internship();
        internship.setStudent(elif);
        internship.setSupervisor(supervisor);
        internship.setStartDate(LocalDate.of(2026, 6, 15));
        internship.setEndDate(LocalDate.of(2026, 8, 15));
        internship.setStatus(InternshipStatus.ONGOING);
        internship.setSemester(semester);
        internship.setCourse(courseMap.get("BBM325"));

        internshipRepository.save(internship);



        System.out.println("✅ Seed data başarıyla yüklendi.");
    }

    private void createStudent(String email, String password,
                               String firstName, String lastName, Long studentNumber) {
        Student student = new Student();
        student.setEmail(email);
        student.setPassword(password);
        student.setFirstName(firstName);
        student.setLastName(lastName);
        student.setRole(UserRole.STUDENT);
        student.setStudentNumber(studentNumber);
        studentRepository.save(student);
    }

    private void initializeSections() {

        createSection("1", "Introduction",
                "In the introduction section include the following:\n● The name of the company and department...\n● Brief summary of the work...",
                QuestionType.TEXT, null, ReportType.INTERN, UserRole.STUDENT);

        createSection("2.1", "About the company",
                "Provide brief information about the company including the following:\n● Brief history...\n● Organizational chart...",
                QuestionType.TEXT, null, ReportType.INTERN, UserRole.STUDENT);

        createSection("2.2", "About your department",
                "Describe the department where you did your internship...",
                QuestionType.TEXT, null, ReportType.INTERN, UserRole.STUDENT);

        createSection("2.3", "About the hardware and software systems",
                "Give brief information about the available hardware/software systems...",
                QuestionType.TEXT, null, ReportType.INTERN, UserRole.STUDENT);

        createSection("2.4", "About your supervisor",
                "Provide the following information for the supervisor:\n● Name and surname, education details...",
                QuestionType.TEXT, null, ReportType.INTERN, UserRole.STUDENT);

        createSection("3", "Work Done",
                "Detailed description of the work done, algorithms, tools, and your contribution...",
                QuestionType.TEXT, null, ReportType.INTERN, UserRole.STUDENT);

        createSection("4.1", "Applying Knowledge and Skills",
                "Which knowledge and skills learned at Hacettepe were you able to apply?",
                QuestionType.TEXT, null, ReportType.INTERN, UserRole.STUDENT);

        createSection("4.2", "Solving Engineering Problems",
                "Which engineering problems did you solve during your internship?",
                QuestionType.TEXT, null, ReportType.INTERN, UserRole.STUDENT);

        createSection("4.3", "Teamwork",
                "Explain in detail the teamwork you were involved in and team dynamics.",
                QuestionType.TEXT, null, ReportType.INTERN, UserRole.STUDENT);

        createSection("4.4", "Multi-Disciplinary Work",
                "Explain how you worked with team-mates from other disciplines.",
                QuestionType.TEXT, null, ReportType.INTERN, UserRole.STUDENT);

        createSection("4.5", "Professional and Ethical Issues",
                "Which professional and ethical issues did you observe?",
                QuestionType.TEXT, null, ReportType.INTERN, UserRole.STUDENT);

        createSection("4.6", "Impact of Engineering Solutions",
                "Economic, environmental, societal and global impact of the solutions.",
                QuestionType.TEXT, null, ReportType.INTERN, UserRole.STUDENT);

        createSection("4.7", "Locating Sources and Self-Learning",
                "Explain the self-learning and sources used during your internship.",
                QuestionType.TEXT, null, ReportType.INTERN, UserRole.STUDENT);

        createSection("4.8", "Using New Tools and Technologies",
                "New tools encountered and your proficiency level.",
                QuestionType.TEXT, null, ReportType.INTERN, UserRole.STUDENT);

        createSection("5", "Conclusions",
                "Summarize the work, contribution, and relation to what you learned at Hacettepe.",
                QuestionType.TEXT, null, ReportType.INTERN, UserRole.STUDENT);



        List<SectionOption> ratingOptions = List.of(
                new SectionOption("Çok iyi", 1), new SectionOption("İyi", 2),
                new SectionOption("Orta", 3), new SectionOption("Zayıf", 4),
                new SectionOption("Görüş yok", 0)
        );

        createSection("A.1", "Disiplin Durumu", "Öğrencinin disiplin durumu:",
                QuestionType.RADIO, ratingOptions, ReportType.EVALUATION, UserRole.SUPERVISOR);

        createSection("A.2", "Çalışkanlık Durumu", "Öğrencinin çalışkanlık durumu:",
                QuestionType.RADIO, ratingOptions, ReportType.EVALUATION, UserRole.SUPERVISOR);

        createSection("A.3", "Kurum Çalışanları ile İlişkileri", "Öğrencinin ilişkileri:",
                QuestionType.RADIO, ratingOptions, ReportType.EVALUATION, UserRole.SUPERVISOR);

        createSection("A.4", "Devam Durumu", "Öğrencinin devam durumu:",
                QuestionType.RADIO, List.of(
                        new SectionOption("Her gün zamanında gelmiştir.", 1),
                        new SectionOption("Önemsenmeyecek ölçüde devamsızlığı vardır.", 2),
                        new SectionOption("Genellikle devamsızdır.", 3)
                ), ReportType.EVALUATION, UserRole.SUPERVISOR);

        createSection("A.5", "Genel Davranış Açıklamaları", "Davranışlarla ilgili diğer açıklamalar:",
                QuestionType.TEXT, null, ReportType.EVALUATION, UserRole.SUPERVISOR);

        createSection("B.1", "Kavrama Yeteneği", "Öğrencinin kavrama yeteneği:",
                QuestionType.RADIO, ratingOptions, ReportType.EVALUATION, UserRole.SUPERVISOR);

        createSection("B.6", "Programlama Bilgisi", "Programlama bilgisi düzeyi:",
                QuestionType.RADIO, ratingOptions, ReportType.EVALUATION, UserRole.SUPERVISOR);

        createSection("B.7", "Kuruluşa Yararlılık", "Öğrenci kuruluşunuza yararlı olabildi mi?",
                QuestionType.RADIO, ratingOptions, ReportType.EVALUATION, UserRole.SUPERVISOR);

        createSection("C.1", "Takım Büyüklüğü", "Kaç kişilik bir takım içinde çalıştı?",
                QuestionType.RADIO, List.of(
                        new SectionOption("1-5", 1), new SectionOption("5-10", 2),
                        new SectionOption("10-20", 3), new SectionOption("20'den fazla", 4)
                ), ReportType.EVALUATION, UserRole.SUPERVISOR);

        createSection("C.2", "Farklı Disiplinler", "Takımda bilgisayar dışı disiplinlerden kişiler çalıştı mı?",
                QuestionType.RADIO, List.of(new SectionOption("Evet", 1), new SectionOption("Hayır", 0)),
                ReportType.EVALUATION, UserRole.SUPERVISOR);

        createSection("C.2.1", "Disiplin Detayı", "Evet ise, hangi farklı disiplinlerden/mesleklerden kişiler çalışmıştır?",
                QuestionType.TEXT, null, ReportType.EVALUATION, UserRole.SUPERVISOR);

        createSection("C.4", "Çok Disiplinli Proje", "Çok disiplinli bir projede yer aldı mı?",
                QuestionType.RADIO, List.of(new SectionOption("Evet", 1), new SectionOption("Hayır", 0)),
                ReportType.EVALUATION, UserRole.SUPERVISOR);

        createSection("C.4.1", "Proje Konusu", "Evet ise, proje konusu:",
                QuestionType.TEXT, null, ReportType.EVALUATION, UserRole.SUPERVISOR);

        createSection("D.1", "Başarı Durumu", "Öğrenci stajda başarılı mı?",
                QuestionType.RADIO, List.of(new SectionOption("Evet", 1), new SectionOption("Hayır", 0)),
                ReportType.EVALUATION, UserRole.SUPERVISOR);

        createSection("D.2", "Staj Notu", "100 üzerinden staj notu:",
                QuestionType.TEXT, null, ReportType.EVALUATION, UserRole.SUPERVISOR);

        createSection("E.1", "Genel Görüş", "Eklemek istediğiniz diğer görüşler:",
                QuestionType.TEXT, null, ReportType.EVALUATION, UserRole.SUPERVISOR);

        createSection("F.1", "Yönetici Adı Soyadı", "Staj Yöneticisinin Adı Soyadı:",
                QuestionType.TEXT, null, ReportType.EVALUATION, UserRole.SUPERVISOR);

        createSection("F.2", "Yönetici Görevi", "Kurumdaki Görevi:",
                QuestionType.TEXT, null, ReportType.EVALUATION, UserRole.SUPERVISOR);

        createSection("F.3", "Mezun Olduğu Okul", "Mezun Olduğu Okul / Üniversite:",
                QuestionType.TEXT, null, ReportType.EVALUATION, UserRole.SUPERVISOR);

        createSection("F.4", "Mezun Olduğu Bölüm", "Mezun Olduğu Bölüm:",
                QuestionType.TEXT, null, ReportType.EVALUATION, UserRole.SUPERVISOR);

        System.out.println("✅ Rapor şablonları (Sections) PDF formatına göre yenilendi.");
    }

    private void createSection(String number, String title, String question,
                               QuestionType qType, List<SectionOption> options,
                               ReportType rType, UserRole tType) {
        Section section = new Section();
        section.setSectionNumber(number);
        section.setTitle(title);
        section.setQuestion(question);
        section.setQuestionType(qType);
        section.setReportType(rType);
        section.setTargetType(tType);
        section.setOptions(options != null ? options : new ArrayList<>());
        sectionRepository.save(section);
    }
}
