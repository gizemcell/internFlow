package tr.edu.hacettepe.internflow.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tr.edu.hacettepe.internflow.dto.LoginRequestDTO;
import tr.edu.hacettepe.internflow.dto.LoginResponseDTO;
import tr.edu.hacettepe.internflow.dto.MessageResponseDTO;
import tr.edu.hacettepe.internflow.dto.PasswordRecoverRequestDTO;
import tr.edu.hacettepe.internflow.dto.PasswordResetRequestDTO;
import tr.edu.hacettepe.internflow.entity.Supervisor;
import tr.edu.hacettepe.internflow.entity.base.User;
import tr.edu.hacettepe.internflow.entity.Student;
import tr.edu.hacettepe.internflow.repository.SupervisorRepository;
import tr.edu.hacettepe.internflow.repository.UserRepository;

import java.util.UUID;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final SupervisorRepository supervisorRepository;
    private final JwtService jwtService;
    private final NotificationService notificationService;
    private final EmailService emailService;

    public LoginResponseDTO login(LoginRequestDTO request) {
        // 1. Kullanıcıyı e-posta ile bul
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Hatalı e-posta veya şifre!"));

        // 2. Supervisor kontrolü
        if (user instanceof Supervisor) {
            throw new RuntimeException("Supervisor accounts must use the Magic Link sent to their email.");
        }

        // 3. Şifre kontrolü (DİKKAT: İleride PasswordEncoder ile değiştirilmeli)
        if (!user.getPassword().equals(request.getPassword())) {
            throw new RuntimeException("Hatalı e-posta veya şifre!");
        }

        // 4. JWT Token üret
        String token = jwtService.generateToken(user);

        // 5. Response DTO'yu oluştur ve token'ı ekle
        LoginResponseDTO response = new LoginResponseDTO(
                user.getId(),
                user.getEmail(),
                user.getFirstName() + " " + user.getLastName(),
                user.getRole().name()
        );
        response.setToken(token); // Üretilen token'ı DTO'ya setliyoruz

        // 6. Kullanıcı öğrenciyse öğrenci numarasını ekle
        if (user instanceof Student) {
            response.setStudentId(((Student) user).getStudentNumber());
        }

        return response;
    }

    @Transactional
    public String generateMagicLink(UUID supervisorId) {
        Supervisor supervisor = supervisorRepository.findById(supervisorId)
                .orElseThrow(() -> new RuntimeException("Supervisor bulunamadı"));

        String token = UUID.randomUUID().toString();
        supervisor.setMagicToken(token);
        supervisor.setMagicTokenExpiry(LocalDateTime.now().plusHours(24));

        supervisorRepository.save(supervisor);
        notificationService.notifySupervisorMagicLinkReady(supervisor.getId());
        return "http://localhost:5173/magic-login?token=" + token;
    }

    @Transactional
    public LoginResponseDTO verifyMagicToken(String token) {
        Supervisor supervisor = supervisorRepository.findByMagicToken(token)
                .orElseThrow(() -> new RuntimeException("Geçersiz token"));

        if (supervisor.getMagicTokenExpiry().isBefore(LocalDateTime.now())) {
            clearMagicToken(supervisor);
            throw new RuntimeException("Link süresi dolmuş");
        }

        LoginResponseDTO response = new LoginResponseDTO(
                supervisor.getId(),
                supervisor.getEmail(),
                supervisor.getFirstName() + " " + supervisor.getLastName(),
                supervisor.getRole().name()
        );

        // Supervisor için de token üretebiliriz (Eğer magic link sonrası sistemde gezmesi için JWT lazımsa)
        String jwtToken = jwtService.generateToken(supervisor);
        response.setToken(jwtToken);

        return response;
    }

    private void clearMagicToken(Supervisor supervisor) {
        supervisor.setMagicToken(null);
        supervisor.setMagicTokenExpiry(null);
        supervisorRepository.save(supervisor);
    }

    @Transactional
    public MessageResponseDTO recoverPassword(PasswordRecoverRequestDTO request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("No account found with that email address."));

        String token = UUID.randomUUID().toString();
        user.setPasswordResetToken(token);
        user.setPasswordResetTokenExpiry(LocalDateTime.now().plusMinutes(15));
        userRepository.save(user);

        String resetLink = "http://localhost:5173/recover-password?token=" + token;
        String htmlBody = "<div style='font-family:sans-serif;max-width:480px;margin:auto;'>"
                + "<h2 style='color:#4f46e5;'>InternFlow – Password Reset</h2>"
                + "<p>Hello <strong>" + user.getFirstName() + "</strong>,</p>"
                + "<p>We received a request to reset your InternFlow password. "
                + "Click the button below to set a new password. "
                + "This link will expire in <strong>15 minutes</strong>.</p>"
                + "<p style='text-align:center;margin:32px 0;'>"
                + "<a href='" + resetLink + "' "
                + "style='background:#4f46e5;color:#fff;padding:12px 24px;border-radius:6px;"
                + "text-decoration:none;font-weight:bold;'>Reset My Password</a></p>"
                + "<p style='font-size:12px;color:#888;'>If you did not request a password reset, "
                + "you can safely ignore this email.</p>"
                + "<hr style='border:none;border-top:1px solid #eee;'/>"
                + "<p style='font-size:11px;color:#aaa;'>InternFlow &mdash; Hacettepe University</p>"
                + "</div>";

        emailService.sendHtmlEmail(user.getEmail(), "Reset Your InternFlow Password", htmlBody);

        return new MessageResponseDTO("Password reset link sent. Please check your inbox.");
    }

    @Transactional
    public MessageResponseDTO resetPassword(PasswordResetRequestDTO request) {
        if (request.getToken() == null || request.getToken().isBlank()) {
            throw new RuntimeException("Reset token is required.");
        }
        if (request.getNewPassword() == null || request.getNewPassword().isBlank()) {
            throw new RuntimeException("New password is required.");
        }
        if (request.getConfirmPassword() == null || request.getConfirmPassword().isBlank()) {
            throw new RuntimeException("Please confirm your new password.");
        }
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new RuntimeException("Passwords do not match.");
        }

        User user = userRepository.findByPasswordResetToken(request.getToken())
                .orElseThrow(() -> new RuntimeException("Invalid or expired reset link. Please request a new one."));

        if (user.getPasswordResetTokenExpiry() == null
                || user.getPasswordResetTokenExpiry().isBefore(LocalDateTime.now())) {
            user.setPasswordResetToken(null);
            user.setPasswordResetTokenExpiry(null);
            userRepository.save(user);
            throw new RuntimeException("The reset link has expired. Please request a new one.");
        }

        user.setPassword(request.getNewPassword());
        user.setPasswordResetToken(null);
        user.setPasswordResetTokenExpiry(null);
        userRepository.save(user);

        return new MessageResponseDTO("Your password has been reset successfully. You can now log in.");
    }
}