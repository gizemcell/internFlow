package tr.edu.hacettepe.internflow.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tr.edu.hacettepe.internflow.entity.base.User;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "students")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Student extends User {

    @Column(name = "student_number", unique = true, nullable = false)
    private Long studentNumber;

    @OneToMany(mappedBy = "student",cascade = CascadeType.ALL,orphanRemoval = true)
    private List<Enrollment> enrollments=new ArrayList<>();

    @OneToMany(mappedBy = "student",cascade = CascadeType.ALL,orphanRemoval = true)
    private List<Internship> internships=new ArrayList<>();

    @Column(name = "advisor_name")
    private String advisorName;



}