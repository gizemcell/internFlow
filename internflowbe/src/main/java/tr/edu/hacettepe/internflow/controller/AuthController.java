package tr.edu.hacettepe.internflow.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tr.edu.hacettepe.internflow.dto.LoginRequestDTO;
import tr.edu.hacettepe.internflow.dto.LoginResponseDTO;
import tr.edu.hacettepe.internflow.dto.MessageResponseDTO;
import tr.edu.hacettepe.internflow.dto.PasswordRecoverRequestDTO;
import tr.edu.hacettepe.internflow.dto.PasswordResetRequestDTO;
import tr.edu.hacettepe.internflow.service.AuthService;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@RequestBody LoginRequestDTO request) {
        LoginResponseDTO response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/magic-login")
    public ResponseEntity<LoginResponseDTO> magicLogin(@RequestParam String token) {
        LoginResponseDTO response = authService.verifyMagicToken(token);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/recover")
    public ResponseEntity<MessageResponseDTO> recoverPassword(@RequestBody PasswordRecoverRequestDTO request) {
        MessageResponseDTO response = authService.recoverPassword(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/reset-password")
    public ResponseEntity<MessageResponseDTO> resetPassword(@RequestBody PasswordResetRequestDTO request) {
        MessageResponseDTO response = authService.resetPassword(request);
        return ResponseEntity.ok(response);
    }
}