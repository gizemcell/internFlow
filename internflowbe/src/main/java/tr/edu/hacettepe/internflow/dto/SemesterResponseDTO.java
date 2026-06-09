package tr.edu.hacettepe.internflow.dto;

import tr.edu.hacettepe.internflow.entity.enums.AcademicTerm;

import java.time.LocalDate;
import java.util.UUID;

// Java Records are perfect for DTOs. They are simple and read-only.
public record SemesterResponseDTO(
        UUID id,
        Integer academicYearFrom,
        Integer academicYearTo,
        AcademicTerm term, // Spring Boot bunu JSON'a otomatik olarak "FALL", "SPRING" diye çevirir
        LocalDate startDate,
        LocalDate endDate,
        boolean active
) {}