package tr.edu.hacettepe.internflow.service;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tr.edu.hacettepe.internflow.entity.Course;
import tr.edu.hacettepe.internflow.entity.Enrollment;
import tr.edu.hacettepe.internflow.entity.Semester;
import tr.edu.hacettepe.internflow.entity.Student;
import tr.edu.hacettepe.internflow.entity.enums.UserRole;
import tr.edu.hacettepe.internflow.repository.CourseRepository;
import tr.edu.hacettepe.internflow.repository.EnrollmentRepository;
import tr.edu.hacettepe.internflow.repository.SemesterRepository;
import tr.edu.hacettepe.internflow.repository.StudentRepository;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class EnrollmentService {

    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final SemesterRepository semesterRepository;
    private final EmailService emailService;

    private final DataFormatter dataFormatter = new DataFormatter();

    public EnrollmentService(StudentRepository studentRepository,
                             CourseRepository courseRepository,
                             EnrollmentRepository enrollmentRepository,
                             SemesterRepository semesterRepository,
                             EmailService emailService) {
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.semesterRepository = semesterRepository;
        this.emailService = emailService;
    }

    @Transactional
    public void processStudentFile(MultipartFile file, String courseCode, UUID semesterId) throws Exception {

        Course course = courseRepository.findByCourseCode(courseCode.toUpperCase())
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + courseCode));

        Semester currentSemester = semesterRepository.findById(semesterId)
                .orElseThrow(() -> new IllegalArgumentException("Semester not found: " + semesterId));

        String filename = file.getOriginalFilename();
        if (filename == null) throw new IllegalArgumentException("Dosya adı okunamadı.");

        if (filename.toLowerCase().endsWith(".csv")) {
            processCsv(file, course, currentSemester);
        } else if (filename.toLowerCase().endsWith(".xlsx") || filename.toLowerCase().endsWith(".xls")) {
            processExcel(file, course, currentSemester);
        } else {
            throw new IllegalArgumentException("Desteklenmeyen dosya formatı. Lütfen .csv veya .xlsx yükleyin.");
        }
    }

    private void processCsv(MultipartFile file, Course course, Semester currentSemester) throws Exception {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreHeaderCase(true)
                .setTrim(true)
                .build();

        try (BufferedReader fileReader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8));
             CSVParser csvParser = new CSVParser(fileReader, format)) {

            for (CSVRecord record : csvParser) {
                String studentNoStr = record.get("Öğrenci No");
                if (studentNoStr == null || studentNoStr.trim().isEmpty()) {
                    continue;
                }
                saveOrUpdateStudent(
                        studentNoStr,
                        record.get("Adı"),
                        record.get("Soyadı"),
                        record.get("E-Posta"),
                        record.get("Danışman"),
                        course, currentSemester
                );
            }
        }
    }

    private void processExcel(MultipartFile file, Course course, Semester currentSemester) throws Exception {
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet.getPhysicalNumberOfRows() == 0) return;

            Row headerRow = sheet.getRow(0);
            Map<String, Integer> headerMap = new HashMap<>();

            for (Cell cell : headerRow) {
                headerMap.put(getCellValueAsString(cell), cell.getColumnIndex());

            }

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String studentNoStr = getCellValueSafely(row, headerMap, "Öğrenci No");

                if (studentNoStr == null || studentNoStr.trim().isEmpty()) {
                    continue;
                }
                saveOrUpdateStudent(
                        studentNoStr,
                        getCellValueSafely(row, headerMap, "Adı"),
                        getCellValueSafely(row, headerMap, "Soyadı"),
                        getCellValueSafely(row, headerMap, "E-Posta"),
                        getCellValueSafely(row, headerMap, "Danışman"),
                        course, currentSemester
                );
            }
        }
    }

    private void saveOrUpdateStudent(String studentNoStr, String firstName, String lastName,
                                     String email, String advisor, Course course, Semester currentSemester) {

        if (studentNoStr == null || studentNoStr.isBlank()) return;
        if (email == null || email.isBlank()) {
            return;
        }

        Long studentNumber = Long.parseLong(studentNoStr.trim());
        Student student = studentRepository.findByStudentNumber(studentNumber)
                .orElseGet(() -> {
                    Student newStudent = new Student();
                    newStudent.setStudentNumber(studentNumber);
                    newStudent.setFirstName(firstName);
                    newStudent.setLastName(lastName);
                    newStudent.setEmail(email);
                    newStudent.setRole(UserRole.STUDENT);
                    newStudent.setAdvisorName(advisor);

                    String generatedPassword = generateRandomPassword();
                    newStudent.setPassword(generatedPassword);

                    Student savedStudent = studentRepository.save(newStudent);
                    sendWelcomeEmail(savedStudent, generatedPassword);

                    return savedStudent;
                });
        boolean alreadyEnrolled = enrollmentRepository.existsByStudentAndCourseAndSemester(student, course, currentSemester);
        if (!alreadyEnrolled) {
            Enrollment enrollment = new Enrollment();
            enrollment.setStudent(student);
            enrollment.setCourse(course);
            enrollment.setSemester(currentSemester);
            enrollmentRepository.save(enrollment);
        }
    }
    private void sendWelcomeEmail(Student student, String plainPassword) {
        String loginLink = "http://localhost:5173";
        String emailSubject = "InternFlow - Sisteme Kaydınız Gerçekleşti";

        String emailBody = "<h3>Merhaba " + student.getFirstName() + ",</h3>"
                + "<p>InternFlow Staj Yönetim Sistemine kaydınız başarıyla oluşturulmuştur.</p>"
                + "<p>Sisteme giriş yapmak için aşağıdaki bilgileri kullanabilirsiniz:</p>"
                + "<ul>"
                + "<li><b>E-Posta:</b> " + student.getEmail() + "</li>"
                + "<li><b>Şifre:</b> " + plainPassword + "</li>"
                + "</ul>"
                + "<p style='margin: 20px 0;'><a href='" + loginLink + "' style='background-color: #2563eb; color: white; padding: 10px 20px; text-decoration: none; border-radius: 5px; font-weight: bold;'>Sisteme Giriş Yap</a></p>"
                + "<p><i>Güvenliğiniz için sisteme ilk girişinizden sonra şifrenizi değiştirmenizi öneririz.</i></p>"
                + "<br><hr><small style='color:gray;'>Bu bir otomatik sistem mesajıdır, lütfen cevaplamayınız.</small>";
        emailService.sendHtmlEmail(student.getEmail(), emailSubject, emailBody);
    }

    private String getCellValueSafely(Row row, Map<String, Integer> headerMap, String columnName) {
        Integer colIndex = headerMap.get(columnName);
        if (colIndex == null) return "";
        Cell cell = row.getCell(colIndex);
        return getCellValueAsString(cell);
    }

    private String getCellValueAsString(Cell cell) {
        if (cell == null) return "";
        return dataFormatter.formatCellValue(cell).trim();
    }

    public java.util.List<String> getEnrolledCoursesForStudent(UUID studentId) {
        return enrollmentRepository.findByStudentId(studentId).stream()
                .map(enrollment -> enrollment.getCourse().getCourseCode())
                .collect(java.util.stream.Collectors.toList());
    }

    private String generateRandomPassword() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%^&*";
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < 10; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }
}