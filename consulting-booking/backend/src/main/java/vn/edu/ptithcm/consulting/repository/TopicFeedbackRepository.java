package vn.edu.ptithcm.consulting.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.ptithcm.consulting.entity.TopicFeedback;

public interface TopicFeedbackRepository extends JpaRepository<TopicFeedback,Long> {
 boolean existsByRegistrationId(Long registrationId);
}
