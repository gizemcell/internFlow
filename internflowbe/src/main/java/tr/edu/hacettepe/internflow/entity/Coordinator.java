package tr.edu.hacettepe.internflow.entity;


import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tr.edu.hacettepe.internflow.entity.base.User;

@Entity
@Table(name = "coordinators")
@Getter
@Setter
@NoArgsConstructor
public class Coordinator extends User {

}
