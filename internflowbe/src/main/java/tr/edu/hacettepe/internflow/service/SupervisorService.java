package tr.edu.hacettepe.internflow.service;


import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.edu.hacettepe.internflow.entity.Company;
import tr.edu.hacettepe.internflow.entity.Internship;
import tr.edu.hacettepe.internflow.entity.Supervisor;
import tr.edu.hacettepe.internflow.entity.enums.UserRole;
import tr.edu.hacettepe.internflow.repository.CompanyRepository;
import tr.edu.hacettepe.internflow.repository.InternshipRepository;
import tr.edu.hacettepe.internflow.repository.SupervisorRepository;
import tr.edu.hacettepe.internflow.service.SupervisorService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SupervisorService {

    private final SupervisorRepository supervisorRepository;
    private final CompanyRepository companyRepository;
    private final InternshipRepository internshipRepository;
    private final EmailService emailService;


    @Transactional
    public Supervisor createSupervisor(Supervisor supervisor, Long companyId) {
        // 1. Şirketi bul
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new RuntimeException("Şirket bulunamadı: " + companyId));

        // 2. Danışmanı şirkete bağla ve rolünü güvence altına al
        supervisor.setCompany(company);
        supervisor.setRole(UserRole.SUPERVISOR); // Enum adının UserRole olduğunu varsayıyorum

        // 3. Veritabanına kaydet
        return supervisorRepository.save(supervisor);
    }


    public Supervisor getSupervisorProfile(UUID supervisorId) {
        return supervisorRepository.findById(supervisorId)
                .orElseThrow(() -> new RuntimeException("Danışman bulunamadı: " + supervisorId));
    }


    @Transactional
    public Supervisor updateSupervisorProfile(UUID supervisorId, Supervisor updatedSupervisor) {
        Supervisor existingSupervisor = getSupervisorProfile(supervisorId);

        // Şifre, rol veya şirket ID'si gibi kritik alanlar buradan GÜNCELLENMEMELİDİR.
        existingSupervisor.setFirstName(updatedSupervisor.getFirstName());
        existingSupervisor.setLastName(updatedSupervisor.getLastName());
        // Telefon vb. ekstra alanlar varsa eklenebilir.

        return supervisorRepository.save(existingSupervisor);
    }


    public List<Supervisor> getSupervisorsByCompany(Long companyId) {
        // Şirket sayfasında "Bu şirketin yetkilileri" şeklinde göstermek için
        return supervisorRepository.findByCompanyId(companyId);
    }


    public List<Internship> getSupervisorInternships(UUID supervisorId) {
        // Danışmanın, kendisine atanmış stajları (ve dolayısıyla öğrencileri) görmesi için
        getSupervisorProfile(supervisorId); // Danışman var mı kontrolü
        return internshipRepository.findBySupervisorId(supervisorId);
    }

    @Transactional
    public void generateAndSendMagicLink(Supervisor supervisor) {

        String token = UUID.randomUUID().toString();

        supervisor.setMagicToken(token);
        supervisor.setMagicTokenExpiry(LocalDateTime.now().plusHours(24));
        supervisorRepository.save(supervisor);

        String magicLink = "http://localhost:5173/magic-login?token=" + token;

        String emailSubject = "InternFlow - Staj Yönetim Paneli Giriş Daveti";
        String emailBody = "<h3>Merhaba,</h3>"
                + "<p>InternFlow sisteminde bir öğrencinin staj başvurusu için kurum yetkilisi olarak tanımlandınız.</p>"
                + "<p>Sisteme şifresiz ve güvenli bir şekilde giriş yapmak için aşağıdaki bağlantıya tıklayabilirsiniz:</p>"
                + "<p style='margin: 20px 0;'><a href='" + magicLink + "' style='background-color: #2563eb; color: white; padding: 10px 20px; text-decoration: none; border-radius: 5px; font-weight: bold;'>Sisteme Giriş Yap</a></p>"
                + "<br><hr><small style='color:gray;'>Bu bir otomatik sistem mesajıdır.</small>";

        emailService.sendHtmlEmail(supervisor.getEmail(), emailSubject, emailBody);
    }
}