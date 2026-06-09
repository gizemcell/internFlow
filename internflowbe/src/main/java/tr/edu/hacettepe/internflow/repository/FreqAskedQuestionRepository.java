package tr.edu.hacettepe.internflow.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tr.edu.hacettepe.internflow.entity.FreqAskedQuestion;

import java.util.List;

@Repository
public interface FreqAskedQuestionRepository extends JpaRepository<FreqAskedQuestion, Long> {
    List<FreqAskedQuestion> findAllByOrderByCreatedAtDesc();
}
