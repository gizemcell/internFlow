package tr.edu.hacettepe.internflow.entity;

import jakarta.persistence.*;
import lombok.*;
import tr.edu.hacettepe.internflow.entity.enums.InternshipStatus;
import tr.edu.hacettepe.internflow.entity.enums.InternshipField;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "internships")
@Getter
@Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Internship {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id",updatable = false,nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id",nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id",nullable = false)
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supervisor_id",nullable = false)
    private Supervisor supervisor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "semester_id",nullable = false)
    private Semester semester;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "working_day_count", nullable = false)
    private Integer workingDayCount=0;

    @Enumerated(EnumType.STRING)
    @Column
    private InternshipStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "field")
    private InternshipField field;

    @OneToMany(mappedBy = "internship", cascade = CascadeType.ALL)
    private List<Report> reports=new ArrayList<>();
}