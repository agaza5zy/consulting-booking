package vn.edu.ptithcm.consulting.repository;

import org.springframework.data.jpa.repository.*;
import vn.edu.ptithcm.consulting.entity.*;
import java.time.LocalDateTime;
import java.util.*;

public interface TopicRegistrationRepository extends JpaRepository<TopicRegistration,Long> {
 interface Participant { TopicRegistration getRegistration(); String getName(); }
 Optional<TopicRegistration> findByTopicSessionIdAndStudentId(Long topicSessionId,Long studentId);
 List<TopicRegistration> findByTopicSessionIdAndStatusOrderByStudentId(Long topicSessionId,TopicRegistration.Status status);
 long countByTopicSessionIdAndStatus(Long topicSessionId,TopicRegistration.Status status);
 @Query("select r as registration,u.fullName as name from TopicRegistration r join User u on u.id=r.studentId where r.topicSessionId=:id order by r.id")
 List<Participant> participants(Long id);

 String ACTIVE = """
   from TopicRegistration r join TopicSession t on t.id=r.topicSessionId
   join AvailabilitySlot s on s.id=t.slotId
   where r.studentId=:id and r.status=REGISTERED and t.status in (OPEN,FULL,IN_PROGRESS)
   """;
 @Query("select count(r) "+ACTIVE) long activeCount(Long id);
 @Query("select count(r) "+ACTIVE+" and s.startTime<:end and s.endTime>:start")
 long conflicts(Long id,LocalDateTime start,LocalDateTime end);
}
