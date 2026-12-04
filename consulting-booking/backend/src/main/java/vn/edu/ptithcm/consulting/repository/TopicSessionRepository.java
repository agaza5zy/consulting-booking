package vn.edu.ptithcm.consulting.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import vn.edu.ptithcm.consulting.entity.*;
import java.time.LocalDateTime;
import java.util.*;

public interface TopicSessionRepository extends JpaRepository<TopicSession,Long> {
 interface Joined {
  TopicSession getTopic();
  AvailabilitySlot getSlot();
  String getLecturerName();
  String getDepartmentName();
  TopicRegistration.Status getRegistrationStatus();
  long getRegistered();
 }
 @Query("select t.slotId from TopicSession t where t.id=:id") Optional<Long> slotId(Long id);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select t from TopicSession t where t.id=:id")
 Optional<TopicSession> lock(Long id);
 boolean existsByCode(String code);
 boolean existsBySlotId(Long slotId);
 boolean existsByFieldId(Integer fieldId);
 @Query("select t.id from TopicSession t where t.status in (OPEN,FULL) order by t.slotId")
 List<Long> scheduledIds();
 @Query("select t.id from TopicSession t join AvailabilitySlot s on s.id=t.slotId where t.lecturerId=:id and t.status in (OPEN,FULL) and s.startTime>=:now order by t.slotId")
 List<Long> futureIds(Long id,LocalDateTime now);

 interface Summary {
  long getSessions();
  long getCapacity();
  long getFilled();
  long getAttended();
  long getAbsent();
 }
 @Query(value="""
  select count(*) sessions,coalesce(sum(t.max_participants),0) capacity,
   coalesce(sum(r.filled),0) filled,coalesce(sum(r.attended),0) attended,coalesce(sum(r.absent),0) absent
  from topic_sessions t join availability_slots s on s.id=t.slot_id
  join lecturers l on l.user_id=t.lecturer_id
  left join (select topic_session_id,count(*) filled,sum(status='ATTENDED') attended,sum(status='NO_SHOW') absent
   from topic_registrations where status<>'CANCELLED' group by topic_session_id) r on r.topic_session_id=t.id
  where t.status<>'CANCELLED' and (:department is null or l.department_id=:department)
   and (:lecturer is null or t.lecturer_id=:lecturer)
   and (:from is null or s.start_time>=:from) and (:to is null or s.start_time<:to)
  """,nativeQuery=true)
 Summary summary(Integer department,LocalDateTime from,LocalDateTime to,Long lecturer);

 String JOINS = """
   from TopicSession t join AvailabilitySlot s on s.id=t.slotId
   join User u on u.id=t.lecturerId join Lecturer l on l.id=t.lecturerId
   left join Department d on d.id=l.departmentId
   left join TopicRegistration me on me.topicSessionId=t.id and me.studentId=:student
   """;
 String SELECT = """
   select t as topic,s as slot,u.fullName as lecturerName,d.name as departmentName,
   me.status as registrationStatus,
   (select count(r) from TopicRegistration r where r.topicSessionId=t.id and r.status in (REGISTERED,ATTENDED,NO_SHOW)) as registered
   """;
 String FILTER = """
   where (:lecturer is null or t.lecturerId=:lecturer)
   and (:department is null or l.departmentId=:department)
   and (:field is null or t.fieldId=:field) and (:mode is null or t.mode=:mode)
   and (:from is null or s.startTime>=:from) and (:to is null or s.startTime<:to)
   and (:q is null or lower(t.topic) like :q or lower(t.tags) like :q)
   and (:mine=false or me.id is not null)
   and (:available=false or (t.status=OPEN and t.registrationDeadline>=:now))
   and (:discover=false or (t.status in (OPEN,FULL) and s.startTime>:now and u.status=ACTIVE))
   """;
 @Query(value=SELECT+JOINS+FILTER,countQuery="select count(t) "+JOINS+FILTER)
 Page<Joined> search(Long student,Long lecturer,Integer department,Integer field,Mode mode,LocalDateTime from,
                    LocalDateTime to,String q,boolean mine,boolean available,boolean discover,LocalDateTime now,Pageable page);
 @Query(SELECT+JOINS+" where t.id=:id")
 Optional<Joined> detail(Long student,Long id);
}
