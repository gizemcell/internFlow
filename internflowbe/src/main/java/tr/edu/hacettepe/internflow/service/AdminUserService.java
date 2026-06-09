package tr.edu.hacettepe.internflow.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tr.edu.hacettepe.internflow.dto.AdminUserDTO;
import tr.edu.hacettepe.internflow.dto.AdminUserUpdateDTO;
import tr.edu.hacettepe.internflow.entity.*;
import tr.edu.hacettepe.internflow.entity.base.User;
import tr.edu.hacettepe.internflow.entity.enums.UserRole;
import tr.edu.hacettepe.internflow.repository.UserRepository;
import tr.edu.hacettepe.internflow.repository.CompanyRepository;
import tr.edu.hacettepe.internflow.repository.SupervisorRepository;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AdminUserService {

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final SupervisorRepository supervisorRepository;

    public AdminUserService(UserRepository userRepository, CompanyRepository companyRepository, SupervisorRepository supervisorRepository) {
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
        this.supervisorRepository = supervisorRepository;
    }

    public List<AdminUserDTO> getUsersByRole(UserRole role) {
        List<User> users = userRepository.findByRole(role);
        return users.stream().map(this::mapToDTO).collect(Collectors.toList());
    }

    @Transactional
    public AdminUserDTO createUser(tr.edu.hacettepe.internflow.dto.AdminUserCreateDTO dto) {
        if (dto.getRole() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Role is required");
        }
        if (dto.getFirstName() == null || dto.getFirstName().trim().isEmpty() ||
            dto.getLastName() == null || dto.getLastName().trim().isEmpty() ||
            dto.getEmail() == null || dto.getEmail().trim().isEmpty() ||
            dto.getPassword() == null || dto.getPassword().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "First name, last name, email, and password are required");
        }

        User user;
        switch (dto.getRole()) {
            case STUDENT -> {
                if (dto.getStudentNumber() == null || dto.getStudentNumber().trim().isEmpty()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Student number is required for students");
                }
                Student student = new Student();
                try {
                    student.setStudentNumber(Long.parseLong(dto.getStudentNumber().trim()));
                } catch (NumberFormatException e) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid student number format");
                }
                if (dto.getAdvisorName() != null && !dto.getAdvisorName().isBlank()) {
                    student.setAdvisorName(dto.getAdvisorName().trim());
                }
                user = student;
            }
            case SUPERVISOR -> {
                if (dto.getCompanyName() == null || dto.getCompanyName().trim().isEmpty()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Company name is required for supervisors");
                }
                Supervisor supervisor = new Supervisor();
                String trimmedCompany = dto.getCompanyName().trim();
                Company company = companyRepository.findByCompanyNameIgnoreCase(trimmedCompany)
                        .orElseGet(() -> {
                            Company c = new Company();
                            c.setCompanyName(trimmedCompany);
                            return companyRepository.save(c);
                        });
                supervisor.setCompany(company);
                supervisor.setMagicToken(java.util.UUID.randomUUID().toString());
                supervisor.setMagicTokenExpiry(java.time.LocalDateTime.now().plusHours(24));
                user = supervisor;
            }
            case COORDINATOR -> user = new Coordinator();
            case ADMIN -> user = new Admin();
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid role");
        }

        user.setRole(dto.getRole());
        user.setFirstName(dto.getFirstName().trim());
        user.setLastName(dto.getLastName().trim());
        user.setEmail(dto.getEmail().trim());
        user.setPassword(dto.getPassword().trim());

        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email or student number is already in use.");
        }

        return mapToDTO(user);
    }


    @Transactional
    public AdminUserDTO updateUser(UUID id, AdminUserUpdateDTO dto) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (dto.getName() != null) {
            String[] nameParts = dto.getName().split(" ", 2);
            user.setFirstName(nameParts[0]);
            if (nameParts.length > 1) {
                user.setLastName(nameParts[1]);
            } else {
                user.setLastName("");
            }
        }

        if (dto.getEmail() != null) {
            user.setEmail(dto.getEmail());
        }

        try {
            if (user instanceof Student student) {
                if (dto.getStudentNumber() != null && !dto.getStudentNumber().isBlank()) {
                    try {
                        student.setStudentNumber(Long.parseLong(dto.getStudentNumber().trim()));
                    } catch (NumberFormatException e) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid student number format");
                    }
                }
                if (dto.getAdvisorName() != null) {
                    student.setAdvisorName(dto.getAdvisorName().trim());
                }
            } else if (user instanceof Supervisor supervisor) {
                if (dto.getCompanyName() != null) {
                    String trimmedCompany = dto.getCompanyName().trim();
                    if (trimmedCompany.isEmpty()) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Company name cannot be empty");
                    }
                    Company oldCompany = supervisor.getCompany();
                    boolean companyChanged = oldCompany == null || !oldCompany.getCompanyName().equalsIgnoreCase(trimmedCompany);

                    if (companyChanged) {
                        Company newCompany = companyRepository.findByCompanyNameIgnoreCase(trimmedCompany)
                                .orElseGet(() -> {
                                    Company c = new Company();
                                    c.setCompanyName(trimmedCompany);
                                    return companyRepository.save(c);
                                });
                        supervisor.setCompany(newCompany);
                        userRepository.saveAndFlush(supervisor);

                        if (oldCompany != null) {
                            if (supervisorRepository.findByCompanyId(oldCompany.getId()).isEmpty()) {
                                companyRepository.delete(oldCompany);
                            }
                        }
                    }
                }
            }

            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email or student number is already in use.");
        }
        return mapToDTO(user);
    }

    @Transactional
    public void deleteUser(UUID id, UUID currentUserId) {
        if (id.equals(currentUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot delete your own admin account.");
        }

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        
        Company oldCompany = null;
        if (user instanceof Supervisor supervisor) {
            oldCompany = supervisor.getCompany();
        }

        try {
            userRepository.delete(user);
            userRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User cannot be deleted because they have associated records.");
        }

        if (oldCompany != null) {
            if (supervisorRepository.findByCompanyId(oldCompany.getId()).isEmpty()) {
                companyRepository.delete(oldCompany);
            }
        }
    }

    private AdminUserDTO mapToDTO(User user) {
        AdminUserDTO dto = AdminUserDTO.builder()
                .id(user.getId())
                .name(user.getFirstName() + " " + user.getLastName())
                .email(user.getEmail())
                .role(user.getRole().name())
                .build();

        if (user instanceof Student student) {
            if (student.getStudentNumber() != null) {
                dto.setStudentNumber(String.valueOf(student.getStudentNumber()));
            }
            if (student.getAdvisorName() != null) {
                dto.setAdvisorName(student.getAdvisorName());
            }
        } else if (user instanceof Supervisor supervisor) {
            if (supervisor.getCompany() != null) {
                dto.setCompanyName(supervisor.getCompany().getCompanyName());
            }
        }

        return dto;
    }
}
