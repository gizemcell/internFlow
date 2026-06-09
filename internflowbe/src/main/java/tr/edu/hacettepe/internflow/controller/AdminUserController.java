package tr.edu.hacettepe.internflow.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tr.edu.hacettepe.internflow.dto.AdminUserDTO;
import tr.edu.hacettepe.internflow.entity.enums.UserRole;
import tr.edu.hacettepe.internflow.service.AdminUserService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/users")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    public ResponseEntity<List<AdminUserDTO>> getUsersByRole(@RequestParam("role") UserRole role) {
        return ResponseEntity.ok(adminUserService.getUsersByRole(role));
    }

    @PostMapping
    public ResponseEntity<AdminUserDTO> createUser(@RequestBody tr.edu.hacettepe.internflow.dto.AdminUserCreateDTO dto) {
        AdminUserDTO createdUser = adminUserService.createUser(dto);
        return ResponseEntity.status(org.springframework.http.HttpStatus.CREATED).body(createdUser);
    }


    @PutMapping("/{id}")
    public ResponseEntity<AdminUserDTO> updateUser(@PathVariable java.util.UUID id, @RequestBody tr.edu.hacettepe.internflow.dto.AdminUserUpdateDTO dto) {
        return ResponseEntity.ok(adminUserService.updateUser(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable java.util.UUID id,
                                           @RequestHeader(value = "X-Current-User-Id", required = false) String currentUserId) {
        java.util.UUID currentId = currentUserId != null && !currentUserId.isBlank() ? java.util.UUID.fromString(currentUserId) : null;
        adminUserService.deleteUser(id, currentId);
        return ResponseEntity.noContent().build();
    }
}
