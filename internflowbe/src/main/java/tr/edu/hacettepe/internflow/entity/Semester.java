package tr.edu.hacettepe.internflow.entity;


import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.*;
import tr.edu.hacettepe.internflow.entity.base.User;
import tr.edu.hacettepe.internflow.entity.enums.AcademicTerm;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;


@Entity
@Table(name = "semesters")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Semester {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id",updatable = false,nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id",nullable = false)
    private User author;

    @Column(name = "academic_year_from", nullable = false)
    private Integer academicYearFrom;

    @Column(name = "academic_year_to", nullable = false)
    private Integer academicYearTo;

    @Enumerated(EnumType.STRING)
    @Column(name = "term", nullable = false)
    private AcademicTerm term;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @JsonProperty("active")
    @Column(name = "is_active", nullable = false)
    private Boolean isActive=true;

    @OneToMany(mappedBy = "semester")
    private List<Internship> internships=new ArrayList<>();

    @OneToMany(mappedBy = "semester", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Enrollment> enrollments = new ArrayList<>();

}