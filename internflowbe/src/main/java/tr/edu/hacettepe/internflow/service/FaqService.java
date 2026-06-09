package tr.edu.hacettepe.internflow.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.edu.hacettepe.internflow.dto.FaqRequestDTO;
import tr.edu.hacettepe.internflow.dto.FaqResponseDTO;
import tr.edu.hacettepe.internflow.entity.FreqAskedQuestion;
import tr.edu.hacettepe.internflow.entity.base.User;
import tr.edu.hacettepe.internflow.entity.enums.UserRole;
import tr.edu.hacettepe.internflow.repository.FreqAskedQuestionRepository;
import tr.edu.hacettepe.internflow.repository.UserRepository;

import java.util.List;
import java.util.UUID;

@Service
public class FaqService {

    private final FreqAskedQuestionRepository faqRepository;
    private final UserRepository userRepository;

    public FaqService(FreqAskedQuestionRepository faqRepository, UserRepository userRepository) {
        this.faqRepository = faqRepository;
        this.userRepository = userRepository;
    }

    public List<FaqResponseDTO> getAllFaqs() {
        return faqRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }

    @Transactional
    public FaqResponseDTO createFaq(UUID authorId, FaqRequestDTO request) {
        User author = validateManager(authorId, "create");

        FreqAskedQuestion faq = new FreqAskedQuestion();
        faq.setAuthor(author);
        faq.setQuestion(request.getQuestion().trim());
        faq.setAnswer(request.getAnswer().trim());

        return toResponseDTO(faqRepository.saveAndFlush(faq));
    }

    @Transactional
    public FaqResponseDTO updateFaq(Long faqId, UUID authorId, FaqRequestDTO request) {
        validateManager(authorId, "edit");

        FreqAskedQuestion faq = faqRepository.findById(faqId)
                .orElseThrow(() -> new IllegalArgumentException("FAQ entry not found with ID: " + faqId));

        faq.setQuestion(request.getQuestion().trim());
        faq.setAnswer(request.getAnswer().trim());

        return toResponseDTO(faqRepository.saveAndFlush(faq));
    }

    @Transactional
    public void deleteFaq(Long faqId, UUID authorId) {
        validateManager(authorId, "delete");

        if (!faqRepository.existsById(faqId)) {
            throw new IllegalArgumentException("FAQ entry not found with ID: " + faqId);
        }

        faqRepository.deleteById(faqId);
    }

    private User validateManager(UUID authorId, String action) {
        User author = userRepository.findById(authorId)
                .orElseThrow(() -> new IllegalArgumentException("Author not found with ID: " + authorId));

        if (author.getRole() != UserRole.COORDINATOR && author.getRole() != UserRole.ADMIN) {
            throw new IllegalArgumentException("Only coordinators and admins can " + action + " FAQ entries.");
        }

        return author;
    }

    private FaqResponseDTO toResponseDTO(FreqAskedQuestion faq) {
        User author = faq.getAuthor();
        return new FaqResponseDTO(
                faq.getId(),
                faq.getQuestion(),
                faq.getAnswer(),
                author.getId(),
                author.getFirstName() + " " + author.getLastName(),
                faq.getCreatedAt(),
                faq.getUpdatedAt()
        );
    }
}
