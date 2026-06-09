package tr.edu.hacettepe.internflow.entity;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tr.edu.hacettepe.internflow.dto.SectionOption;
import tr.edu.hacettepe.internflow.entity.enums.QuestionType;
import tr.edu.hacettepe.internflow.entity.enums.UserRole;
import tr.edu.hacettepe.internflow.entity.enums.ReportType;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "sections")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Section {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String sectionNumber;

    @Column(columnDefinition = "TEXT",nullable = false)
    private String question;

    @Enumerated(EnumType.STRING)
    @Column(name="question_type",nullable = false)
    private QuestionType questionType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "options", columnDefinition = "jsonb")
    private List<SectionOption> options;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type",nullable = false)
    private UserRole targetType;

    @Enumerated(EnumType.STRING)
    @Column(name = "report_type", nullable = false)
    private ReportType reportType;

    @OneToMany(mappedBy = "section",cascade = CascadeType.ALL,orphanRemoval = true)
    private List<ReportSection> reportSections=new ArrayList<>();


}
