package tr.edu.hacettepe.internflow.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SectionOption implements Serializable {
    private String label;
    private Integer value;
}